<template>
  <div class="home-page">
    <!-- ===== 顶部横幅（移到最上方） ===== -->
    <div class="hero">
      <h1>🍜 AI 智能美食推荐</h1>
      <p>基于 Coze 智能体 · 发现你身边的宝藏餐厅</p>
    </div>

    <!-- ===== 公告栏 ===== -->
    <div class="notice-bar" v-if="notices.length > 0">
      <el-icon><Bell /></el-icon>
      <el-carousel :interval="5000" height="36px" direction="vertical" class="notice-carousel">
        <el-carousel-item v-for="item in notices" :key="item.id">
          <span class="notice-text" @click="goToNoticeDetail(item)">{{ item.title }}</span>
        </el-carousel-item>
      </el-carousel>
      <span class="notice-more" @click="goToNotices">更多公告 →</span>
    </div>

    <!-- ===== 轮播图 ===== -->
    <el-carousel :interval="4000" type="card" height="200px" class="banner-carousel">
      <el-carousel-item v-for="(item, index) in banners" :key="index">
        <div class="banner-item" :style="{ backgroundImage: `url(${item.image})` }">
          <div class="banner-text">
            <h2>{{ item.title }}</h2>
            <p>{{ item.subtitle }}</p>
          </div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <!-- ===== 统计卡片 ===== -->
    <div class="stats">
      <div class="stat-item">
        <span class="stat-num">{{ total }}</span>
        <span class="stat-label">收录餐厅</span>
      </div>
      <div class="stat-item">
        <span class="stat-num">{{ cuisines.length }}</span>
        <span class="stat-label">菜系种类</span>
      </div>
      <div class="stat-item">
        <span class="stat-num">{{ cities.length }}</span>
        <span class="stat-label">覆盖城市</span>
      </div>
    </div>

    <!-- ===== 筛选栏 + 卡片 ===== -->
    <div class="filter-card-row">
      <div class="filter-bar">
        <div class="filter-group">
          <span class="filter-label">🏙️ 城市</span>
          <div class="filter-btns">
            <button
              v-for="city in cities"
              :key="city"
              class="filter-btn"
              :class="{ active: selectedCity === city }"
              @click="selectedCity = city; pageNum = 1; fetchRestaurants()"
            >
              {{ city }}
            </button>
            <button
              class="filter-btn"
              :class="{ active: selectedCity === '' }"
              @click="selectedCity = ''; pageNum = 1; fetchRestaurants()"
            >
              全部
            </button>
          </div>
        </div>
        <div class="filter-group">
          <span class="filter-label">🍽️ 菜系</span>
          <div class="filter-btns">
            <button
              v-for="cuisine in cuisines"
              :key="cuisine"
              class="filter-btn"
              :class="{ active: selectedCuisine === cuisine }"
              @click="selectedCuisine = cuisine; pageNum = 1; fetchRestaurants()"
            >
              {{ cuisine }}
            </button>
            <button
              class="filter-btn"
              :class="{ active: selectedCuisine === '' }"
              @click="selectedCuisine = ''; pageNum = 1; fetchRestaurants()"
            >
              全部
            </button>
          </div>
        </div>
      </div>

      <!-- ===== 餐厅卡片网格 ===== -->
      <div class="card-wrap">
        <!-- 骨架屏加载 -->
        <div v-if="loading" class="card-grid skeleton-grid">
          <el-skeleton v-for="n in 6" :key="n" animated>
            <template #template>
              <el-skeleton-item variant="image" style="width: 100%; height: 140px;" />
              <div style="padding: 14px;">
                <el-skeleton-item variant="h3" style="width: 60%;" />
                <el-skeleton-item variant="text" style="width: 40%;" />
                <el-skeleton-item variant="text" style="width: 30%;" />
              </div>
            </template>
          </el-skeleton>
        </div>

        <!-- 卡片列表 -->
        <div v-else class="card-grid">
          <div v-for="item in restaurantList" :key="item.id" class="card-item" @click="goToDetail(item.id)">
            <el-card shadow="hover" :body-style="{ padding: '0px' }">
              <div class="card-image-wrapper">
                <img
                  :src="getFirstImage(item.imageUrl) || `https://picsum.photos/seed/${item.id}/300/200`"
                  class="card-img"
                  alt="餐厅图片"
                  loading="lazy"
                />
                <el-button
                  class="fav-btn"
                  :class="{ favorited: item.favorited }"
                  @click.stop="toggleFavorite(item)"
                  circle
                  size="small"
                >
                  <el-icon><StarFilled v-if="item.favorited" /><Star v-else /></el-icon>
                </el-button>
              </div>
              <div class="card-body">
                <div class="card-header">
                  <span class="card-name">{{ item.name }}</span>
                  <el-rate
                    v-model="item.rating"
                    disabled
                    show-score
                    :colors="['#f39c12', '#f39c12', '#f39c12']"
                    :allow-half="true"
                    text-color="#e67e22"
                  />
                </div>
                <div class="card-tags">
                  <el-tag size="small" type="info">{{ item.city }}</el-tag>
                  <el-tag size="small" type="success">{{ item.category || item.cuisine || '特色美食' }}</el-tag>
                  <span class="price">¥{{ item.avgPrice }}</span>
                </div>
                <p class="desc">{{ item.description }}</p>
              </div>
            </el-card>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 分页 + 图表 ===== -->
    <div class="bottom-row">
      <div class="pagination-wrap" v-if="!isAll">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[6, 12, 18]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchRestaurants"
          @current-change="fetchRestaurants"
        />
      </div>
      <div class="chart-wrap">
        <h3>📊 各菜系人均消费统计</h3>
        <div id="chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '../utils/request'
