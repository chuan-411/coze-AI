<template>
  <div class="home-page">
    <div class="hero">
      <div class="hero-left">
        <h1>🍜 AI 智能美食推荐</h1>
        <p class="hero-sub">发现你身边的宝藏餐厅</p>
        <el-button type="primary" class="hero-btn" @click="goSearch">开始探索 →</el-button>
      </div>
      <div class="hero-right">
        <StatCard :number="totalRestaurants" label="收录餐厅" />
        <StatCard :number="totalCuisines" label="菜系种类" />
        <StatCard :number="totalCities" label="覆盖城市" />
      </div>
    </div>

    <SectionCard v-if="latestNotice" title="📢 平台公告" subtitle="最新动态 · 一手掌握" extra-class="notice-section">
      <div class="notice-scroll">
        <div class="notice-item" @click="openNotice(latestNotice)">
          <div class="notice-badge" :class="getNoticeBadge(latestNotice)">新</div>
          <div class="notice-content">
            <div class="notice-title">{{ latestNotice.title }}</div>
            <div class="notice-preview">{{ truncateContent(latestNotice.content, 80) }}</div>
            <div class="notice-meta">
              <span class="notice-time">{{ formatTime(latestNotice.createTime) }}</span>
              <span v-if="latestNotice.status === 1" class="notice-status published">已发布</span>
              <span v-else class="notice-status draft">草稿</span>
            </div>
          </div>
          <span class="notice-arrow">→</span>
        </div>
      </div>
    </SectionCard>

    <SectionCard title="🔥 菜品上新" subtitle="今日招牌 · 美味首发">
      <el-carousel height="500px" :autoplay="true" :interval="4000" arrow="hover" type="card">
        <el-carousel-item v-for="(dish, idx) in newDishes" :key="String(dish.id || idx)" @click="goDetail(dish)">
          <div class="carousel-slide">
            <div class="carousel-image-wrap">
              <img :src="getImage(dish)" :alt="dish.dishName" class="carousel-image" />
              <div class="carousel-overlay"></div>
            </div>
            <div class="carousel-info">
              <span class="carousel-tag">{{ dish.cuisine }}</span>
              <h3 class="carousel-title">{{ dish.dishName }}</h3>
              <p class="carousel-restaurant">{{ dish.restaurantName }} · {{ dish.city }}</p>
              <div class="carousel-footer">
                <span class="carousel-price">¥{{ dish.dishPrice }}</span>
                <span class="carousel-arrow">查看详情 →</span>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </SectionCard>

    <div class="rank-section">
      <RankCard
        title="📦 月销售量榜"
        subtitle="最近 30 天订单数 · TOP5"
        :items="salesTop5"
        label="月售"
        value-field="score"
        unit="单"
        tag-type="warning"
        :get-image="getImage"
        @click="goDetail"
      />
      <RankCard
        title="⭐ 好评榜"
        subtitle="用户评分最高 · TOP5"
        :items="favoritesTop5"
        label="评分"
        value-field="score"
        unit="分"
        tag-type="danger"
        :get-image="getImage"
        @click="goDetail"
      />
    </div>

    <SectionCard title="📍 美食地图" subtitle="点击地图上的坐标点查看店铺" extra-class="map-section">
      <template #header-right>
        <el-tag v-if="userCity" type="info" size="small" class="city-tag">当前城市：{{ userCity }}</el-tag>
        <el-tag v-else type="warning" size="small" class="city-tag">未设置城市，请在个人中心设置</el-tag>
      </template>
      <div class="map-wrap">
        <div class="map-box" ref="mapBoxRef">
          <div class="map-grid-bg"></div>
          <div class="map-user">
            <span class="map-user-pulse"></span>
            <span class="map-user-dot"></span>
            <span class="map-user-label">你在这里</span>
          </div>
          <div
            v-for="shop in nearbyShops"
            :key="String(shop.id)"
            class="map-pin"
            :style="{ left: String(shop.x) + '%', top: String(shop.y) + '%' }"
            @mouseenter="hoverShop = shop"
            @mouseleave="hoverShop = null"
            @click="openShop(shop)"
          >
            <span class="map-pin-index">{{ shop.index }}</span>
          </div>
          <transition name="tooltip-fade">
            <div v-if="hoverShop" class="map-tooltip" :style="tooltipStyle">
              <img v-lazy="getImage(hoverShop)" :alt="hoverShop.name" class="tooltip-img" />
              <div class="tooltip-content">
                <div class="tooltip-header">
                  <span class="tooltip-name">{{ hoverShop.name }}</span>
                  <span class="tooltip-rating">★ {{ hoverShop.rating }}</span>
                </div>
                <div class="tooltip-meta">
                  <el-tag size="small" type="warning">{{ hoverShop.cuisine }}</el-tag>
                  <span class="tooltip-city">{{ hoverShop.city }}</span>
                </div>
                <div class="tooltip-desc">{{ hoverShop.address }}</div>
                <div class="tooltip-footer">
                  <span class="tooltip-price">¥{{ hoverShop.avgPrice }}/人</span>
                </div>
              </div>
            </div>
          </transition>
          <div class="map-legend">
            <span class="legend-item"><span class="dot user"></span>用户位置</span>
            <span class="legend-item"><span class="dot shop"></span>餐厅</span>
            <span class="legend-hint">数字与右侧列表对应</span>
          </div>
        </div>
        <div class="map-shops">
          <div class="map-shops-title">🏪 附近餐厅（{{ nearbyShops.length }}家）</div>
          <div class="map-shop-list">
            <div
              v-for="shop in nearbyShops"
              :key="String(shop.id)"
              class="map-shop-card"
              :class="{ active: activeShopId === shop.id }"
              @click="openShop(shop)"
            >
              <span class="map-shop-idx">{{ shop.index }}</span>
              <img v-lazy="getImage(shop)" :alt="shop.name" class="map-shop-img" />
              <div class="map-shop-info">
                <div class="map-shop-header">
                  <span class="map-shop-name">{{ shop.name }}</span>
                  <el-tag :type="getBusinessStatusTagType(shop)" size="small">
                    {{ getBusinessStatusText(shop) }}
                  </el-tag>
                </div>
                <div class="map-shop-meta">
                  <el-tag size="small" type="warning">{{ shop.cuisine }}</el-tag>
                  <span class="map-shop-rating">★ {{ shop.rating }}</span>
                </div>
                <div class="map-shop-addr">{{ shop.address }}</div>
                <div class="map-shop-price">人均 ¥{{ shop.avgPrice }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </SectionCard>

    <SectionCard title="" :show-header="false" extra-class="season-section">
      <div class="season-row">
        <div class="season-explain">
          <div class="season-badge">{{ currentSeason.name }}</div>
          <h2>{{ currentSeason.emoji }} {{ currentSeason.title }}</h2>
          <p class="season-desc">{{ currentSeason.desc }}</p>
          <div class="season-reasons">
            <div class="season-reason" v-for="(item, idx) in currentSeason.items" :key="String(idx)">
              <span class="season-reason-icon">{{ item.icon }}</span>
              <div>
                <div class="season-reason-title">{{ item.name }}</div>
                <div class="season-reason-text">{{ item.reason }}</div>
              </div>
            </div>
          </div>
        </div>
        <div id="seasonChart" ref="seasonChartRef" class="season-chart"></div>
      </div>
    </SectionCard>

    <SectionCard title="💡 提交建议" subtitle="您的建议是我们进步的动力" extra-class="suggestion-section">
      <div class="suggestion-form">
        <div class="suggestion-row">
          <el-select v-model="suggestionForm.type" placeholder="请选择建议类型" class="suggestion-select">
            <el-option label="功能建议" value="功能建议" />
            <el-option label="Bug反馈" value="Bug反馈" />
            <el-option label="服务建议" value="服务建议" />
            <el-option label="其他" value="其他" />
          </el-select>
        </div>
        <div class="suggestion-row">
          <el-input v-model="suggestionForm.title" placeholder="请输入建议标题" />
        </div>
        <div class="suggestion-row">
          <el-input v-model="suggestionForm.userName" placeholder="您的昵称（选填）" />
          <el-input v-model="suggestionForm.userEmail" placeholder="联系邮箱（选填）" />
        </div>
        <div class="suggestion-row">
          <el-input v-model="suggestionForm.content" type="textarea" :rows="4" placeholder="请详细描述您的建议或反馈..." />
        </div>
        <div class="suggestion-submit">
          <el-button type="primary" :loading="suggestionLoading" @click="submitSuggestion">提交建议</el-button>
        </div>
      </div>
    </SectionCard>

    <div style="height: 20px"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick, computed } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import axios from "../utils/request";
