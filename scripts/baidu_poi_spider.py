"""
百度地图 Place API v2 爬虫（搜索 + 详情两步）
1. 搜索 POI 获取 uid 列表
2. 逐个调用详情接口获取评分和人均消费
"""

import requests
import time
import json

# ==================== 配置 ====================
AK = "AMiiMfweXGxXV5H984zWcYN1tMOUxsR0"                    # 替换为你的百度地图 API Key
CITY = "天津"
QUERY = "美食"
PAGE_SIZE = 20                   # 每页最大 20
MAX_PAGES = 10                   # 最大页数，根据需求调整
SLEEP_INTERVAL = 0.5             # 请求间隔（秒）

# ==================== 搜索接口 ====================
def search_pois(city, query, page_num=0, page_size=20):
    """搜索 POI，返回结果列表及总数"""
    url = "https://api.map.baidu.com/place/v2/search"
    params = {
        "q": query,
        "region": city,
        "output": "json",
        "ak": AK,
        "page_num": page_num,
        "page_size": page_size,
        "scope": 1              # scope=1 返回基础信息，包含 uid
    }
    try:
        resp = requests.get(url, params=params, timeout=10)
        resp.raise_for_status()
        data = resp.json()
        if data.get("status") != 0:
            print(f"⚠️ 搜索接口错误: {data.get('status')}, 消息: {data.get('message')}")
            return None, 0
        return data.get("results", []), data.get("total", 0)
    except Exception as e:
        print(f"❌ 搜索请求失败: {e}")
        return None, 0

# ==================== 详情接口 ====================
def get_poi_detail(uid):
    """根据 uid 获取 POI 详细信息（含评分、价格）"""
    url = "https://api.map.baidu.com/place/v2/detail"
    params = {
        "uid": uid,
        "output": "json",
        "ak": AK,
        "scope": 2              # scope=2 返回详细信息
    }
    try:
        resp = requests.get(url, params=params, timeout=10)
        resp.raise_for_status()
        data = resp.json()
        if data.get("status") != 0:
            print(f"⚠️ 详情接口错误: {data.get('status')} uid: {uid}")
            return None
        return data.get("result")
    except Exception as e:
        print(f"❌ 详情请求失败: {e}")
        return None

# ==================== 主爬虫 ====================
def crawl_all_pois(city, query, max_pages=10, page_size=20):
    """主流程：搜索 + 详情"""
    all_pois = []
    total = None

    for page in range(max_pages):
        print(f"📄 正在搜索第 {page + 1} 页...")
        results, total = search_pois(city, query, page, page_size)
        if results is None:
            break
        if not results:
            print("✅ 搜索结果为空")
            break

        print(f"   本页 {len(results)} 条，正在获取详情...")
        for idx, poi in enumerate(results):
            uid = poi.get("uid")
            if not uid:
                continue

            # 获取详情
            detail = get_poi_detail(uid)
            if not detail:
                continue

            # 合并基础信息与详情
            name = detail.get("name", poi.get("name", ""))
            address = detail.get("address", poi.get("address", ""))
            # 评分和价格在详情中
            rating = detail.get("rating", 0)          # 评分
            price = detail.get("price", 0)            # 人均消费

            # 处理评分和价格为数值
            try:
                rating = float(rating) if rating else 0.0
            except:
                rating = 0.0
            try:
                price = float(price) if price else 0.0
            except:
                price = 0.0

            # 提取菜系（尝试从名称或标签中提取）
            cuisine = ""
            # 有些详情会返回 tag 字段
            tag = detail.get("tag", "")
            if tag:
                cuisine = tag
            else:
                # 简单关键词匹配
                name_lower = name
                keywords = ["火锅", "川菜", "粤菜", "湘菜", "鲁菜", "东北菜", "西北菜", "北京菜", "天津菜", "日料", "韩餐", "西餐", "海鲜"]
                for kw in keywords:
                    if kw in name_lower:
                        cuisine = kw
                        break

            all_pois.append({
                "name": name,
                "address": address,
                "city": city,
                "cuisine": cuisine,
                "avg_price": price,
                "rating": rating,
                "description": f"{city}{cuisine if cuisine else ''}餐厅，位于{address}。"
            })

            # 控制请求频率
            time.sleep(SLEEP_INTERVAL)

        # 如果已获取全部
        if total and len(all_pois) >= total:
            print("✅ 已获取全部数据")
            break

    print(f"📊 共获取 {len(all_pois)} 条有效数据")
    return all_pois

# ==================== 保存为 Coze 格式 ====================
def save_to_coze_format(pois, filename="restaurant_data.txt"):
    """生成 Coze 知识库 TXT 文件"""
    count = 0
    with open(filename, "w", encoding="utf-8") as f:
        for p in pois:
            # 跳过明显无效数据（名称或地址为空）
            if not p["name"] or not p["address"]:
                continue
            f.write(f"餐厅名称：{p['name']}\n")
            f.write(f"城市：{p['city']}\n")
            f.write(f"菜系：{p['cuisine']}\n")
            f.write(f"地址：{p['address']}\n")
            price_str = f"{p['avg_price']:.0f}元" if p['avg_price'] > 0 else "暂无数据"
            f.write(f"人均消费：{price_str}\n")
            rating_str = f"{p['rating']}分" if p['rating'] > 0 else "暂无评分"
            f.write(f"评分：{rating_str}\n")
            f.write(f"简介：{p['description']}\n")
            f.write("---\n")
            count += 1
    print(f"✅ 已保存 {count} 条数据到 {filename}")

# ==================== 入口 ====================
if __name__ == "__main__":
    print(f"🚀 开始爬取 {CITY} 的 {QUERY} 数据...")
    pois = crawl_all_pois(CITY, QUERY, max_pages=MAX_PAGES, page_size=PAGE_SIZE)

    if pois:
        # 去重（按名称+地址去重）
        seen = set()
        unique = []
        for p in pois:
            key = (p["name"], p["address"])
            if key not in seen:
                seen.add(key)
                unique.append(p)
        print(f"去重后剩余 {len(unique)} 家餐厅")
        save_to_coze_format(unique, "restaurant_data.txt")
        print("\n🎉 完成！上传 restaurant_data.txt 到 Coze 知识库即可。")
    else:
        print("❌ 未获取到任何数据，请检查网络、AK 或参数。")