import * as echarts from 'echarts'
import { ElPagination, ElCard, ElSkeleton, ElTag, ElRate, ElButton, ElCarousel, ElCarouselItem } from 'element-plus'
import { Star, StarFilled, Bell } from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'

const router = useRouter()

// ===== 轮播图数据 =====
const banners = ref([
  {
    title: '🍜 发现本地美食',
    subtitle: '探索你身边的宝藏餐厅',
    image: 'https://picsum.photos/seed/food1/1200/400'
  },
  {
    title: '🔥 人气推荐',
    subtitle: '精选口碑餐厅等你来尝',
    image: 'https://picsum.photos/seed/food2/1200/400'
  },
  {
    title: '📍 城市美食地图',
    subtitle: '一键找到你所在城市的美味',
    image: 'https://picsum.photos/seed/food3/1200/400'
  }
])

// ===== 数据 =====
const restaurantList = ref([])
const loading = ref(true)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(6)

const cities = ref([])
const cuisines = ref([])
const selectedCity = ref('')
const selectedCuisine = ref('')

const isAll = computed(() => selectedCity.value === '' && selectedCuisine.value === '')

// ===== 公告数据 =====
const notices = ref([])

// ===== 获取首张图片URL =====
const getFirstImage = (imageUrl) => {
  if (!imageUrl) return null
  const urls = imageUrl.split(',').filter(url => url.trim())
  if (urls.length === 0) return null
  let first = urls[0].trim()
  if (first.startsWith('/')) {
    first = `http://localhost:8081${first}`
  }
  return first
}

// ===== 获取收藏列表 =====
const fetchFavorites = async () => {
  try {
    const res = await axios.get('/favorites/list')
    if (res.data.code === 200) {
      const records = res.data.data.records || []
      const favIds = records.map(item => item.id)
      restaurantList.value.forEach(item => {
        item.favorited = favIds.includes(item.id)
      })
    }
  } catch (error) {
    console.error('获取收藏列表失败', error)
  }
}

// ===== 获取餐厅列表 =====
const fetchRestaurants = async () => {
  loading.value = true
  try {
    const requestSize = isAll.value ? 1000 : pageSize.value
    const requestPage = isAll.value ? 1 : pageNum.value

    const params = {
      pageNum: requestPage,
      pageSize: requestSize
    }
    if (selectedCity.value) params.city = selectedCity.value
    if (selectedCuisine.value) params.cuisine = selectedCuisine.value

    const res = await axios.get('/restaurants/page', { params })
    restaurantList.value = res.data.data.records || []
    total.value = res.data.data.total || 0
    restaurantList.value.forEach(item => item.favorited = false)
    loading.value = false
    await fetchFavorites()
    nextTick(() => renderChart())
  } catch (error) {
    console.error('接口请求失败:', error)
    loading.value = false
  }
}

// ===== 切换收藏 =====
const toggleFavorite = async (item) => {
  try {
    if (item.favorited) {
      await axios.delete(`/favorites/${item.id}`)
      item.favorited = false
    } else {
      await axios.post(`/favorites/${item.id}`)
      item.favorited = true
    }
  } catch (error) {
    console.error('收藏操作失败:', error)
    alert('操作失败，请重试')
  }
}

// ===== 跳转详情 =====
const goToDetail = (id) => {
  router.push(`/restaurant/${id}`)
}