import * as echarts from "echarts";
import SectionCard from "../components/SectionCard.vue";
import RankCard from "../components/RankCard.vue";
import StatCard from "../components/StatCard.vue";

const router = useRouter();

const totalRestaurants = ref(0);
const totalCuisines = ref(0);
const totalCities = ref(0);

const notices = ref([]);
const latestNotice = computed(() => {
  if (!Array.isArray(notices.value) || notices.value.length === 0) return null;
  return notices.value.reduce((latest, notice) => {
    return !latest || (notice.createTime && notice.createTime > latest.createTime) ? notice : latest;
  }, null);
});

const newDishes = ref([]);
const salesTop5 = ref([]);
const favoritesTop5 = ref([]);

const nearbyShops = ref([]);
const activeShopId = ref(null);
const hoverShop = ref(null);
const userCity = ref("");
const mapBoxRef = ref(null);

const tooltipStyle = computed(() => {
  if (!hoverShop.value) return {};
  const { x, y } = hoverShop.value;
  const tooltipWidth = 240;
  const tooltipHeight = 160;
  let mapWidth = 680;
  let mapHeight = 480;
  if (mapBoxRef.value) {
    const rect = mapBoxRef.value.getBoundingClientRect();
    mapWidth = rect.width;
    mapHeight = rect.height;
  }
  const pointX = (x / 100) * mapWidth;
  const pointY = (y / 100) * mapHeight;
  let transformX = 20;
  let transformY = -50;
  if (pointX + tooltipWidth + 20 > mapWidth) transformX = -(tooltipWidth + 20);
  if (pointY + tooltipHeight + 20 > mapHeight) transformY = -(tooltipHeight + 20);

  return {
    left: `${x}%`,
    top: `${y}%`,
    transform: `translate(${transformX}px, ${transformY}px)`,
  };
});

