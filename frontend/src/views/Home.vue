<template>
  <div class="home-page">
    <div class="hero">
      <h1>🍜 AI 智能美食推荐</h1>
      <p>基于 Coze 智能体 · 发现你身边的宝藏餐厅</p>
    </div>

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

      <div class="card-wrap">
        <div v-if="loading" class="loading">⏳ 加载美食中...</div>
        <div v-else class="card-grid">
          <div v-for="item in restaurantList" :key="item.id" class="card">
            <div class="card-image">
              <span class="card-emoji">🍽️</span>
              <button
                class="fav-btn"
                :class="{ favorited: item.favorited }"
                @click.stop="toggleFavorite(item)"
              >
                {{ item.favorited ? '❤️' : '🤍' }}
              </button>
            </div>
            <div class="card-body" @click="goToDetail(item.id)">
              <div class="card-header">
                <h3>{{ item.name }}</h3>
                <span class="rating">⭐ {{ item.rating }}</span>
              </div>
              <div class="card-tags">
                <span class="tag">{{ item.city }}</span>
                <span class="tag">{{ item.cuisine }}</span>
                <span class="price">¥{{ item.avgPrice }}</span>
              </div>
              <p class="desc">{{ item.description }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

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
import axios from '../utils/request'
import * as echarts from 'echarts'
import { ElPagination } from 'element-plus'
import 'element-plus/dist/index.css'

const router = useRouter()

// ===== 数据 =====
const restaurantList = ref([])
const loading = ref(true)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(6)

const cities = ref(['北京', '上海', '广州', '天津', '成都', '西安', '长沙', '杭州', '哈尔滨', '乌鲁木齐', '深圳'])
const cuisines = ref(['北京菜', '火锅', '川菜', '粤菜', '西北菜', '日料', '湘菜', '浙菜', '东北菜'])
const selectedCity = ref('')
const selectedCuisine = ref('')

const isAll = computed(() => selectedCity.value === '' && selectedCuisine.value === '')

// ===== 获取收藏列表（用于标记） =====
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
    // 初始化 favorited 字段
    restaurantList.value.forEach(item => item.favorited = false)
    loading.value = false
    // 加载收藏状态并标记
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
        bottom: 20,
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: data.map(item => item.cuisine),
        axisLabel: {
          fontSize: 11,
          fontWeight: 500,
          rotate: 0,
          interval: 0,
          margin: 8,
          align: 'center'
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
      ],
      dataZoom: [
        {
          type: 'inside',
          start: 0,
          end: 100
        }
      ]
    }
    myChart.setOption(option)
    window.addEventListener('resize', () => myChart.resize())
  } catch (error) {
    console.error('图表数据加载失败:', error)
  }
}

onMounted(() => {
  fetchRestaurants()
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

.hero {
  flex: 0 0 11vh;
  background: linear-gradient(135deg, #e67e22, #f39c12);
  border-radius: 18px;
  padding: 16px;
  color: white;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: center;
  box-shadow: 0 6px 24px rgba(230, 126, 34, 0.25);
}
.hero h1 {
  font-size: 32px;
  font-weight: 700;
}
.hero p {
  font-size: 15px;
  opacity: 0.9;
  margin-top: 2px;
}

.stats {
  flex: 0 0 9vh;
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

.card-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.loading {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 16px;
}
.card-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
  overflow-y: auto;
  align-content: start;
}
.card {
  background: white;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #f0ebe6;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  flex-direction: column;
  transition: 0.2s;
  cursor: pointer;
}
.card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(230, 126, 34, 0.10);
  border-color: #e67e22;
}
.card-image {
  position: relative;
  height: 70px;
  background: linear-gradient(135deg, #fef3e8, #fce4d6);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34px;
}
.card-emoji {
  font-size: 34px;
}
.fav-btn {
  position: absolute;
  top: 6px;
  right: 6px;
  background: rgba(255,255,255,0.85);
  border: none;
  border-radius: 50%;
  width: 32px;
  height: 32px;
  font-size: 16px;
  cursor: pointer;
  transition: 0.2s;
  box-shadow: 0 2px 8px rgba(0,0,0,0.10);
  display: flex;
  align-items: center;
  justify-content: center;
}
.fav-btn:hover {
  transform: scale(1.15);
}
.fav-btn.favorited {
  background: #fff0e8;
}
.card-body {
  padding: 10px 10px 14px;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 5px;
  margin-bottom: 6px;
}
.card-header h3 {
  font-size: 14px;
  color: #2c3e50;
  font-weight: 600;
  word-break: break-word;
  line-height: 1.3;
}
.rating {
  background: #fef0e0;
  padding: 1px 5px;
  border-radius: 14px;
  font-size: 10px;
  color: #e67e22;
  white-space: nowrap;
  flex-shrink: 0;
}
.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 6px;
  margin-bottom: 6px;
  align-items: center;
}
.tag {
  background: #f0ebe6;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  color: #666;
  white-space: nowrap;
}
.price {
  font-weight: 700;
  color: #e67e22;
  font-size: 13px;
  white-space: nowrap;
}
.desc {
  color: #999;
  font-size: 11px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.bottom-row {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 220px;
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
  min-height: 0;
}

@media (max-width: 1300px) {
  .card-grid {
    grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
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
    flex: 0 0 30vh;
    min-height: 200px;
  }
  .card-grid {
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  }
}
</style>