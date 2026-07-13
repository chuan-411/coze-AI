"""网络搜索工具 - 用于搜索美食推荐、路线规划、预算信息、避坑指南等"""

from langchain.tools import tool
from coze_coding_dev_sdk import SearchClient
from coze_coding_utils.log.write_log import request_context
from coze_coding_utils.runtime_ctx.context import new_context


@tool
def web_search(query: str) -> str:
    """搜索互联网获取实时信息。可用于搜索美食推荐、餐厅评价、路线交通、消费预算、避雷指南等信息。
    
    Args:
        query: 搜索关键词，应尽量具体。例如："北京必吃美食推荐"、"海底捞人均消费"、"全聚德烤鸭店 避雷"
    """
    ctx = request_context.get() or new_context(method="web_search")
    client = SearchClient(ctx=ctx)
    
    response = client.web_search(
        query=query,
        count=8,
        need_summary=True
    )
    
    results = []
    
    if response.summary:
        results.append(f"【摘要】{response.summary}\n")
    
    if response.web_items:
        for i, item in enumerate(response.web_items, 1):
            title = item.title or "无标题"
            snippet = item.snippet or ""
            url = item.url or ""
            results.append(f"{i}. {title}\n   {snippet}\n   链接: {url}")
    
    if not results:
        return "未找到相关搜索结果，请尝试更换关键词。"
    
    return "\n\n".join(results)