const openShop = (shop) => {
  activeShopId.value = shop.id;
  router.push(`/restaurant/${shop.id}`);
};

const currentSeason = ref({ name: '', emoji: '', title: '', desc: '', items: [] });
const seasonChartRef = ref(null);
let seasonChartInstance = null;

const getImage = (item) => {
  if (!item) return "";
  const imageUrl = item.imageUrl || "";
  if (!imageUrl) return `https://picsum.photos/seed/${item.id || "food"}/500/320`;
  if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) return imageUrl;
  const urls = imageUrl.split(",").filter((url) => url.trim());
  if (urls.length === 0) return `https://picsum.photos/seed/${item.id || "food"}/500/320`;
  let first = urls[0].trim();
  if (first.startsWith("/")) first = `http://localhost:8081${first}`;
  else first = `http://localhost:8081/${first}`;
  return first;
};

const goSearch = () => router.push("/search");
const goDetail = (item) => router.push(`/restaurant/${item.id}`);

const getBusinessStatusTagType = (shop) => {
  return (shop.businessStatus === undefined || shop.businessStatus === 1) ? 'success' : 'danger';
};

const getBusinessStatusText = (shop) => {
  return (shop.businessStatus === undefined || shop.businessStatus === 1) ? '营业中' : '休息中';
};

const loadNotices = async () => {
  try {
    const res = await axios.get("/notices/public");
    if (res.data.code === 200) notices.value = res.data.data?.records || [];
  } catch (e) {
    console.error("加载公告失败", e);
    notices.value = [
      { id: 1, title: "系统升级维护通知", content: "平台将于6月30日22:00-24:00进行升级，届时将暂停服务，请谅解。", createTime: "2026-06-28 10:00:00", status: 1 },
      { id: 2, title: "新增5家成都特色餐厅", content: "新增川西坝子、蜀九香等5家成都地道餐厅，欢迎体验。", createTime: "2026-06-27 15:30:00", status: 1 },
    ];
  }
};

const openNotice = (notice) => {
  ElMessage({ message: `📢 ${notice.title}\n\n${notice.content}`, type: "info", duration: 2500, showClose: true, customClass: "notice-message" });
};

const truncateContent = (text, maxLen) => (text && text.length > maxLen ? text.slice(0, maxLen) + "..." : text || "");
const formatTime = (time) => (time ? new Date(time).toLocaleString("zh-CN", { hour12: false }) : "");
const getNoticeBadge = (notice) => {
  const diff = (new Date() - new Date(notice.createTime)) / (1000 * 60 * 60 * 24);
  return diff <= 3 ? "new" : "";
};

const loadStats = async () => {
  try {
    const [restRes, cityRes, cuisineRes] = await Promise.all([
      axios.get("/restaurants/page", { params: { pageNum: 1, pageSize: 1 } }),
      axios.get("/restaurants/cities"),
      axios.get("/restaurants/cuisines"),
    ]);
    totalRestaurants.value = restRes.data.data.total || 0;
    totalCities.value = (cityRes.data.data || []).length;
    totalCuisines.value = (cuisineRes.data.data || []).length;
  } catch (e) {
    console.error("加载统计失败", e);
    totalRestaurants.value = 69;
    totalCities.value = 11;
    totalCuisines.value = 15;
  }
};

