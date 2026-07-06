<!--
  ================================================================
  搜索页面组件（Search.vue）
  功能：餐厅搜索 + 多维度筛选（城市、菜系、价格） + 排序 + 分页
  数据来源：后端 /restaurants/page 接口（支持关键词搜索和单条件筛选）
  前端负责多选过滤、价格区间过滤和排序，以减轻后端压力
  ================================================================
-->
<template>
  <div class="search-page">
    <!-- ==========================================================
         顶部搜索区
         - 标题 + 提示文字
         - 关键词输入框 + 搜索按钮
         - 结果统计 + 重置筛选按钮
         ========================================================== -->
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
      <!-- 结果摘要：显示总数和当前应用的筛选条件 -->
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

    <!-- ==========================================================
         筛选条件区
         包含：城市、菜系、价格、排序 四行筛选器
         每行都有多个 Chip（标签按钮），点击切换激活状态
         ========================================================== -->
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

      <!-- 人均价格区间筛选 -->
      <div class="filter-row">
        <div class="filter-label">💰 价格</div>
        <div class="filter-options">
          <!-- “全部”按钮：清空价格区间 -->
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
          <!-- 预定义价格区间 -->
          <button
            v-for="range in priceRanges"
            :key="range.label"
            class="filter-chip"
            :class="{ active: priceRange && priceRange.label === range.label }"
            @click="selectPrice(range)"
          >{{ range.label }}</button>
        </div>
      </div>

      <!-- 排序选项 -->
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

    <!-- ==========================================================
         餐厅卡片列表
         使用 grid 布局展示餐厅卡片
         每张卡片包含图片、名称、标签、地址、简介和查看详情按钮
         ========================================================== -->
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

     <!-- 空状态：无数据时显示 Element Plus 的 empty 组件 -->
    <div v-if="!loading && restaurants.length === 0" class="empty-state">
      <el-empty description="没有找到符合条件的餐厅，换个条件试试吧~" />
    </div>

    <!-- 加载骨架屏：Element Plus 的 Skeleton 组件 -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- 分页组件 -->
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
/**
 * 搜索页面脚本
 * 使用 Vue 3 组合式 API（<script setup> 语法糖）
 * 功能：加载筛选选项、处理搜索、多条件过滤、排序、分页
 */

// ============================================================
// 导入依赖
// ============================================================
import { ref, onMounted, nextTick } from "vue";
import { useRouter, useRoute } from "vue-router";
import axios from "../utils/request";
import { ElMessage } from "element-plus";

const router = useRouter();
const route = useRoute();
// ============================================================
// 响应式状态
// ============================================================

// 搜索关键词（双向绑定）
const keyword = ref("");
// 加载状态（控制骨架屏和按钮禁用）
const loading = ref(false);
// 当前页展示的餐厅列表（分页后）
const restaurants = ref([]);
// 符合条件的餐厅总数（用于分页和结果摘要）
const total = ref(0);
// 当前页码（从 1 开始）
const pageNum = ref(1);
// 每页展示条数（固定为6，也可改为用户可调）
const pageSize = ref(6);

// ---------- 筛选数据 ----------
// 所有城市列表（从后端获取）
const cities = ref([]);
// 所有菜系列表（从后端获取
const cuisines = ref([]);
// 当前激活的城市（多选）
const activeCities = ref([]);
// 当前激活的菜系（多选）
const activeCuisines = ref([]);
// 当前选中的价格区间（null 表示全部）
const priceRange = ref(null);
// 预定义价格区间
const priceRanges = [
  { label: "实惠（¥50以下）", max: 50 },
  { label: "中等（¥50-150）", min: 50, max: 150 },
  { label: "高档（¥150以上）", min: 150 },
];

// ---------- 排序 ----------
// 当前排序方式
const sortBy = ref("rating");
const sortOptions = [
  { key: "rating", label: "评分最高" },
  { key: "price_asc", label: "价格由低到高" },
  { key: "price_desc", label: "价格由高到低" },
  { key: "newest", label: "最新上架" },
];

// ---------- 口味-菜系映射（用于从词云跳转） ----------
// 该映射由后端 /user/stats/flavor-cuisine-map 提供
// 用于将用户从首页点击的口味（如“辣”）映射到对应的菜系列表
const flavorCuisineMap = ref({});

// ============================================================
// 辅助函数
// ============================================================

/**
 * 获取餐厅的图片 URL
 * 处理多种格式：完整URL、相对路径、逗号分隔多图
 * 若无图片则使用 picsum 占位图
 *
 * @param {Object} item - 餐厅对象，需包含 imageUrl 和 id
 * @returns {string} 可用于 img 标签的 src 属性值
 */
const getImage = (item) => {
  if (!item) return "";
  let url = (item.imageUrl || "").trim();
  if (url) {
    // 如果包含逗号，取第一张图
    if (url.includes(",")) {
      url = url.split(",")[0].trim();
    }
    // 如果是完整URL，直接返回
    if (url.startsWith("http://") || url.startsWith("https://")) {
      return url;
    }
    // 如果是相对路径（以 / 开头），直接返回（由前端基础URL处理）
    if (url.startsWith("/")) {
      return url;
    }
  }
  // 无有效图片时使用 picsum 占位图（seed 保证相同ID显示同一图片）
  return `https://picsum.photos/seed/${item.id || "food"}/400/280`;
};

