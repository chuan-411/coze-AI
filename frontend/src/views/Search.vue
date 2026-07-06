<template>
  <div class="search-page">
    <!-- ===== 搜索标题 + 搜索框 ===== -->
    <div class="search-hero">
      <h1>🔍 发现美味餐厅</h1>
      <p class="search-sub">
        搜索餐厅名称、菜系、地址或关键词，结合筛选条件找到你想要的美味
      </p>
      <div class="search-input-box">
        <div class="search-field">
          <span class="search-field-icon">🔎</span>
          <input
            v-model="keyword"
            class="search-input"
            placeholder="试试 火锅、粤菜、北京、烤鸭 …"
            @keyup.enter="loadRestaurants"
          />
          <button
            class="search-btn"
            :class="{ loading: loading }"
            @click="loadRestaurants"
          >
            <span v-if="loading" class="spinner"></span>
            <span v-else>搜索</span>
          </button>
        </div>
      </div>
      <div class="result-summary" v-if="total >= 0">
        共找到 <span class="highlight">{{ total }}</span> 家餐厅
        <template
          v-if="activeCities.length || activeCuisines.length || priceRange"
        >
          · 已应用筛选
          <button class="reset-btn" @click="resetFilters">重置筛选</button>
        </template>
      </div>
    </div>

    <!-- ===== 筛选条件 ===== -->
    <div class="filter-section">
      <!-- 城市筛选 -->
      <div class="filter-row">
        <div class="filter-label">🏙️ 城市</div>
        <div class="filter-options">
          <button
            v-for="city in cities"
            :key="city"
            class="filter-chip"
            :class="{ active: activeCities.includes(city) }"
            @click="toggleCity(city)"
          >
            {{ city }}
          </button>
        </div>
      </div>

      <!-- 菜系筛选 -->
      <div class="filter-row">
        <div class="filter-label">🍽️ 菜系</div>
        <div class="filter-options">
          <button
            v-for="cuisine in cuisines"
            :key="cuisine"
            class="filter-chip"
            :class="{ active: activeCuisines.includes(cuisine) }"
            @click="toggleCuisine(cuisine)"
          >
            {{ cuisine }}
          </button>
        </div>
      </div>

      <!-- 人均/健康筛选 -->
      <div class="filter-row">
        <div class="filter-label">💰 价格</div>
        <div class="filter-options">
          <button
            class="filter-chip"
            :class="{ active: !priceRange }"
            @click="
              priceRange = null;
              loadRestaurants();
            "
          >
            全部
          </button>
          <button
            v-for="range in priceRanges"
            :key="range.label"
            class="filter-chip"
            :class="{ active: priceRange && priceRange.label === range.label }"
            @click="selectPrice(range)"
          >
            {{ range.label }}
          </button>
        </div>
      </div>

      <!-- 排序 -->
      <div class="filter-row">
        <div class="filter-label">📊 排序</div>
        <div class="filter-options">
          <button
            v-for="opt in sortOptions"
            :key="opt.key"
            class="filter-chip"
            :class="{ active: sortBy === opt.key }"
            @click="selectSort(opt.key)"
          >
            {{ opt.label }}
          </button>
        </div>
      </div>
    </div>

    <!-- ===== 餐厅卡片列表 ===== -->
    <div class="restaurant-list" v-if="!loading && restaurants.length > 0">
      <div
        v-for="r in restaurants"
        :key="r.id"
        class="restaurant-card"
        @click="goDetail(r.id)"
      >
        <div class="card-image-wrap">
          <img :src="getImage(r)" :alt="r.name" class="card-image" />
          <span class="card-price-tag">¥{{ r.avgPrice }}/人</span>
          <span class="card-rating-tag">★ {{ r.rating }}</span>
          <button
            class="favorite-btn"
            :class="{ favorited: isFavorited(r.id) }"
            @click.stop="toggleFavorite(r.id)"
          >
            {{ isFavorited(r.id) ? "❤️" : "🤍" }}
          </button>
        </div>
        <div class="card-content">
          <div class="card-title-row">
            <h3 class="card-title">{{ r.name }}</h3>
          </div>
          <div class="card-tags">
            <span class="mini-tag city">{{ r.city }}</span>
            <span class="mini-tag cuisine">{{ r.cuisine }}</span>
          </div>
          <div class="card-address">📍 {{ r.address }}</div>
          <p class="card-desc">{{ r.description }}</p>
          <div class="card-action">查看餐厅详情 →</div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-if="!loading && restaurants.length === 0" class="empty-state">
      <el-empty description="没有找到符合条件的餐厅，换个条件试试吧~" />
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="!loading && total > 0">
      <el-pagination
        background
        layout="prev, pager, next"
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from "vue";
import { useRouter, useRoute } from "vue-router";
import axios, { checkBatchFavorites } from "../utils/request";
import { ElMessage } from "element-plus";