const loadNewDishes = async () => {
  try {
    const res = await axios.get("/restaurants/new-dishes");
    if (res.data.code === 200) newDishes.value = res.data.data || [];
  } catch (e) {
    console.error("加载新品失败", e);
    newDishes.value = [
      { id: 1, dishName: "招牌烤鸭", restaurantName: "全聚德烤鸭", city: "北京", cuisine: "北京菜", dishPrice: 198, imageUrl: "/images/quanjude_duck.jpg" },
      { id: 2, dishName: "番茄牛肉锅", restaurantName: "海底捞火锅", city: "北京", cuisine: "火锅", dishPrice: 150, imageUrl: "/images/haidilao.jpg" },
    ];
  }
};

const loadRankings = async () => {
  try {
    const [salesRes, favRes] = await Promise.all([
      axios.get("/restaurants/rankings", { params: { type: "sales" } }),
      axios.get("/restaurants/rankings", { params: { type: "rating" } }),
    ]);
    salesTop5.value = (salesRes.data.data || []).slice(0, 5);
    favoritesTop5.value = (favRes.data.data || []).slice(0, 5);
  } catch (e) {
    console.error("加载排行榜失败", e);
  }
};

const loadNearbyMap = async () => {
  try {
    let city = '';
    const userStr = localStorage.getItem('user');
    if (userStr) {
      const userInfo = JSON.parse(userStr);
      if (userInfo.preferCity) city = userInfo.preferCity;
    }
    if (!city) {
      const token = localStorage.getItem("token");
      if (token) {
        try {
          const profileRes = await axios.get("/user/profile");
          if (profileRes.data.code === 200 && profileRes.data.data) city = profileRes.data.data.preferCity || "";
        } catch (e) { console.log("获取城市信息失败"); }
      }
    }
    userCity.value = city;
    const params = city ? { city } : {};
    const res = await axios.get("/restaurants/nearby-map", { params });
    if (res.data.code === 200) nearbyShops.value = res.data.data || [];
  } catch (e) { console.error("加载附近店铺失败", e); }
};

const loadSeasonRecommendation = async () => {
  try {
    const res = await axios.get('/season/recommendation');
    if (res.data.code === 200 && res.data.data) currentSeason.value = res.data.data;
  } catch (e) {
    console.error('加载季节推荐失败', e);
    const m = new Date().getMonth() + 1;
    if (m >= 3 && m <= 5) {
      currentSeason.value = { name: '春季 · 三月至五月', emoji: '🌱', title: '万物尝鲜 · 清淡开胃', desc: '春回大地，食材鲜嫩上市，宜食清淡、养肝明目之味。', items: [{ icon: '🥟', name: '东北饺子', reason: '初春野菜入馅，鲜香解腻' }, { icon: '🍲', name: '浙菜腌笃鲜', reason: '春笋 + 鲜肉，慢炖出汤中极品' }, { icon: '🥗', name: '日料刺身', reason: '鱼类正肥，生食营养更完整' }, { icon: '🍵', name: '粤菜靓汤', reason: '温补清润，适合春夏过渡' }] };
    } else if (m >= 6 && m <= 8) {
      currentSeason.value = { name: '夏季 · 六月至八月', emoji: '☀️', title: '清凉解暑 · 轻食低卡', desc: '夏季炎热，宜食清淡爽口、低热量菜品，补水消暑两不误。', items: [{ icon: '🥗', name: '轻食沙拉', reason: '低卡路里高纤维，减脂首选' }, { icon: '🍜', name: '西北凉面', reason: '清爽开胃，炎热天一口回魂' }, { icon: '🍣', name: '日料寿司', reason: '冷食 + 清爽，夏天最爱的日料' }, { icon: '🍧', name: '粤式糖水', reason: '清热润肺，饭后甜品不二之选' }] };
    } else if (m >= 9 && m <= 11) {
      currentSeason.value = { name: '秋季 · 九月至十一月', emoji: '🍂', title: '贴秋膘 · 温补肥美', desc: '秋高气爽，膏蟹肥美，正是进补好时节，粤菜、湘菜、川菜正当季。', items: [{ icon: '🦀', name: '粤式大闸蟹', reason: '膏黄肥美，金秋第一美味' }, { icon: '🌶️', name: '湘味小炒', reason: '微凉秋夜，辣得刚刚好' }, { icon: '🥘', name: '川菜毛血旺', reason: '开胃暖身，秋冬人气菜品' }, { icon: '🍛', name: '北京烤鸭', reason: '皮酥肉嫩，最适合团聚时节' }] };
    } else {
      currentSeason.value = { name: '冬季 · 十二月至二月', emoji: '❄️', title: '暖胃暖心 · 火锅最盛', desc: '寒风凛冽，火锅正当时，热汤、焖煮、炖煲齐上阵，驱寒进补首选。', items: [{ icon: '🍲', name: '海底捞火锅', reason: '热辣汤底，冬日聚餐人气王' }, { icon: '🥘', name: '老四川火锅', reason: '牛油麻辣，暖到胃里的正宗味' }, { icon: '🍜', name: '潮汕牛肉火锅', reason: '清汤鲜甜，冬日健康火锅首选' }, { icon: '🍚', name: '北京铜锅涮肉', reason: '传统炭锅，羊肉涮得刚刚好' }] };
    }
  }
};