// ===== 图表 =====
const renderChart = async () => {
  try {
    const res = await axios.get('/restaurants/statistics/price-by-cuisine')
    const data = res.data.data || []

    const chartDom = document.getElementById('chart')
    if (!chartDom) return

    const existing = echarts.getInstanceByDom(chartDom)
    if (existing) existing.dispose()

    const myChart = echarts.init(chartDom)
    const option = {
      tooltip: { trigger: 'axis' },
      grid: {
        left: 70,
        right: 30,
        top: 30,
        bottom: 30,
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: data.map(item => item.cuisine),
        axisLabel: {
          fontSize: 11,
          fontWeight: 500,
          interval: 0,
          margin: 8
        }
      },
      yAxis: {
        type: 'value',
        name: '人均消费（元）',
        nameTextStyle: { fontSize: 14 }
      },
      series: [
        {
          name: '均价',
          type: 'bar',
          data: data.map(item => item.avgPrice),
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#f39c12' },
              { offset: 1, color: '#e67e22' }
            ]),
            borderRadius: [6, 6, 0, 0]
          },
          barWidth: '38%',
          label: {
            show: true,
            position: 'top',
            formatter: '¥{c}',
            fontSize: 12,
            fontWeight: 600,
            color: '#e67e22'
          }
        }
      ]
    }
    myChart.setOption(option)
    window.addEventListener('resize', () => myChart.resize())
  } catch (error) {
    console.error('图表数据加载失败:', error)
  }
}

// ===== 加载公告 =====
const loadNotices = async () => {
  try {
    const res = await axios.get('/notices/public')
    if (res.data.code === 200) {
      notices.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载公告失败', error)
  }
}

// ===== 点击公告标题，弹窗显示详情 =====
const goToNoticeDetail = (notice) => {
  if (!notice) {
    ElMessage.warning('公告不存在')
    return
  }
  // 弹窗显示公告内容
  ElMessageBox.alert(
    notice.content || '暂无详细内容',
    `📢 ${notice.title}`,
    {
      confirmButtonText: '知道了',
      type: 'info',
      dangerouslyUseHTMLString: true,
      customClass: 'notice-dialog'
    }
  )
}

// ===== 查看全部公告 =====
const goToNotices = () => {
  router.push('/notices')
}

// ===== 加载筛选选项（城市和菜系） =====
const loadFilterOptions = async () => {
  try {
    const res = await axios.get('/restaurants/filters')
    if (res.data.code === 200) {
      cities.value = res.data.data.cities || []
      cuisines.value = res.data.data.cuisines || []
    }
  } catch (error) {
    console.error('加载筛选选项失败', error)
  }
}

onMounted(() => {
  fetchRestaurants()
  loadNotices()
  loadFilterOptions()   // ✅ 新增
})
</script>

<style scoped>
.home-page {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

/* ===== 顶部横幅 ===== */
.hero {
  flex: 0 0 auto;
  background: linear-gradient(135deg, #e67e22, #f39c12);
  border-radius: 18px;
  padding: 20px 16px;
  color: white;
  text-align: center;
  box-shadow: 0 6px 24px rgba(230, 126, 34, 0.25);
}
.hero h1 {
  font-size: 32px;
  font-weight: 700;
  margin: 0;
}
.hero p {
  font-size: 15px;
  opacity: 0.9;
  margin-top: 4px;
}

/* ===== 公告栏 ===== */
.notice-bar {
  display: flex;
  align-items: center;
  background: #faf6f0;
  border-radius: 12px;
  padding: 4px 16px;
  gap: 12px;
  flex: 0 0 auto;
  margin-bottom: 4px;
  border: 1px solid #f0ebe6;
}
.notice-bar .el-icon {
  font-size: 18px;
  color: #e67e22;
  flex-shrink: 0;
}
.notice-carousel {
  flex: 1;
}
.notice-text {
  font-size: 14px;
  color: #555;
  cursor: pointer;
  display: inline-block;
  width: 100%;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.notice-text:hover {
  color: #e67e22;
}
.notice-more {
  font-size: 13px;
  color: #999;
  cursor: pointer;
  flex-shrink: 0;
}
.notice-more:hover {
  color: #e67e22;
}

/* ===== 轮播图 ===== */
.banner-carousel {
  flex: 0 0 auto;
  margin-bottom: 4px;
}
.banner-item {
  height: 100%;
  background-size: cover;
  background-position: center;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  text-shadow: 0 2px 8px rgba(0,0,0,0.5);
  position: relative;
}
.banner-item::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0,0,0,0.3);
  border-radius: 12px;
}
.banner-text {
  position: relative;
  z-index: 1;
  text-align: center;
}
.banner-text h2 {
  font-size: 28px;
  margin-bottom: 6px;
}
.banner-text p {
  font-size: 16px;
  opacity: 0.9;
}

/* ===== 统计卡片 ===== */
.stats {
  flex: 0 0 auto;
  display: flex;
  gap: 14px;
}
.stat-item {
  flex: 1;
  background: white;
  border-radius: 14px;
  padding: 10px;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: center;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);
}
.stat-num {
  font-size: 28px;
  font-weight: 700;
  color: #e67e22;
}
.stat-label {
  font-size: 13px;
  color: #888;
}

/* ===== 筛选栏 ===== */
.filter-card-row {
  flex: 2;
  display: flex;
  gap: 14px;
  overflow: hidden;
  min-height: 0;
}
.filter-bar {
  flex: 0 0 24%;
  background: white;
  border-radius: 14px;
  padding: 16px;
  overflow-y: auto;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);
}
.filter-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.filter-group + .filter-group {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f0ebe6;
}
.filter-label {
  font-weight: 600;
  color: #555;
  font-size: 14px;
}
.filter-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.filter-btn {
  padding: 4px 12px;
  border: 1.5px solid #e8ddd2;
  border-radius: 20px;
  background: white;
  color: #555;
  cursor: pointer;
  font-size: 12px;
  transition: 0.2s;
  white-space: nowrap;
}
.filter-btn:hover {
  background: #f5ede6;
}
.filter-btn.active {
  background: #e67e22;
  color: white;
  border-color: #e67e22;
}