/**
 * 跳转到餐厅详情页
 * @param {number} id - 餐厅ID
 */
const goDetail = (id) => router.push(`/restaurant/${id}`);

// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载城市和菜系筛选选项（从后端获取）
 * 这些选项用于渲染筛选器的 Chip 列表
 */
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

/**
 * 加载口味-菜系映射表
 * 该映射由后端提供，用于支持从首页词云点击口味后跳转搜索
 */
const loadFlavorMap = async () => {
  try {
    const res = await axios.get("/user/stats/flavor-cuisine-map");
    if (res.data.code === 200) {
      flavorCuisineMap.value = res.data.data || {};
      console.log("✅ 口味-菜系映射加载成功:", flavorCuisineMap.value);
    } else {
      console.warn("加载口味映射失败，使用硬编码降级");
      // 降级方案：使用硬编码映射（保证功能可用）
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

// ============================================================
// 筛选交互函数
// ============================================================

/**
 * 切换城市选中状态（多选）
 * 点击城市标签，若未选则加入，若已选则移除
 * 然后重置页码并重新搜索
 */
const toggleCity = (city) => {
  const idx = activeCities.value.indexOf(city);
  if (idx >= 0) activeCities.value.splice(idx, 1);
  else activeCities.value.push(city);
  pageNum.value = 1;
  loadRestaurants();
};
/**
 * 切换菜系选中状态（多选）
 * 逻辑同 toggleCity
 */
const toggleCuisine = (cuisine) => {
  const idx = activeCuisines.value.indexOf(cuisine);
  if (idx >= 0) activeCuisines.value.splice(idx, 1);
  else activeCuisines.value.push(cuisine);
  pageNum.value = 1;
  loadRestaurants();
};
/**
 * 选择价格区间
 * @param {Object} range - 价格区间对象，包含 label/min/max
 */
const selectPrice = (range) => {
  priceRange.value = range;
  pageNum.value = 1;
  loadRestaurants();
};
/**
 * 选择排序方式
 * @param {string} key - 排序键（rating/price_asc/price_desc/newest）
 */
const selectSort = (key) => {
  sortBy.value = key;
  loadRestaurants();
};
/**
 * 重置所有筛选条件（关键词、城市、菜系、价格、排序）
 * 回到默认状态并重新搜索
 */
const resetFilters = () => {
  keyword.value = "";
  activeCities.value = [];
  activeCuisines.value = [];
  priceRange.value = null;
  sortBy.value = "rating";
  pageNum.value = 1;
  loadRestaurants();
};

// ============================================================
// 核心搜索函数
// ============================================================

/**
 * 加载餐厅列表（核心搜索函数）
 * 流程：
 * 1. 构建请求参数（页码、每页大小、关键词、单城市、单菜系）
 * 2. 调用后端 /restaurants/page 接口获取原始数据
 * 3. 前端进行二次过滤（多城市、多菜系、价格区间）
 * 4. 前端排序
 * 5. 手动分页（由于前端过滤后总数据变化）
 *
 */
const loadRestaurants = async () => {
  loading.value = true;
  try {
    // ----- 1. 构建请求参数 -----
    const params = {
      pageNum: 1,   // 后端分页仅用于获取所有数据，传入1和较大size
      pageSize: 1000,   // 一次性加载所有数据（避免多次请求），若数据量极大需优化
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
    // ----- 2. 请求后端 -----
    console.log("📤 请求参数:", params);
    console.log("📌 激活的菜系:", activeCuisines.value);

    const res = await axios.get("/restaurants/page", { params });
    if (res.data.code === 200) {
      let list = res.data.data.records || [];

      // ----- 3. 前端二次过滤 -----
      // 多城市多选过滤（若选择了多个城市，保留匹配的）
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

      // ----- 4. 排序 -----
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
      // ----- 5. 手动分页 -----
      total.value = list.length;  // 总记录数
      const start = (pageNum.value - 1) * pageSize.value;
      restaurants.value = list.slice(start, start + pageSize.value);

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
/**
 * 分页切换事件
 * 更新页码并重新加载，然后滚动到页面顶部
 */
const handlePageChange = (page) => {
  pageNum.value = page;
  loadRestaurants();
  window.scrollTo({ top: 0, behavior: "smooth" });
};

// ============================================================
// 从 URL 解析口味参数（用于词云跳转）
// ============================================================
/**
 * 解析 URL 中的 flavor 参数
 * 当用户从首页词云点击口味词（如“辣”）时，URL 会携带 ?flavor=辣
 * 该方法根据映射表将口味转换为对应的菜系列表，并自动激活筛选
 */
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

// ============================================================
// 生命周期钩子
// ============================================================

/**
 * 组件挂载时：
 * 1. 加载城市和菜系筛选选项
 * 2. 加载口味-菜系映射表
 * 3. 检查 URL 是否有 flavor 参数，如果有则执行口味搜索
 *    否则加载默认餐厅列表
 */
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
/* ============================================================
   样式（scoped）
   包含：搜索区、筛选器、卡片列表、分页等组件样式
   采用 flex/grid 布局，并适配移动端
   ============================================================ */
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