const renderSeasonChart = (data) => {
  if (!seasonChartInstance) return;
  const months = data.months || ["1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"];
  const series = data.series || [
    { name: "火锅", data: [10, 12, 15, 18, 20, 22, 25, 30, 28, 25, 22, 20] },
    { name: "川菜", data: [8, 10, 12, 15, 18, 20, 22, 25, 28, 26, 22, 18] },
    { name: "粤菜", data: [12, 14, 16, 18, 20, 22, 20, 18, 16, 14, 12, 10] },
    { name: "湘菜", data: [5, 7, 10, 13, 16, 18, 20, 22, 25, 28, 24, 20] },
    { name: "西北菜", data: [3, 5, 8, 10, 12, 15, 18, 20, 22, 20, 18, 15] },
  ];

  const option = {
    tooltip: { trigger: "axis", axisPointer: { type: "cross" } },
    legend: { data: series.map((s) => s.name), bottom: 0, textStyle: { color: "#555" } },
    grid: { left: 40, right: 20, top: 20, bottom: 50 },
    xAxis: { type: "category", data: months, boundaryGap: false, axisLabel: { color: "#666" } },
    yAxis: { type: "value", name: "热度", axisLabel: { color: "#888" } },
    color: ["#e67e22", "#c0392b", "#d35400", "#f39c12", "#27ae60", "#3498db", "#8e44ad", "#16a085", "#2c3e50"],
    series: series.map((s) => ({ name: s.name, type: "line", data: s.data, smooth: true, symbolSize: 6, lineStyle: { width: 2.5 }, emphasis: { focus: "series" } })),
  };
  seasonChartInstance.setOption(option, true);
};

const loadSeasonalTrend = async () => {
  try {
    const res = await axios.get("/restaurants/seasonal-trend");
    if (res.data.code === 200 && seasonChartInstance) renderSeasonChart(res.data.data);
    else renderSeasonChart({});
  } catch (e) {
    console.error("加载季节趋势失败", e);
    renderSeasonChart({});
  }
};

const initCharts = async () => {
  await nextTick();
  if (seasonChartRef.value) seasonChartInstance = echarts.init(seasonChartRef.value);
  await loadSeasonalTrend();
};

const debounce = (fn, delay) => {
  let timer = null;
  return (...args) => { clearTimeout(timer); timer = setTimeout(() => fn(...args), delay); };
};

const handleResize = debounce(() => { seasonChartInstance?.resize(); }, 200);

const suggestionForm = ref({ type: "", title: "", userName: "", userEmail: "", content: "" });
const suggestionLoading = ref(false);

const submitSuggestion = async () => {
  if (!suggestionForm.value.type) { ElMessage.warning("请选择建议类型"); return; }
  if (!suggestionForm.value.title.trim()) { ElMessage.warning("请输入建议标题"); return; }
  if (!suggestionForm.value.content.trim()) { ElMessage.warning("请输入建议内容"); return; }
  suggestionLoading.value = true;
  try {
    const res = await axios.post("/suggestion/submit", null, {
      params: { type: suggestionForm.value.type, title: suggestionForm.value.title, userName: suggestionForm.value.userName, userEmail: suggestionForm.value.userEmail, content: suggestionForm.value.content },
    });
    if (res.data.code === 200) {
      ElMessage.success(res.data.message);
      suggestionForm.value = { type: "", title: "", userName: "", userEmail: "", content: "" };
    } else { ElMessage.error(res.data.message || "提交失败"); }
  } catch (e) { ElMessage.error("提交失败，请稍后重试"); } finally { suggestionLoading.value = false; }
};