/* ===== 卡片区域 ===== */
.card-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.card-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 16px;
  overflow-y: auto;
  align-content: start;
}

/* ===== 骨架屏 ===== */
.skeleton-grid {
  gap: 16px;
}
.skeleton-grid .el-skeleton {
  background: white;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #f0ebe6;
}

/* ===== 卡片样式 ===== */
.card-item {
  cursor: pointer;
  transition: transform 0.25s ease;
}
.card-item:hover {
  transform: translateY(-4px);
}
.card-item .el-card {
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #f0ebe6;
}
.card-item .el-card:hover {
  border-color: #e67e22;
  box-shadow: 0 8px 24px rgba(230, 126, 34, 0.12);
}
.card-image-wrapper {
  position: relative;
  height: 140px;
  overflow: hidden;
  background: linear-gradient(135deg, #fef3e8, #fce4d6);
}
.card-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.fav-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(255, 255, 255, 0.85);
  border: none;
  box-shadow: 0 2px 8px rgba(0,0,0,0.10);
  transition: all 0.2s;
}
.fav-btn:hover {
  transform: scale(1.1);
}
.fav-btn.favorited {
  background: #fff0e8;
  color: #e74c3c;
}
.card-body {
  padding: 14px 16px 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 6px;
}
.card-name {
  font-size: 16px;
  font-weight: 600;
  color: #2c3e50;
}
.card-name:hover {
  color: #e67e22;
}
.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  margin-bottom: 6px;
}
.price {
  font-weight: 700;
  color: #e67e22;
  font-size: 14px;
  margin-left: auto;
}
.desc {
  color: #888;
  font-size: 13px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-top: 4px;
}

/* ===== 底部 ===== */
.bottom-row {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 260px;
}
.pagination-wrap {
  display: flex;
  justify-content: center;
}
.chart-wrap {
  flex: 1;
  background: white;
  border-radius: 14px;
  padding: 12px 16px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.chart-wrap h3 {
  font-size: 15px;
  color: #2c3e50;
  margin-bottom: 6px;
}
#chart {
  flex: 1;
  width: 100%;
  min-height: 400px;
}

/* ===== 响应式 ===== */
@media (max-width: 1300px) {
  .card-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  }
}
@media (max-width: 1100px) {
  .filter-card-row {
    flex-direction: column;
  }
  .filter-bar {
    flex: 0 0 auto;
    max-height: 140px;
  }
  .bottom-row {
    flex: 0 0 auto;
    min-height: 240px;
  }
  .card-grid {
    grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  }
}
@media (max-width: 768px) {
  .card-grid {
    grid-template-columns: 1fr 1fr;
  }
  .banner-text h2 {
    font-size: 20px;
  }
  .banner-text p {
    font-size: 13px;
  }
  .hero h1 {
    font-size: 24px;
  }
}
@media (max-width: 480px) {
  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>