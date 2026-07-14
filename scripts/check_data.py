"""
检查合并后的数据质量
使用方法：python check_data.py
"""

import os
import re

def check_data(filename="total_data.txt"):
    if not os.path.exists(filename):
        print(f"❌ 文件不存在: {filename}")
        print("请确保文件在当前目录下，或修改 filename 参数")
        return

    with open(filename, 'r', encoding='utf-8') as f:
        content = f.read()

    blocks = content.split('---')
    restaurants = []
    for block in blocks:
        block = block.strip()
        if not block:
            continue
        lines = block.split('\n')
        r = {}
        for line in lines:
            if '：' in line:
                key, value = line.split('：', 1)
                r[key.strip()] = value.strip()
        if r.get('餐厅名称'):
            restaurants.append(r)

    total = len(restaurants)
    print(f"\n{'='*50}")
    print(f"📊 数据质量报告")
    print(f"{'='*50}")
    print(f"总餐厅数: {total}")

    # 按城市统计
    cities = {}
    for r in restaurants:
        city = r.get('城市', '未知')
        cities[city] = cities.get(city, 0) + 1

    print("\n📌 按城市分布:")
    for city, count in sorted(cities.items(), key=lambda x: x[1], reverse=True):
        pct = count / total * 100
        bar = "█" * int(pct / 5)
        print(f"   {city:6s}: {count:4d} 家 ({pct:5.1f}%) {bar}")

    # 按菜系统计
    cuisines = {}
    for r in restaurants:
        cuisine = r.get('菜系', '')
        if cuisine:
            cuisines[cuisine] = cuisines.get(cuisine, 0) + 1

    print("\n📌 按菜系分布 (Top 15):")
    for cuisine, count in sorted(cuisines.items(), key=lambda x: x[1], reverse=True)[:15]:
        pct = count / total * 100
        print(f"   {cuisine:10s}: {count:4d} 家 ({pct:5.1f}%)")

    # 评分统计
    ratings = []
    for r in restaurants:
        rating_str = r.get('评分', '')
        if rating_str and rating_str != '暂无评分':
            try:
                val = float(re.sub(r'[^0-9.]', '', rating_str))
                ratings.append(val)
            except:
                pass

    if ratings:
        print(f"\n📌 评分统计:")
        print(f"   平均: {sum(ratings)/len(ratings):.2f} 分")
        print(f"   最高: {max(ratings):.1f} 分")
        print(f"   最低: {min(ratings):.1f} 分")
        print(f"   有评分数据: {len(ratings)} 家 ({len(ratings)/total*100:.1f}%)")
    else:
        print(f"\n📌 评分统计: 暂无评分数据")

    # 人均消费统计
    prices = []
    for r in restaurants:
        price_str = r.get('人均消费', '')
        if price_str and price_str != '暂无数据':
            try:
                val = float(re.sub(r'[^0-9.]', '', price_str))
                if val > 0 and val < 10000:
                    prices.append(val)
            except:
                pass

    if prices:
        print(f"\n📌 人均消费统计:")
        print(f"   平均: {sum(prices)/len(prices):.0f} 元")
        print(f"   最高: {max(prices):.0f} 元")
        print(f"   最低: {min(prices):.0f} 元")
        print(f"   有价格数据: {len(prices)} 家 ({len(prices)/total*100:.1f}%)")
    else:
        print(f"\n📌 人均消费统计: 暂无价格数据")

    # 数据完整性
    print(f"\n📌 数据完整性:")
    has_cuisine = sum(1 for r in restaurants if r.get('菜系'))
    has_price = sum(1 for r in restaurants if r.get('人均消费') and r.get('人均消费') != '暂无数据')
    has_rating = sum(1 for r in restaurants if r.get('评分') and r.get('评分') != '暂无评分')
    print(f"   有菜系: {has_cuisine} 家 ({has_cuisine/total*100:.1f}%)")
    print(f"   有价格: {has_price} 家 ({has_price/total*100:.1f}%)")
    print(f"   有评分: {has_rating} 家 ({has_rating/total*100:.1f}%)")

    # 各城市数量建议
    print(f"\n📌 建议:")
    for city, count in cities.items():
        if count < 50:
            print(f"   ⚠️ {city} 数据较少 ({count} 家)，建议补充爬取")
    if len(cities) < 3:
        print(f"   ⚠️ 城市覆盖较少 ({len(cities)} 个)，建议增加城市")
    if total < 300:
        print(f"   ⚠️ 总数据量偏少 ({total} 家)，建议增加数据量")

if __name__ == "__main__":
    check_data()