const router = useRouter();
const route = useRoute();

// ===== 搜索状态 =====
const keyword = ref("");
const loading = ref(false);
const restaurants = ref([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(6);

// ===== 筛选数据 =====
const cities = ref([]);
const cuisines = ref([]);
const activeCities = ref([]);
const activeCuisines = ref([]);
const priceRange = ref(null);

const priceRanges = [
  { label: "实惠（¥50以下）", max: 50 },
  { label: "中等（¥50-150）", min: 50, max: 150 },
  { label: "高档（¥150以上）", min: 150 },
];

// ===== 排序 =====
const sortBy = ref("rating");
const sortOptions = [
  { key: "rating", label: "评分最高" },
  { key: "price_asc", label: "价格由低到高" },
  { key: "price_desc", label: "价格由高到低" },
  { key: "newest", label: "最新上架" },
];

// ===== 口味-菜系映射 =====
const flavorCuisineMap = ref({});

// ===== 收藏状态 =====
const favoriteIds = ref(new Set());
const favoriteLoading = ref({});

const isLoggedIn = () => !!localStorage.getItem("token");

const isFavorited = (restaurantId) => {
  return favoriteIds.value.has(restaurantId);
};

const toggleFavorite = async (restaurantId) => {
  if (!isLoggedIn()) {
    ElMessage.warning("请先登录后再收藏");
    router.push("/login");
    return;
  }
  if (favoriteLoading.value[restaurantId]) return;
  favoriteLoading.value[restaurantId] = true;
  try {
    if (isFavorited(restaurantId)) {
      await axios.delete(`/favorites/${restaurantId}`);
      favoriteIds.value.delete(restaurantId);
      ElMessage.success("已取消收藏");
    } else {
      await axios.post(`/favorites/${restaurantId}`);
      favoriteIds.value.add(restaurantId);
      ElMessage.success("收藏成功");
    }
  } catch (error) {
    ElMessage.error("操作失败，请重试");
  } finally {
    favoriteLoading.value[restaurantId] = false;
  }
};

const loadFavoriteStatus = async (restaurantIds) => {
  if (!isLoggedIn() || !restaurantIds || restaurantIds.length === 0) return;
  try {
    const favorited = await checkBatchFavorites(restaurantIds);
    favoriteIds.value = new Set(favorited);
  } catch (error) {
    console.error("加载收藏状态失败", error);
  }
};

// ===== 图片渲染 =====
const getImage = (item) => {
  if (!item) return "";
  let url = (item.imageUrl || "").trim();
  if (url) {
    if (url.includes(",")) {
      url = url.split(",")[0].trim();
    }
    if (url.startsWith("http://") || url.startsWith("https://")) {
      return url;
    }
    if (url.startsWith("/")) {
      return url;
    }
  }
  return `https://picsum.photos/seed/${item.id || "food"}/400/280`;
};

// ===== 路由跳转 =====
const goDetail = (id) => router.push(`/restaurant/${id}`);

// ===== 加载城市/菜系 =====
const loadFilters = async () => {
  try {
    const [cityRes, cuisineRes] = await Promise.all([
      axios.get("/restaurants/cities"),
      axios.get("/restaurants/cuisines"),
    ]);
    cities.value = cityRes.data.data || [];
    cuisines.value = cuisineRes.data.data || [];
  } catch (e) {
    console.error("加载筛选选项失败", e);
  }
};

// ===== 加载口味-菜系映射 =====
const loadFlavorMap = async () => {
  try {
    const res = await axios.get("/user/stats/flavor-cuisine-map");
    if (res.data.code === 200) {
      flavorCuisineMap.value = res.data.data || {};
      console.log("✅ 口味-菜系映射加载成功:", flavorCuisineMap.value);
    } else {
      console.warn("加载口味映射失败，使用硬编码降级");
      // 降级方案：使用硬编码映射
      flavorCuisineMap.value = {
        辣: ["川菜", "湘菜"],
        麻辣: ["火锅", "麻辣烫"],
        甜: ["浙菜", "本帮菜", "甜品"],
        清淡: ["粤菜"],
        咸鲜: ["北京菜", "鲁菜", "天津菜", "东北菜"],
        酸: ["东南亚菜"],
        西餐: ["西餐"],
        日料: ["日料"],
        西北: ["西北菜", "新疆菜"],
      };
    }
  } catch (e) {
    console.error("加载口味映射失败:", e);
    // 降级方案
    flavorCuisineMap.value = {
      辣: ["川菜", "湘菜"],
      麻辣: ["火锅", "麻辣烫"],
      甜: ["浙菜", "本帮菜", "甜品"],
      清淡: ["粤菜"],
      咸鲜: ["北京菜", "鲁菜", "天津菜", "东北菜"],
      酸: ["东南亚菜"],
      西餐: ["西餐"],
      日料: ["日料"],
      西北: ["西北菜", "新疆菜"],
    };
  }
};

// ===== 筛选交互 =====
const toggleCity = (city) => {
  const idx = activeCities.value.indexOf(city);
  if (idx >= 0) activeCities.value.splice(idx, 1);
  else activeCities.value.push(city);
  pageNum.value = 1;
  loadRestaurants();
};

const toggleCuisine = (cuisine) => {
  const idx = activeCuisines.value.indexOf(cuisine);
  if (idx >= 0) activeCuisines.value.splice(idx, 1);
  else activeCuisines.value.push(cuisine);
  pageNum.value = 1;
  loadRestaurants();
};

const selectPrice = (range) => {
  priceRange.value = range;
  pageNum.value = 1;
  loadRestaurants();
};

const selectSort = (key) => {
  sortBy.value = key;
  loadRestaurants();
};

const resetFilters = () => {
  keyword.value = "";
  activeCities.value = [];
  activeCuisines.value = [];
  priceRange.value = null;
  sortBy.value = "rating";
  pageNum.value = 1;
  loadRestaurants();
};

// ===== 加载餐厅列表 =====
const loadRestaurants = async () => {
  loading.value = true;
  try {
    // 构建请求参数
    const params = {
      pageNum: 1,
      pageSize: 1000,
      keyword: keyword.value.trim() || undefined,
    };

    // 如果只选了一个城市，传给后端
    if (activeCities.value.length === 1) {
      params.city = activeCities.value[0];
    }
    // 如果只选了一个菜系，传给后端
    if (activeCuisines.value.length === 1) {
      params.cuisine = activeCuisines.value[0];
    }

    console.log("📤 请求参数:", params);
    console.log("📌 激活的菜系:", activeCuisines.value);

    const res = await axios.get("/restaurants/page", { params });
    if (res.data.code === 200) {
      let list = res.data.data.records || [];

      // 多城市多选过滤（前端处理）
      if (activeCities.value.length > 1) {
        list = list.filter((r) => activeCities.value.includes(r.city));
      }
      // 多菜系多选过滤（前端处理）
      if (activeCuisines.value.length > 1) {
        list = list.filter((r) => activeCuisines.value.includes(r.cuisine));
      }
      // 价格区间过滤（前端处理）
      if (priceRange.value) {
        list = list.filter((r) => {
          const price = Number(r.avgPrice) || 0;
          if (priceRange.value.min && price < priceRange.value.min)
            return false;
          if (priceRange.value.max && price >= priceRange.value.max)
            return false;
          return true;
        });
      }

      // 排序
      if (sortBy.value === "rating") {
        list.sort((a, b) => (Number(b.rating) || 0) - (Number(a.rating) || 0));
      } else if (sortBy.value === "price_asc") {
        list.sort(
          (a, b) => (Number(a.avgPrice) || 0) - (Number(b.avgPrice) || 0),
        );
      } else if (sortBy.value === "price_desc") {
        list.sort(
          (a, b) => (Number(b.avgPrice) || 0) - (Number(a.avgPrice) || 0),
        );
      } else if (sortBy.value === "newest") {
        list.sort((a, b) => (b.id || 0) - (a.id || 0));
      }

      total.value = list.length;
      const start = (pageNum.value - 1) * pageSize.value;
      restaurants.value = list.slice(start, start + pageSize.value);

      const restaurantIds = restaurants.value.map((r) => r.id);
      await loadFavoriteStatus(restaurantIds);

      console.log(
        `✅ 找到 ${total.value} 家餐厅，当前显示 ${restaurants.value.length} 家`,
      );
    }
  } catch (e) {
    console.error("加载餐厅失败:", e);
    ElMessage.error("加载失败，请重试");
  } finally {
    loading.value = false;
  }
};

const handlePageChange = (page) => {
  pageNum.value = page;
  loadRestaurants();
  window.scrollTo({ top: 0, behavior: "smooth" });
};

// ===== 从 URL 解析口味参数 =====
const parseUrlParams = () => {
  const flavor = route.query.flavor;
  if (!flavor) {
    console.log("ℹ️ 无口味参数");
    return false;
  }

  console.log(`🍽️ 解析口味参数: ${flavor}`);

  // 1. 从映射表中查找对应的菜系
  const matchedCuisines = flavorCuisineMap.value[flavor];
  console.log(`📋 映射到的菜系:`, matchedCuisines);

  if (matchedCuisines && matchedCuisines.length > 0) {
    // 只选择数据库中存在的菜系
    const availableCuisines = cuisines.value || [];
    const validCuisines = matchedCuisines.filter((c) =>
      availableCuisines.includes(c),
    );

    console.log(`✅ 数据库中存在的菜系:`, validCuisines);

    if (validCuisines.length > 0) {
      // 激活菜系筛选
      activeCuisines.value = validCuisines;
      keyword.value = "";
      ElMessage.info(`🍽️ 正在为您加载「${flavor}」口味推荐菜品`);
      console.log(`✅ 已激活菜系:`, activeCuisines.value);

      // 延迟执行搜索
      setTimeout(() => {
        loadRestaurants();
      }, 300);
      return true;
    }
  }

  // 2. 如果映射不存在或没有匹配的菜系，回退到关键词搜索
  console.log(`⚠️ 口味「${flavor}」无匹配菜系，使用关键词搜索`);
  keyword.value = flavor;
  ElMessage.info(`🔍 正在搜索与「${flavor}」相关的餐厅`);
  setTimeout(() => {
    loadRestaurants();
  }, 300);
  return true;
};

// ===== 生命周期 =====
onMounted(async () => {
  // 1. 先加载筛选选项和映射表
  await loadFilters();
  await loadFlavorMap();

  console.log("📌 当前菜系列表:", cuisines.value);
  console.log("📌 口味-菜系映射:", flavorCuisineMap.value);

  // 2. 检查是否有口味参数
  const hasFlavor = route.query.flavor;
  if (hasFlavor) {
    parseUrlParams();
  } else {
    // 没有口味参数，加载默认列表
    loadRestaurants();
  }
});
</script>

<style scoped>
/* 样式保持不变，与之前相同 */
.search-page {
  padding: 20px;
  max-width: 1100px;
  margin: 0 auto;
}

.search-hero {
  background: linear-gradient(135deg, #e67e22, #f39c12);
  border-radius: 20px;
  padding: 30px 36px;
  color: white;
  margin-bottom: 20px;
  box-shadow: 0 8px 24px rgba(230, 126, 34, 0.2);
}
.search-hero h1 {
  margin: 0 0 8px 0;
  font-size: 28px;
  font-weight: 700;
}
.search-sub {
  margin: 0 0 20px 0;
  font-size: 14px;
  opacity: 0.95;
}
.search-input-box {
  margin-top: 4px;
}
.search-field {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 36px;
  padding: 6px 6px 6px 22px;
  box-shadow:
    0 4px 14px rgba(230, 126, 34, 0.2),
    inset 0 0 0 2px rgba(255, 255, 255, 0.6);
  transition: 0.2s;
}
.search-field:focus-within {
  box-shadow:
    0 6px 20px rgba(230, 126, 34, 0.35),
    inset 0 0 0 2px #fff8f0;
  transform: translateY(-1px);
}
.search-field-icon {
  font-size: 18px;
  color: #e67e22;
  margin-right: 10px;
  flex-shrink: 0;
}
.search-input {
  flex: 1;
  border: none;
  outline: none;
  font-size: 15px;
  color: #2c3e50;
  background: transparent;
  padding: 10px 6px;
  height: 36px;
}
.search-input::placeholder {
  color: #b2a48f;
}
.search-btn {
  background: linear-gradient(135deg, #e67e22 0%, #f39c12 100%);
  color: white;
  border: none;
  height: 42px;
  padding: 0 28px;
  border-radius: 30px;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(230, 126, 34, 0.35);
  transition: 0.25s;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
  letter-spacing: 2px;
}
.search-btn:hover:not(.loading) {
  background: linear-gradient(135deg, #d35400 0%, #e67e22 100%);
  transform: translateY(-2px);
  box-shadow: 0 6px 18px rgba(230, 126, 34, 0.45);
}
.search-btn:active:not(.loading) {
  transform: translateY(0);
}
.search-btn.loading {
  opacity: 0.85;
  cursor: not-allowed;
}
.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.45);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
.result-summary {
  margin-top: 16px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.95);
}
.result-summary .highlight {
  font-size: 20px;
  font-weight: 700;
  margin: 0 4px;
  color: #fff;
}
.reset-btn {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 16px;
  padding: 2px 14px;
  font-size: 12px;
  cursor: pointer;
  margin-left: 8px;
  transition: 0.2s;
}
.reset-btn:hover {
  background: #fff;
  color: #e67e22;
}

.filter-section {
  background: white;
  border-radius: 16px;
  padding: 20px 24px;
  margin-bottom: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}
.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px dashed #f0ebe6;
}
.filter-row:last-child {
  border-bottom: none;
}
.filter-label {
  flex: 0 0 80px;
  font-size: 14px;
  color: #555;
  font-weight: 600;
  padding-top: 4px;
}
.filter-options {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.filter-chip {
  padding: 6px 16px;
  border: 1.5px solid #eee;
  background: white;
  color: #555;
  border-radius: 20px;
  cursor: pointer;
  font-size: 13px;
  transition: 0.2s;
}
.filter-chip:hover {
  border-color: #f6b93b;
  color: #e67e22;
}
.filter-chip.active {
  background: #e67e22;
  color: white;
  border-color: #e67e22;
}

/* ===== 餐厅卡片列表 ===== */
.restaurant-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
}
.restaurant-card {
  background: white;
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: 0.25s;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
}
.restaurant-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(230, 126, 34, 0.18);
}
.card-image-wrap {
  position: relative;
  height: 180px;
  background: #f5f0eb;
  overflow: hidden;
}
.card-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: 0.4s;
}
.restaurant-card:hover .card-image {
  transform: scale(1.08);
}
.card-price-tag {
  position: absolute;
  bottom: 10px;
  left: 10px;
  background: linear-gradient(135deg, #e67e22, #f39c12);
  color: white;
  padding: 4px 12px;
  border-radius: 14px;
  font-size: 12px;
  font-weight: 700;
  box-shadow: 0 3px 10px rgba(230, 126, 34, 0.4);
}
.card-rating-tag {
  position: absolute;
  top: 10px;
  right: 10px;
  background: rgba(44, 62, 80, 0.88);
  color: #f1c40f;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 700;
}
.favorite-btn {
  position: absolute;
  top: 10px;
  left: 10px;
  width: 36px;
  height: 36px;
  border: none;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  transition: 0.25s;
  z-index: 10;
}
.favorite-btn:hover {
  transform: scale(1.15);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}
.favorite-btn.favorited {
  background: rgba(231, 76, 60, 0.9);
}
.card-content {
  padding: 14px 16px 16px;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}
.card-title {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: #2c3e50;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-tags {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}
.mini-tag {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 10px;
  font-weight: 600;
}
.mini-tag.city {
  background: #eaf4ff;
  color: #2980b9;
}
.mini-tag.cuisine {
  background: #fff2e0;
  color: #e67e22;
}
.card-address {
  color: #888;
  font-size: 12.5px;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-desc {
  color: #666;
  font-size: 12.5px;
  line-height: 1.6;
  margin: 0 0 10px 0;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.card-action {
  margin-top: auto;
  color: #e67e22;
  font-size: 13px;
  font-weight: 600;
  text-align: right;
}

.empty-state,
.loading-state {
  background: white;
  border-radius: 14px;
  padding: 40px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 24px;
  padding: 16px;
}

@media (max-width: 768px) {
  .search-page {
    padding: 12px;
  }
  .search-hero {
    padding: 20px;
  }
  .search-hero h1 {
    font-size: 22px;
  }
  .filter-row {
    flex-direction: column;
    gap: 8px;
  }
  .filter-label {
    flex: none;
  }
  .restaurant-list {
    grid-template-columns: 1fr;
  }
}
</style>
