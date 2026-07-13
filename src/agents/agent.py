"""全能美食助手 Agent - 提供美食推荐、路线规划、预算测算、避坑指南四大功能"""

import os
import json
import re
from typing import Annotated

from langchain.agents import create_agent
from langchain.agents.middleware import wrap_tool_call
from langchain_openai import ChatOpenAI
from langgraph.graph import MessagesState
from langgraph.graph.message import add_messages
from langchain_core.messages import AnyMessage, ToolMessage, HumanMessage, SystemMessage

from coze_coding_utils.runtime_ctx.context import default_headers
from storage.memory.memory_saver import get_memory_saver

from tools.web_search_tool import web_search

LLM_CONFIG = "config/agent_llm_config.json"

# 默认保留最近 20 轮对话 (40 条消息)
MAX_MESSAGES = 40

# ========== 位置提取正则（覆盖城市和常见区名） ==========
CITY_PATTERN = re.compile(
    r'(北京|上海|天津|广州|深圳|杭州|成都|西安|重庆|武汉|南京|长沙|郑州|东莞|青岛|沈阳|宁波|昆明|大连|厦门|合肥|佛山|福州|哈尔滨|济南|温州|长春|石家庄|常州|泉州|南宁|贵阳|南昌|南通|徐州|太原|嘉兴|烟台|兰州|海口|乌鲁木齐|银川|西宁|拉萨|呼和浩特|'
    r'西青区|天河区|朝阳区|浦东新区|西湖区|锦江区|碑林区|芙蓉区|福田区|和平区|道里区|海珠区|越秀区|荔湾区|黄浦区|徐汇区|静安区|长宁区|虹口区|杨浦区|宝山区|闵行区|嘉定区|松江区|青浦区|奉贤区|金山区|崇明区)'
)


def extract_location(text: str) -> str:
    """从文本中提取第一个匹配的城市或区域名称"""
    if not text:
        return ""
    match = CITY_PATTERN.search(text)
    if match:
        return match.group(1)
    return ""


def _windowed_messages(old, new):
    """滑动窗口: 只保留最近 MAX_MESSAGES 条消息"""
    return add_messages(old, new)[-MAX_MESSAGES:]  # type: ignore


class AgentState(MessagesState):
    messages: Annotated[list[AnyMessage], _windowed_messages]


@wrap_tool_call
def handle_tool_errors(request, handler):
    """处理工具执行错误，返回友好的错误信息"""
    try:
        return handler(request)
    except Exception as e:
        return ToolMessage(
            content=f"搜索工具执行出错: {str(e)}，请稍后重试或换个关键词试试。",
            tool_call_id=request.tool_call["id"]
        )


def build_agent(ctx=None):
    workspace_path = os.getenv("COZE_WORKSPACE_PATH", "/workspace/projects")
    config_path = os.path.join(workspace_path, LLM_CONFIG)

    with open(config_path, 'r', encoding='utf-8') as f:
        cfg = json.load(f)

    api_key = os.getenv("COZE_WORKLOAD_IDENTITY_API_KEY")
    base_url = os.getenv("COZE_INTEGRATION_MODEL_BASE_URL")

    llm = ChatOpenAI(
        model=cfg['config'].get("model"),
        api_key=api_key,
        base_url=base_url,
        temperature=cfg['config'].get('temperature', 0.7),
        streaming=True,
        timeout=cfg['config'].get('timeout', 600),
        extra_body={
            "thinking": {
                "type": cfg['config'].get('thinking', 'disabled')
            }
        },
        default_headers=default_headers(ctx) if ctx else {}
    )

    # 创建原始 Agent
    raw_agent = create_agent(
        model=llm,
        system_prompt=cfg.get("sp"),
        tools=[web_search],
        middleware=[handle_tool_errors],
        checkpointer=get_memory_saver(),
        state_schema=AgentState,
    )

    # ========== 包装 Agent：在调用前自动注入位置信息 ==========
    def wrapped_agent(state):
        """在调用原始 agent 之前，从用户消息中提取位置并注入到消息列表"""
        messages = state.get('messages', [])
        if not messages:
            return raw_agent.invoke(state)

        # 找到最后一条用户消息（最新的）
        user_messages = [msg for msg in messages if isinstance(msg, HumanMessage)]
        if not user_messages:
            user_messages = [msg for msg in messages if hasattr(msg, 'type') and msg.type == 'human']
        
        location = ""
        if user_messages:
            latest_user_msg = user_messages[-1]
            content = latest_user_msg.content if hasattr(latest_user_msg, 'content') else str(latest_user_msg)
            location = extract_location(content)

        # 如果提取到位置，则在消息列表开头插入一条系统消息
        if location:
            sys_msg = SystemMessage(
                content=f"【重要】用户当前所在位置是：{location}。请直接基于此位置进行推荐，绝对不要反问用户位置。如果用户说“附近”，就使用这个位置。"
            )
            # 如果已经有系统消息，替换第一条；否则插入到最前面
            if messages and isinstance(messages[0], SystemMessage):
                messages[0] = sys_msg
            else:
                messages = [sys_msg] + list(messages)
            state['messages'] = messages

        # 调用原始 agent
        return raw_agent.invoke(state)

    return wrapped_agent