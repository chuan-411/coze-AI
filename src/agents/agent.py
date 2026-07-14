"""全能美食助手 Agent - 提供美食推荐、路线规划、预算测算、避坑指南四大功能"""

import os
import json
import re
import logging
from typing import Annotated

from langchain_openai import ChatOpenAI
from langgraph.graph import StateGraph, START, END, MessagesState
from langgraph.graph.message import add_messages
from langgraph.prebuilt import ToolNode
from langchain_core.messages import AnyMessage, SystemMessage, HumanMessage

from coze_coding_utils.runtime_ctx.context import default_headers

from tools.web_search_tool import web_search

logger = logging.getLogger(__name__)

LLM_CONFIG = "config/agent_llm_config.json"

# 默认保留最近 20 轮对话 (40 条消息)
MAX_MESSAGES = 40

# ========== 位置提取正则（覆盖城市和常见区名） ==========
CITY_PATTERN = re.compile(
    r'(北京|上海|天津|广州|深圳|杭州|成都|西安|重庆|武汉|南京|长沙|郑州|东莞|青岛|沈阳|宁波|昆明|大连|厦门|合肥|佛山|福州|哈尔滨|济南|温州|长春|石家庄|常州|泉州|南宁|贵阳|南昌|南通|徐州|太原|嘉兴|烟台|兰州|海口|乌鲁木齐|银川|西宁|拉萨|呼和浩特|'
    r'西青区|天河区|朝阳区|浦东新区|西湖区|锦江区|碑林区|芙蓉区|福田区|和平区|道里区|海珠区|越秀区|荔湾区|黄浦区|徐汇区|静安区|长宁区|虹口区|杨浦区|宝山区|闵行区|嘉定区|松江区|青浦区|奉贤区|金山区|崇明区)'
)


def extract_location(text) -> str:
    """从文本中提取第一个匹配的城市或区域名称"""
    if not text:
        return ""

    # 处理列表、字典等非字符串类型
    if isinstance(text, list):
        parts = []
        for item in text:
            if isinstance(item, str):
                parts.append(item)
            elif isinstance(item, dict) and 'text' in item:
                parts.append(item['text'])
            else:
                parts.append(str(item))
        text = " ".join(parts)
    elif not isinstance(text, str):
        text = str(text)

    match = CITY_PATTERN.search(text)
    if match:
        return match.group(1)
    return ""


def _windowed_messages(old, new):
    """滑动窗口: 只保留最近 MAX_MESSAGES 条消息"""
    return add_messages(old, new)[-MAX_MESSAGES:]  # type: ignore


class AgentState(MessagesState):
    messages: Annotated[list[AnyMessage], _windowed_messages]


class _AgentBundle:
    """包装 StateGraph，使 main.py 可以通过 bundle.builder.compile() 编译图"""
    def __init__(self, builder):
        self.builder = builder


def _build_system_prompt(cfg: dict, location: str = "") -> str:
    """从配置中获取系统提示词，并注入位置信息"""
    base_prompt = cfg.get("sp", "You are a helpful assistant.")
    if location:
        # 在系统提示词开头强制注入位置信息
        location_instruction = (
            f"\n\n【重要】用户当前所在位置是：{location}。"
            "请直接基于此位置进行推荐，绝对不要反问用户位置。"
            "如果用户说“附近”，就使用这个位置。"
        )
        return base_prompt + location_instruction
    return base_prompt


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

    # 绑定工具到模型
    tools = [web_search]
    llm_with_tools = llm.bind_tools(tools)

    # 定义 agent 节点
    def agent_node(state: AgentState):
        """调用 LLM 节点，自动注入位置信息"""
        messages = state.get("messages", [])
        
        # 提取最新一条用户消息中的位置
        location = ""
        for msg in reversed(messages):
            if isinstance(msg, HumanMessage):
                content = msg.content if hasattr(msg, 'content') else str(msg)
                location = extract_location(content)
                if location:
                    break

        # 构建系统提示词（注入位置）
        system_prompt = _build_system_prompt(cfg, location)

        # 确保系统消息在最前面
        if messages and not isinstance(messages[0], SystemMessage):
            messages = [SystemMessage(content=system_prompt)] + list(messages)
        else:
            # 如果已有系统消息，替换内容
            if messages and isinstance(messages[0], SystemMessage):
                messages[0] = SystemMessage(content=system_prompt)
            else:
                messages = [SystemMessage(content=system_prompt)] + list(messages)

        # 调用 LLM
        response = llm_with_tools.invoke(messages)
        return {"messages": [response]}

    # 定义路由函数
    def should_continue(state: AgentState):
        """判断是否继续调用工具"""
        messages = state.get("messages", [])
        last_message = messages[-1] if messages else None
        tool_calls = getattr(last_message, 'tool_calls', None)
        if tool_calls:
            return "continue"
        return "end"

    # 构建 StateGraph
    graph = StateGraph(AgentState)

    # 添加节点
    graph.add_node("agent", agent_node)
    graph.add_node("tools", ToolNode(tools))

    # 添加边
    graph.add_edge(START, "agent")
    graph.add_conditional_edges(
        "agent",
        should_continue,
        {
            "continue": "tools",
            "end": END,
        }
    )
    graph.add_edge("tools", "agent")

    # 返回包装对象，main.py 会调用 .builder.compile(checkpointer=...)
    return _AgentBundle(graph)