"""全能美食助手 Agent - 提供美食推荐、路线规划、预算测算、避坑指南四大功能"""

import os
import json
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


def _windowed_messages(old, new):
    """滑动窗口: 只保留最近 MAX_MESSAGES 条消息"""
    return add_messages(old, new)[-MAX_MESSAGES:]  # type: ignore


class AgentState(MessagesState):
    messages: Annotated[list[AnyMessage], _windowed_messages]


class _AgentBundle:
    """包装 StateGraph，使 main.py 可以通过 bundle.builder.compile() 编译图"""
    def __init__(self, builder):
        self.builder = builder


def _build_system_prompt(cfg: dict) -> str:
    """从配置中获取系统提示词"""
    return cfg.get("sp", "You are a helpful assistant.")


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

    # 系统提示词
    system_prompt = _build_system_prompt(cfg)

    # 定义 agent 节点
    def agent_node(state: AgentState):
        """调用 LLM 节点"""
        messages = state.get("messages", [])
        # 注入系统提示词
        if messages and not isinstance(messages[0], SystemMessage):
            messages = [SystemMessage(content=system_prompt)] + list(messages)
        elif not messages:
            messages = [SystemMessage(content=system_prompt)]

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