onMounted(async () => {
  await Promise.all([loadStats(), loadNotices(), loadNewDishes(), loadRankings(), loadNearbyMap(), loadSeasonRecommendation()]);
  await initCharts();
  window.addEventListener('resize', handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  seasonChartInstance?.dispose();
});
</script>

<style scoped>
.home-page {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 100vh;
  background: linear-gradient(135deg, #f8f6f3 0%, #f0ebe6 100%);
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes pulseSoft {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

@keyframes slideInRight {
  from { opacity: 0; transform: translateX(20px); }
  to { opacity: 1; transform: translateX(0); }
}

.animate-fade-in-up { animation: fadeInUp 0.6s ease-out forwards; }
.animate-slide-in-right { animation: slideInRight 0.5s ease-out forwards; }

.hero {
  background: linear-gradient(135deg, #e67e22 0%, #f39c12 50%, #f1c40f 100%);
  border-radius: 24px;
  padding: 40px 44px;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
  box-shadow: 0 12px 40px rgba(230, 126, 34, 0.35);
  position: relative;
  overflow: hidden;
}

.hero::before {
  content: '';
  position: absolute;
  top: -50%; right: -20%;
  width: 300px; height: 300px;
  background: radial-gradient(circle, rgba(255,255,255,0.15) 0%, transparent 70%);
  border-radius: 50%;
}

.hero::after {
  content: '';
  position: absolute;
  bottom: -30%; left: -10%;
  width: 200px; height: 200px;
  background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 70%);
  border-radius: 50%;
}

.hero-left h1 { font-size: 32px; margin: 0 0 8px 0; font-weight: 700; }
.hero-sub { font-size: 15px; opacity: 0.95; margin: 0 0 18px 0; }
.hero-btn { background: #fff8f0; color: #e67e22; border: none; font-weight: 600; padding: 10px 24px; border-radius: 25px; }
.hero-btn:hover { transform: translateY(-2px); background: #ffffff; color: #e67e22; }
.hero-right { display: flex; gap: 14px; }

.notice-section {
  background: linear-gradient(135deg, #fef9f0, #fff7ed);
  border-left: 4px solid #e67e22;
}

.notice-scroll { display: flex; flex-direction: column; gap: 10px; max-height: 200px; overflow-y: auto; padding-right: 6px; }
.notice-item { display: flex; align-items: center; gap: 14px; padding: 12px 16px; background: white; border-radius: 10px; cursor: pointer; transition: all 0.2s; border: 1px solid transparent; }
.notice-item:hover { background: #fff8ee; border-color: #f1d59a; transform: translateX(4px); box-shadow: 0 2px 8px rgba(230, 126, 34, 0.08); }

.notice-badge { flex-shrink: 0; background: #e74c3c; color: white; font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 10px; height: 20px; line-height: 20px; }
.notice-badge.new { background: #e74c3c; }
.notice-badge:not(.new) { background: transparent; color: transparent; width: 0; padding: 0; }

.notice-content { flex: 1; min-width: 0; }
.notice-title { font-size: 15px; font-weight: 600; color: #2c3e50; margin-bottom: 4px; }
.notice-preview { font-size: 13px; color: #666; line-height: 1.5; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.notice-meta { display: flex; gap: 12px; margin-top: 4px; font-size: 12px; color: #999; }
.notice-status { padding: 0 6px; border-radius: 4px; font-size: 11px; }
.notice-status.published { background: #e8f5e9; color: #2e7d32; }
.notice-status.draft { background: #f5f5f5; color: #999; }
.notice-arrow { font-size: 18px; color: #ccc; transition: 0.2s; }
.notice-item:hover .notice-arrow { color: #e67e22; transform: translateX(4px); }

.city-tag { margin-left: auto; }

.carousel-slide { position: relative; width: 100%; height: 100%; cursor: pointer; overflow: hidden; }
.carousel-image-wrap { position: absolute; top: 0; left: 0; width: 100%; height: 100%; }
.carousel-image { width: 100%; height: 100%; object-fit: cover; transition: transform 0.6s; }
.carousel-slide:hover .carousel-image { transform: scale(1.05); }
.carousel-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: linear-gradient(135deg, rgba(44, 62, 80, 0.75) 0%, rgba(44, 62, 80, 0.4) 60%, rgba(44, 62, 80, 0.1) 100%); pointer-events: none; }

.carousel-info { position: absolute; bottom: 0; left: 0; right: 0; padding: 30px 30px 26px; color: white; }
.carousel-tag { display: inline-block; background: linear-gradient(135deg, #e67e22, #f39c12); padding: 4px 14px; border-radius: 16px; font-size: 13px; font-weight: 700; margin-bottom: 10px; box-shadow: 0 3px 10px rgba(230, 126, 34, 0.4); }
.carousel-title { margin: 0 0 6px 0; font-size: 24px; font-weight: 700; text-shadow: 0 2px 8px rgba(0, 0, 0, 0.3); }
.carousel-restaurant { margin: 0 0 10px 0; font-size: 14px; opacity: 0.9; }

.carousel-footer { display: flex; justify-content: space-between; align-items: center; }
.carousel-price { font-size: 28px; font-weight: 700; color: #f39c12; text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3); }
.carousel-arrow { font-size: 14px; font-weight: 600; color: #f39c12; }

.rank-section { display: flex; gap: 16px; flex-wrap: wrap; }

.map-section .map-wrap { display: flex; gap: 20px; }
.map-box { position: relative; flex: 1; height: 480px; border-radius: 14px; background: radial-gradient(circle at 50% 50%, #fff5e5 0%, #ffe9c7 55%, #fdd98e 100%); overflow: hidden; border: 1px solid #f1d59a; }
.map-grid-bg { position: absolute; inset: 0; background-image: linear-gradient(rgba(230, 126, 34, 0.08) 1px, transparent 1px), linear-gradient(90deg, rgba(230, 126, 34, 0.08) 1px, transparent 1px); background-size: 40px 40px; }

.map-user { position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%); display: flex; flex-direction: column; align-items: center; }
.map-user-pulse { position: absolute; width: 56px; height: 56px; border-radius: 50%; background: rgba(52, 152, 219, 0.25); animation: pulse 2s infinite; }
.map-user-dot { width: 20px; height: 20px; border-radius: 50%; background: #3498db; border: 3px solid white; box-shadow: 0 0 12px rgba(52, 152, 219, 0.7); margin-top: 18px; position: relative; z-index: 2; }
.map-user-label { margin-top: 6px; font-size: 12px; background: #3498db; color: white; padding: 2px 10px; border-radius: 10px; white-space: nowrap; position: relative; z-index: 2; }

@keyframes pulse {
  0% { transform: scale(0.6); opacity: 1; }
  100% { transform: scale(1.8); opacity: 0; }
}

.map-pin { position: absolute; transform: translate(-50%, -50%); cursor: pointer; z-index: 3; }
.map-pin-index { display: flex; align-items: center; justify-content: center; width: 26px; height: 26px; border-radius: 50%; background: #e67e22; color: white; font-size: 12px; font-weight: 700; border: 2px solid white; box-shadow: 0 2px 8px rgba(230, 126, 34, 0.5); transition: 0.2s; }
.map-pin:hover .map-pin-index { background: #c0392b; transform: scale(1.2); }

.map-tooltip { position: absolute; z-index: 20; width: 240px; background: white; border-radius: 12px; box-shadow: 0 6px 20px rgba(0, 0, 0, 0.15); overflow: hidden; pointer-events: none; }
.tooltip-img { width: 100%; height: 100px; object-fit: cover; }
.tooltip-content { padding: 10px 12px 12px; }
.tooltip-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.tooltip-name { font-size: 14px; font-weight: 700; color: #2c3e50; max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tooltip-rating { font-size: 13px; color: #f39c12; font-weight: 600; }
.tooltip-meta { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; }
.tooltip-city { font-size: 12px; color: #888; }
.tooltip-desc { font-size: 12px; color: #666; line-height: 1.4; margin-bottom: 6px; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.tooltip-footer { display: flex; justify-content: flex-end; }
.tooltip-price { font-size: 15px; font-weight: 700; color: #e67e22; }

.tooltip-fade-enter-active { animation: tooltip-in 0.2s ease-out; }
.tooltip-fade-leave-active { animation: tooltip-out 0.15s ease-in; }

@keyframes tooltip-in {
  0% { opacity: 0; transform: translate(20px, -50%) scale(0.9); }
  100% { opacity: 1; transform: translate(20px, -50%) scale(1); }
}

@keyframes tooltip-out {
  0% { opacity: 1; transform: translate(20px, -50%) scale(1); }
  100% { opacity: 0; transform: translate(20px, -50%) scale(0.9); }
}

.map-legend { position: absolute; bottom: 12px; left: 12px; background: rgba(255, 255, 255, 0.9); padding: 8px 14px; border-radius: 10px; display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: #555; }
.legend-item { display: flex; align-items: center; gap: 6px; }
.legend-item .dot { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
.legend-item .dot.user { background: #3498db; }
.legend-item .dot.shop { background: #e67e22; }
.legend-hint { color: #999; font-size: 11px; margin-top: 2px; }

.map-shops { width: 340px; border-left: 1px solid #f1e6d3; padding-left: 16px; flex-shrink: 0; }
.map-shops-title { font-size: 15px; font-weight: 600; color: #2c3e50; margin-bottom: 12px; padding-bottom: 8px; border-bottom: 1px dashed #f1e6d3; }
.map-shop-list { max-height: 430px; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; padding-right: 4px; }
.map-shop-card { display: flex; align-items: center; gap: 10px; padding: 10px; background: #faf7f1; border-radius: 12px; cursor: pointer; border: 2px solid transparent; transition: 0.2s; }
.map-shop-header { display: flex; justify-content: space-between; align-items: center; width: 100%; margin-bottom: 4px; }
.map-shop-card:hover, .map-shop-card.active { background: #fff2dc; border-color: #f6b93b; transform: translateX(2px); }
.map-shop-idx { width: 24px; height: 24px; border-radius: 6px; background: #e67e22; color: white; font-weight: 700; display: flex; align-items: center; justify-content: center; font-size: 12px; flex-shrink: 0; }
.map-shop-img { width: 56px; height: 56px; border-radius: 10px; object-fit: cover; background: #f5f0eb; flex-shrink: 0; }
.map-shop-info { flex: 1; min-width: 0; }
.map-shop-name { font-size: 14px; font-weight: 600; color: #2c3e50; margin-bottom: 3px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.map-shop-meta { display: flex; align-items: center; gap: 6px; margin-bottom: 3px; font-size: 11px; }
.map-shop-rating { color: #e67e22; font-weight: 600; }
.map-shop-addr { color: #888; font-size: 11px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; margin-bottom: 2px; }
.map-shop-price { font-size: 12px; color: #e67e22; font-weight: 600; }

.season-row { display: flex; gap: 24px; align-items: stretch; }
.season-explain { flex: 0 0 360px; background: linear-gradient(135deg, #fff8f0 0%, #fff5e6 100%); padding: 24px; border-radius: 16px; position: relative; box-shadow: 0 2px 12px rgba(230, 126, 34, 0.06); }
.season-explain::before { content: ''; position: absolute; top: 0; left: 0; right: 0; height: 3px; background: linear-gradient(90deg, #e67e22, #f39c12, #f1c40f); border-radius: 16px 16px 0 0; }
.season-badge { display: inline-block; background: linear-gradient(135deg, #e67e22, #f39c12); color: white; padding: 5px 16px; border-radius: 14px; font-size: 12px; font-weight: 600; margin-bottom: 12px; box-shadow: 0 2px 8px rgba(230, 126, 34, 0.25); }
.season-explain h2 { margin: 0 0 10px 0; font-size: 22px; color: #2c3e50; font-weight: 700; }
.season-desc { color: #666; font-size: 13px; line-height: 1.7; margin: 0 0 18px 0; }

.season-reasons { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.season-reason { display: flex; flex-direction: column; gap: 8px; padding: 14px; background: white; border-radius: 12px; align-items: center; text-align: center; transition: all 0.3s ease; border: 1px solid #f0e6d8; cursor: default; }
.season-reason:hover { transform: translateY(-3px); box-shadow: 0 6px 20px rgba(230, 126, 34, 0.12); border-color: #f3d09a; }
.season-reason-icon { font-size: 32px; flex-shrink: 0; filter: drop-shadow(0 2px 4px rgba(0,0,0,0.08)); }
.season-reason-title { font-size: 14px; font-weight: 600; color: #2c3e50; margin: 0; }
.season-reason-text { font-size: 11px; color: #888; line-height: 1.5; margin: 0; }

.season-chart { flex: 1; height: 360px; min-width: 0; }

.suggestion-section { background: white; border-radius: 20px; padding: 28px 32px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04); }
.suggestion-form { max-width: 700px; margin: 0 auto; }
.suggestion-row { display: flex; gap: 12px; margin-bottom: 14px; }
.suggestion-row :deep(.el-input), .suggestion-row :deep(.el-select) { flex: 1; }
.suggestion-select { width: 100%; }
.suggestion-submit { display: flex; justify-content: flex-end; margin-top: 16px; }

@media (max-width: 1000px) {
  .rank-section { flex-direction: column; }
  .map-wrap { flex-direction: column; }
  .map-shops { width: 100%; border-left: none; border-top: 1px solid #f1e6d3; padding-left: 0; padding-top: 16px; }
  .season-row { flex-direction: column; }
  .season-explain { flex: none; }
}

@media (max-width: 600px) {
  .home-page { padding: 12px; }
  .hero { flex-direction: column; text-align: center; padding: 24px; }
  .hero-left h1 { font-size: 22px; }
  .section-header h2 { font-size: 16px; }
  .rank-card { min-width: 100%; }
  .suggestion-row { flex-direction: column; }
  .notice-item { flex-wrap: wrap; gap: 8px; }
  .notice-badge.new { display: none; }
}
</style>

<style>
.notice-message .el-message__content {
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 300px;
  overflow-y: auto;
  text-align: left;
}
</style>