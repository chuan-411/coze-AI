<template>
  <div class="profile-page">
    <!-- 左侧：个人信息 + 收藏/评论 -->
    <div class="profile-left">
      <el-card class="profile-card" shadow="hover">
        <!-- 头像 -->
        <div class="avatar-section">
          <el-upload
            class="avatar-uploader"
            action="/api/user/avatar"
            :headers="{ Authorization: 'Bearer ' + token }"
            :show-file-list="false"
            :on-success="handleAvatarSuccess"
            :before-upload="beforeAvatarUpload"
          >
            <img v-if="user?.avatar" :src="getAvatarUrl(user.avatar)" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <h2>{{ user?.username }}</h2>
          <p>{{ user?.email }}</p>
        </div>

        <!-- 偏好设置 -->
        <el-form :model="form" label-width="80px" class="info-form">
          <el-form-item label="所在城市">
            <el-select v-model="form.preferCity" placeholder="请选择城市">
              <el-option v-for="city in cities" :key="city" :label="city" :value="city" />
            </el-select>
          </el-form-item>
          <el-form-item label="偏好菜系">
            <el-select v-model="form.preferCuisine" placeholder="请选择菜系">
              <el-option v-for="cuisine in cuisines" :key="cuisine" :label="cuisine" :value="cuisine" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveProfile">保存设置</el-button>
          </el-form-item>
        </el-form>

        <!-- Tabs -->
        <el-tabs v-model="activeTab" @tab-click="handleTabClick">
          <el-tab-pane label="我的收藏" name="favorites">
            <div v-if="loadingFavorites" v-loading="loadingFavorites" style="min-height:80px;"></div>
            <div v-else-if="favorites.length === 0" class="empty">暂无收藏，去首页挑选喜欢的餐厅吧 🍽️</div>
            <div v-else v-for="item in favorites" :key="item.id" class="favorite-item">
              <div class="fav-info" @click="goToRestaurant(item.id)">
                <span class="fav-name">{{ item.name }}</span>
                <div class="fav-tags">
                  <el-tag size="small">{{ item.city }}</el-tag>
                  <el-tag size="small" type="success">{{ item.cuisine || '特色' }}</el-tag>
                  <span class="price">¥{{ item.avgPrice }}</span>
                </div>
              </div>
              <el-button type="danger" size="small" plain @click="removeFavorite(item.id)">取消</el-button>
            </div>
          </el-tab-pane>
          <el-tab-pane label="我的评论" name="reviews">
            <div v-if="loadingReviews" v-loading="loadingReviews" style="min-height:80px;"></div>
            <div v-else-if="reviews.length === 0" class="empty">暂无评论，去餐厅发表你的看法吧 💬</div>
            <div v-else v-for="item in reviews" :key="item.id" class="review-item">
              <div class="review-header">
                <span class="review-restaurant">{{ item.restaurantName || '餐厅' }}</span>
                <el-rate v-model="item.rating" disabled size="small" />
                <span class="review-time">{{ formatTime(item.createTime) }}</span>
              </div>
              <p class="review-comment">{{ item.comment || '（无文字评论）' }}</p>
              <el-button text size="small" @click="deleteReview(item.id)">删除</el-button>
            </div>
          </el-tab-pane>
          <el-tab-pane label="我的反馈" name="suggestions">
            <div v-if="loadingSuggestions || loadingFeedbacks" v-loading="loadingSuggestions || loadingFeedbacks" style="min-height:80px;"></div>
            <div v-else>
              <el-tabs v-model="feedbackSubTab" type="border-card">
                <el-tab-pane label="给管理员的反馈" name="admin">
                  <div v-if="suggestions.length === 0" class="empty">暂无反馈，去首页提交你的建议吧 💡</div>
                  <div v-else v-for="item in suggestions" :key="item.id" class="suggestion-item">
                    <div class="suggestion-header">
                      <el-tag :type="getSuggestionType(item.type)" size="small">{{ item.type }}</el-tag>
                      <span class="suggestion-title">{{ item.title }}</span>
                      <el-tag :type="item.reply ? 'success' : 'warning'" size="small">
                        {{ item.reply ? '已回复' : '待回复' }}
                      </el-tag>
                    </div>
                    <p class="suggestion-content">{{ item.content }}</p>
                    <div v-if="item.reply" class="suggestion-reply">
                      <div class="reply-label">📮 管理员回复：</div>
                      <p class="reply-content">{{ item.reply }}</p>
                    </div>
                    <div class="suggestion-footer">
                      <span class="suggestion-time">{{ formatTime(item.createTime) }}</span>
                      <span class="suggestion-status">{{ getStatusText(item.status) }}</span>
                    </div>
                  </div>
                </el-tab-pane>
                <el-tab-pane label="给商家的反馈" name="merchant">
                  <div v-if="userFeedbacks.length === 0" class="empty">暂无反馈，去餐厅详情页给商家反馈吧 🍽️</div>
                  <div v-else v-for="item in userFeedbacks" :key="item.id" class="feedback-item">
                    <div class="feedback-header">
                      <span class="feedback-restaurant">{{ item.restaurantName || '餐厅' }}</span>
                      <el-rate v-model="item.rating" disabled size="small" />
                      <el-tag :type="item.reply ? 'success' : 'warning'" size="small">
                        {{ item.reply ? '已回复' : '未回复' }}
                      </el-tag>
                    </div>
                    <p class="feedback-content">{{ item.content }}</p>
                    <div v-if="item.reply" class="feedback-reply">
                      <div class="reply-label">📮 商家回复：</div>
                      <p class="reply-content">{{ item.reply }}</p>
                    </div>
                    <div class="feedback-footer">
                      <span class="feedback-time">{{ formatTime(item.createTime) }}</span>
                    </div>
                  </div>
                </el-tab-pane>
              </el-tabs>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>

    <!-- 右侧：数据可视化 -->
    <div class="profile-right">
      <!-- 口味偏好环形图 -->
      <el-card class="chart-card" shadow="hover">
        <div class="chart-header">
          <h3>🎯 口味偏好分析</h3>
          <p class="chart-desc">基于您的点击、收藏记录，展示口味偏好分布</p>
        </div>
        <div ref="tasteChartRef" class="chart-container" v-loading="loadingTaste"></div>
        <div class="chart-tip">
          <el-tag type="warning" size="small">💡 点击扇形可查看该口味推荐菜品</el-tag>
        </div>
      </el-card>

      <!-- 食材/菜系雷达图 -->
      <el-card class="chart-card" shadow="hover">
        <div class="chart-header">
          <h3>📊 菜系偏好雷达图</h3>
          <div class="time-switch">
            <el-radio-group v-model="radarTimeRange" size="small" @change="onRangeChange">
              <el-radio-button value="7">近7天</el-radio-button>
              <el-radio-button value="30">近30天</el-radio-button>
            </el-radio-group>
          </div>
        </div>
        <div ref="radarChartRef" class="chart-container radar" v-loading="loadingRadar"></div>
        <div class="radar-tip">
          <span class="new-try">🌱 近期新尝试：<el-tag type="success" size="small">{{ summaryData.newTryCuisine || '西餐' }}</el-tag></span>
        </div>
      </el-card>

      <!-- 消费频次折线图 -->
      <el-card class="chart-card" shadow="hover">
        <div class="chart-header">
          <h3>📈 消费频次趋势</h3>
          <p class="chart-desc">近30天用餐记录，帮您发现用餐规律</p>
        </div>
        <div ref="consumeChartRef" class="chart-container" v-loading="loadingConsume"></div>
        <div class="consume-tip">
          <div class="tip-item" v-if="consumeData.peakDate">
            <el-tag type="danger" size="small">🔥 峰值 {{ consumeData.peakDate }}：{{ consumeData.peakLabel }}</el-tag>
          </div>
          <div class="tip-item" v-if="consumeData.lowTip">
            <el-tag type="info" size="small">{{ consumeData.lowTip }}</el-tag>
          </div>
        </div>
      </el-card>

      <!-- 饮食开销环形图 -->
      <el-card class="chart-card" shadow="hover">
        <div class="chart-header">
          <h3>💰 饮食开销分布</h3>
          <p class="chart-desc">了解您的美食消费去向，合理规划开支</p>
        </div>
        <div ref="expenseChartRef" class="chart-container expense" v-loading="loadingExpense"></div>
        <div class="expense-summary">
          <span class="total-expense">本月总支出：<strong>¥{{ summaryData.totalExpense || 0 }}</strong></span>
          <span class="top-category">最爱消费：<el-tag type="warning" size="small">{{ summaryData.topCategory || '正餐' }}</el-tag></span>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import axios from '../utils/request'
import * as echarts from 'echarts'

const router = useRouter()
const token = computed(() => localStorage.getItem('token'))

const user = ref(null)
const activeTab = ref('favorites')
const favorites = ref([])
const reviews = ref([])
const suggestions = ref([])
const userFeedbacks = ref([])
const loadingFavorites = ref(false)
const loadingReviews = ref(false)
const loadingSuggestions = ref(false)
const loadingFeedbacks = ref(false)
const feedbackSubTab = ref('admin')

const cities = ['北京','上海','广州','深圳','天津','成都','杭州','长沙','西安','哈尔滨','乌鲁木齐']
const cuisines = ['北京菜','火锅','川菜','粤菜','西北菜','日料','湘菜','浙菜','东北菜']

const form = reactive({ preferCity: '', preferCuisine: '' })

// ===== 图表数据 =====
const tasteData = ref([])
const radarData = ref({ indicators: [], values: [] })
const consumeData = ref({ dates: [], values: [], peakDate: '', peakLabel: '', lowTip: '' })
const expenseData = ref([])
const summaryData = ref({ newTryCuisine: '西餐', totalExpense: 0, topCategory: '正餐' })

// ===== 加载状态 =====
const loadingTaste = ref(false)
const loadingRadar = ref(false)
const loadingConsume = ref(false)
const loadingExpense = ref(false)

// ===== 图表引用 =====
const tasteChartRef = ref(null)
const radarChartRef = ref(null)
const consumeChartRef = ref(null)
const expenseChartRef = ref(null)
const radarTimeRange = ref('30')  // 默认30天

let tasteChart = null
let radarChart = null
let consumeChart = null
let expenseChart = null

// ===== 获取口味推荐 =====
const getTasteRecommend = (taste) => {
  const recommends = {
    '辣': '川菜、湘菜餐厅推荐',
    '甜': '浙菜、本帮菜餐厅推荐',
    '清淡': '粤菜餐厅推荐',
    '酸': '东南亚菜餐厅推荐',
    '咸鲜': '北京菜、鲁菜、天津菜餐厅推荐',
    '麻辣': '火锅、麻辣烫餐厅推荐',
    '西餐': '西餐厅推荐',
    '日料': '日料餐厅推荐',
    '西北': '西北菜、新疆菜餐厅推荐',
    '小吃': '小吃、茶餐厅推荐'
  }
  return recommends[taste] || '更多相关餐厅'
}

// ===== 加载用户信息 =====
const loadProfile = async () => {
  try {
    const res = await axios.get('/user/profile')
    if (res.data.code === 200) {
      user.value = res.data.data
      form.preferCity = user.value.preferCity || ''
      form.preferCuisine = user.value.preferCuisine || ''
      
      const userStr = localStorage.getItem('user')
      if (userStr) {
        const existingUser = JSON.parse(userStr)
        existingUser.preferCity = user.value.preferCity
        existingUser.preferCuisine = user.value.preferCuisine
        localStorage.setItem('user', JSON.stringify(existingUser))
      }
    }
  } catch {
    ElMessage.error('加载用户信息失败')
  }
}

// ===== 保存偏好 =====
const saveProfile = async () => {
  try {
    const res = await axios.put('/user/profile', form)
    if (res.data.code === 200) {
      ElMessage.success('保存成功')
      loadProfile()
      
      const userStr = localStorage.getItem('user')
      if (userStr) {
        const existingUser = JSON.parse(userStr)
        existingUser.preferCity = form.preferCity
        existingUser.preferCuisine = form.preferCuisine
        localStorage.setItem('user', JSON.stringify(existingUser))
      }
    } else {
      ElMessage.error(res.data.message || '保存失败')
    }
  } catch {
    ElMessage.error('保存失败')
  }
}

// ===== 头像上传 =====
const handleAvatarSuccess = (res) => {
  if (res.code === 200) {
    user.value.avatar = res.data
    const userStr = localStorage.getItem('user')
    if (userStr) {
      const storedUser = JSON.parse(userStr)
      storedUser.avatar = res.data
      localStorage.setItem('user', JSON.stringify(storedUser))
    }
    window.dispatchEvent(new Event('user-updated'))
    ElMessage.success('头像更新成功')
  }
}
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) ElMessage.error('请上传图片文件')
  return isImage
}
const getAvatarUrl = (path) => {
  if (!path) return ''
  return path.startsWith('http') ? path : path
}

// ===== 收藏/评论 =====
const loadFavorites = async () => {
  loadingFavorites.value = true
  try {
    const res = await axios.get('/favorites/list')
    if (res.data.code === 200) {
      favorites.value = res.data.data.records || []
    }
  } finally {
    loadingFavorites.value = false
  }
}
const loadReviews = async () => {
  loadingReviews.value = true
  try {
    const res = await axios.get('/user/reviews')
    if (res.data.code === 200) {
      reviews.value = res.data.data || []
    }
  } finally {
    loadingReviews.value = false
  }
}
const loadSuggestions = async () => {
  loadingSuggestions.value = true
  try {
    const res = await axios.get('/suggestion/my')
    if (res.data.code === 200) {
      suggestions.value = res.data.data || []
    }
  } finally {
    loadingSuggestions.value = false
  }
}
const loadUserFeedbacks = async () => {
  loadingFeedbacks.value = true
  try {
    const res = await axios.get('/feedback/user')
    if (res.data.code === 200) {
      userFeedbacks.value = res.data.data || []
    }
  } finally {
    loadingFeedbacks.value = false
  }
}

const removeFavorite = async (id) => {
  try {
    await axios.delete(`/favorites/${id}`)
    ElMessage.success('已取消收藏')
    loadFavorites()
  } catch {
    ElMessage.error('操作失败')
  }
}

const deleteReview = async (id) => {
  try {
    await axios.delete(`/reviews/${id}`)
    ElMessage.success('评论已删除')
    loadReviews()
  } catch {
    ElMessage.error('删除失败')
  }
}

const goToRestaurant = (id) => router.push(`/restaurant/${id}`)
const handleTabClick = (tab) => {
  if (tab.props.name === 'favorites') loadFavorites()
  if (tab.props.name === 'reviews') loadReviews()
  if (tab.props.name === 'suggestions') {
    loadSuggestions()
    loadUserFeedbacks()
  }
}
const formatTime = (time) => time ? new Date(time).toLocaleString('zh-CN', { hour12: false }) : ''
const getSuggestionType = (type) => {
  const map = { '功能建议': 'success', 'Bug反馈': 'danger', '服务建议': 'warning', '其他': 'info' }
  return map[type] || 'info'
}
const getStatusText = (status) => {
  const map = { 'pending': '待处理', 'processing': '处理中', 'resolved': '已解决', 'rejected': '已拒绝' }
  return map[status] || '未知'
}

// ===== 加载统计数据 =====
const loadTasteData = async () => {
  loadingTaste.value = true
  try {
    const res = await axios.get('/user/stats/taste')
    if (res.data.code === 200) {
      tasteData.value = res.data.data || []
    }
  } catch (e) {
    console.error('加载口味数据失败', e)
    tasteData.value = [
      { name: '辣', value: 35, percent: 35 },
      { name: '甜', value: 20, percent: 20 },
      { name: '清淡', value: 15, percent: 15 },
      { name: '酸', value: 10, percent: 10 },
      { name: '咸鲜', value: 12, percent: 12 },
      { name: '麻辣', value: 8, percent: 8 }
    ]
  } finally {
    loadingTaste.value = false
    nextTick(initTasteChart)
  }
}

// ----- 修改：loadRadarData 增加 days 参数 -----
const loadRadarData = async (days = 30) => {
  loadingRadar.value = true
  try {
    const res = await axios.get('/user/stats/cuisine', { params: { days } })
    if (res.data.code === 200) {
      radarData.value = res.data.data || { indicators: [], values: [] }
    }
  } catch (e) {
    console.error('加载雷达数据失败', e)
    // fallback 模拟数据（仅用于开发调试，实际应使用真实数据）
    radarData.value = {
      indicators: ['川菜', '粤菜', '日料', '火锅', '烘焙', '小吃', '西餐'],
      values: days === 7 ? [85, 50, 65, 95, 30, 45, 25] : [80, 60, 70, 90, 40, 55, 30]
    }
  } finally {
    loadingRadar.value = false
    // 等待 DOM 更新后重新渲染雷达图
    nextTick(() => {
      if (radarChart) {
        updateRadarChart()
      } else {
        initRadarChart()
      }
    })
  }
}

// ----- 新增：切换时间范围时调用 -----
const onRangeChange = (val) => {
  // val 是字符串 '7' 或 '30'
  loadRadarData(parseInt(val))
}

const loadConsumeData = async () => {
  loadingConsume.value = true
  try {
    const res = await axios.get('/user/stats/consume')
    if (res.data.code === 200) {
      consumeData.value = res.data.data || { dates: [], values: [], peakDate: '', peakLabel: '', lowTip: '' }
    }
  } catch (e) {
    console.error('加载消费数据失败', e)
  } finally {
    loadingConsume.value = false
    nextTick(initConsumeChart)
  }
}

const loadExpenseData = async () => {
  loadingExpense.value = true
  try {
    const res = await axios.get('/user/stats/expense')
    if (res.data.code === 200) {
      expenseData.value = res.data.data || []
    }
  } catch (e) {
    console.error('加载开销数据失败', e)
    expenseData.value = [
      { name: '正餐', value: 1200 },
      { name: '奶茶甜品', value: 350 },
      { name: '夜宵', value: 200 },
      { name: '小吃', value: 150 },
      { name: '外卖', value: 400 },
      { name: '堂食', value: 300 }
    ]
  } finally {
    loadingExpense.value = false
    nextTick(initExpenseChart)
  }
}

const loadSummary = async () => {
  try {
    const res = await axios.get('/user/stats/summary')
    if (res.data.code === 200) {
      summaryData.value = res.data.data || { newTryCuisine: '西餐', totalExpense: 0, topCategory: '正餐' }
    }
  } catch (e) {
    console.error('加载汇总数据失败', e)
  }
}

// ===== 初始化口味偏好环形图 =====
const initTasteChart = () => {
  if (!tasteChartRef.value) return
  if (tasteChartRef.value.clientWidth === 0 || tasteChartRef.value.clientHeight === 0) return

  if (tasteChart) {
    tasteChart.dispose()
    tasteChart = null
  }

  tasteChart = echarts.init(tasteChartRef.value)

  const data = tasteData.value.map(item => ({
    name: item.name,
    value: item.value,
    itemStyle: {
      color: {
        '辣': '#e74c3c',
        '甜': '#f39c12',
        '清淡': '#27ae60',
        '酸': '#3498db',
        '咸鲜': '#8e44ad',
        '麻辣': '#c0392b'
      }[item.name] || '#e67e22'
    }
  }))

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        return `<div style="font-weight:bold;color:${params.color}">${params.name}</div>
                <div>占比：${params.percent}%</div>
                <div style="color:#e67e22">推荐：${getTasteRecommend(params.name)}</div>`
      }
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      textStyle: { fontSize: 12 }
    },
    series: [{
      name: '口味偏好',
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['40%', '50%'],
      avoidLabelOverlap: false,
      itemStyle: {
        borderRadius: 8,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: { show: false },
      emphasis: {
        label: {
          show: true,
          fontSize: 14,
          fontWeight: 'bold'
        },
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.4)'
        }
      },
      data: data
    }]
  }

  tasteChart.setOption(option)

  tasteChart.on('click', (params) => {
    router.push(`/search?flavor=${encodeURIComponent(params.name)}`)
  })
}

// ===== 初始化雷达图 =====
const initRadarChart = () => {
  if (!radarChartRef.value) return
  if (radarChartRef.value.clientWidth === 0 || radarChartRef.value.clientHeight === 0) return

  if (radarChart) {
    radarChart.dispose()
    radarChart = null
  }

  radarChart = echarts.init(radarChartRef.value)
  updateRadarChart()
}

// ----- 修改：移除随机缩放逻辑，直接使用 radarData.values -----
const updateRadarChart = () => {
  if (!radarChart) return

  const indicators = radarData.value.indicators || ['川菜', '粤菜', '日料', '火锅', '烘焙', '小吃', '西餐']
  const values = radarData.value.values || [80, 60, 70, 90, 40, 55, 30]

  const option = {
    tooltip: { trigger: 'item' },
    radar: {
      indicator: indicators.map(name => ({ name, max: 100 })),
      center: ['50%', '55%'],
      radius: '65%',
      axisName: {
        color: '#2c3e50',
        fontSize: 12
      },
      splitArea: {
        areaStyle: {
          color: ['rgba(243, 156, 18, 0.05)', 'rgba(243, 156, 18, 0.1)', 'rgba(243, 156, 18, 0.15)', 'rgba(243, 156, 18, 0.2)']
        }
      }
    },
    series: [{
      type: 'radar',
      data: [{
        value: values,
        name: '菜系偏好',
        areaStyle: {
          color: 'rgba(230, 126, 34, 0.3)'
        },
        lineStyle: {
          color: '#e67e22',
          width: 2
        },
        itemStyle: {
          color: '#e67e22'
        }
      }]
    }]
  }

  radarChart.setOption(option)
}

// ===== 初始化消费频次折线图 =====
const initConsumeChart = () => {
  if (!consumeChartRef.value) return
  if (consumeChartRef.value.clientWidth === 0 || consumeChartRef.value.clientHeight === 0) return

  if (consumeChart) {
    consumeChart.dispose()
    consumeChart = null
  }

  consumeChart = echarts.init(consumeChartRef.value)

  const dates = consumeData.value.dates || []
  const values = consumeData.value.values || []

  if (dates.length === 0) {
    const now = new Date()
    for (let i = 29; i >= 0; i--) {
      const d = new Date(now)
      d.setDate(d.getDate() - i)
      dates.push(`${d.getMonth() + 1}/${d.getDate()}`)
      values.push(Math.floor(Math.random() * 5) + 1)
    }
    consumeData.value.dates = dates
    consumeData.value.values = values
  }

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const val = params[0].value
        return `${params[0].name}<br/>用餐次数：${val}次`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLabel: { fontSize: 10, interval: 4 }
    },
    yAxis: {
      type: 'value',
      name: '次数',
      min: 0,
      max: 6
    },
    series: [{
      name: '消费频次',
      type: 'line',
      smooth: true,
      data: values,
      lineStyle: { color: '#e67e22', width: 2 },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(230, 126, 34, 0.4)' },
            { offset: 1, color: 'rgba(230, 126, 34, 0.05)' }
          ]
        }
      },
      itemStyle: { color: '#e67e22' },
      markPoint: {
        data: [{ type: 'max', name: '峰值', itemStyle: { color: '#e74c3c' } }],
        symbolSize: 40,
        label: { fontSize: 10 }
      }
    }]
  }

  consumeChart.setOption(option)
}

// ===== 初始化开销环形图 =====
const initExpenseChart = () => {
  if (!expenseChartRef.value) return
  if (expenseChartRef.value.clientWidth === 0 || expenseChartRef.value.clientHeight === 0) return

  if (expenseChart) {
    expenseChart.dispose()
    expenseChart = null
  }

  expenseChart = echarts.init(expenseChartRef.value)

  const data = expenseData.value.length > 0 ? expenseData.value : [
    { name: '正餐', value: 1200 },
    { name: '奶茶甜品', value: 350 },
    { name: '夜宵', value: 200 },
    { name: '小吃', value: 150 },
    { name: '外卖', value: 400 },
    { name: '堂食', value: 300 }
  ]

  const colors = ['#e67e22', '#f39c12', '#e74c3c', '#27ae60', '#3498db', '#8e44ad']

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        return `<div style="font-weight:bold">${params.name}</div>
                <div>¥${params.value}（${params.percent}%）</div>`
      }
    },
    legend: {
      orient: 'horizontal',
      bottom: 5,
      textStyle: { fontSize: 11 }
    },
    series: [{
      name: '开销分布',
      type: 'pie',
      radius: ['35%', '55%'],
      center: ['50%', '45%'],
      roseType: 'area',
      itemStyle: {
        borderRadius: 5,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: {
        show: true,
        formatter: '{b}\n¥{c}',
        fontSize: 11
      },
      data: data.map((d, i) => ({
        ...d,
        itemStyle: { color: colors[i % colors.length] }
      }))
    }]
  }

  expenseChart.setOption(option)
}

// ===== 窗口大小变化 =====
const handleResize = () => {
  tasteChart?.resize()
  radarChart?.resize()
  consumeChart?.resize()
  expenseChart?.resize()
}

// ===== 初始化所有图表 =====
const initAllCharts = () => {
  setTimeout(() => {
    initTasteChart()
    initRadarChart()
    initConsumeChart()
    initExpenseChart()
  }, 300)
}

// ----- 删除原有的 watch(radarTimeRange) 和随机处理，改用 onRangeChange -----
// 不再需要 watch，因为 onRangeChange 会主动加载数据

onMounted(async () => {
  await loadProfile()
  loadFavorites()

  // 先加载所有数据（默认30天）
  await Promise.all([
    loadTasteData(),
    loadRadarData(30),    // 显式传入30
    loadConsumeData(),
    loadExpenseData(),
    loadSummary()
  ])

  await nextTick()
  initAllCharts()
  window.addEventListener('resize', handleResize)
})
</script>

<style scoped>
.profile-page {
  padding: 20px;
  height: calc(100vh - 60px);
  display: flex;
  gap: 20px;
  overflow: hidden;
}

.profile-left {
  width: 360px;
  flex-shrink: 0;
}

.profile-card {
  height: 100%;
  padding: 20px;
  overflow-y: auto;
}

.profile-right {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  grid-template-rows: repeat(2, 1fr);
  gap: 16px;
  min-width: 0;
}

.chart-card {
  padding: 16px;
  display: flex;
  flex-direction: column;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.chart-header h3 {
  margin: 0;
  font-size: 16px;
  color: #e67e22;
}

.chart-desc {
  margin: 4px 0 0 0;
  font-size: 12px;
  color: #999;
}

.time-switch {
  flex-shrink: 0;
}

.chart-container {
  flex: 1;
  min-height: 180px;
  width: 100%;
}

.chart-container.radar {
  min-height: 180px;
}

.chart-container.expense {
  min-height: 180px;
}

.chart-tip,
.radar-tip,
.consume-tip,
.expense-summary {
  padding: 8px 0;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.tip-item {
  display: inline-flex;
}

.new-try {
  font-size: 13px;
  color: #666;
}

.expense-summary {
  justify-content: space-between;
  font-size: 13px;
  color: #666;
}

.total-expense strong {
  color: #e67e22;
  font-size: 16px;
}

.avatar-section {
  text-align: center;
  margin-bottom: 16px;
}

.avatar-uploader .el-upload {
  border: 2px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  width: 80px;
  height: 80px;
  line-height: 80px;
  text-align: center;
  margin: 0 auto 10px;
  overflow: hidden;
  transition: all 0.3s;
}

.avatar-uploader .el-upload:hover {
  border-color: #e67e22;
}

.avatar-uploader .avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  object-fit: cover;
}

.avatar-uploader-icon {
  font-size: 24px;
  color: #8c939d;
}

.avatar-section h2 {
  margin: 0 0 4px 0;
  font-size: 16px;
  color: #2c3e50;
}

.avatar-section p {
  margin: 0;
  font-size: 13px;
  color: #999;
}

.info-form {
  margin-bottom: 12px;
}

.favorite-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.fav-info {
  flex: 1;
  cursor: pointer;
}

.fav-name {
  font-weight: 600;
  font-size: 14px;
}

.fav-tags {
  display: flex;
  gap: 6px;
  margin-top: 4px;
  flex-wrap: wrap;
}

.fav-tags .price {
  font-weight: 700;
  color: #e67e22;
}

.review-item {
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.review-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.review-restaurant {
  font-weight: 600;
  font-size: 14px;
}

.review-time {
  color: #999;
  font-size: 11px;
  margin-left: auto;
}

.review-comment {
  margin: 6px 0;
  color: #555;
  font-size: 13px;
}

.suggestion-item {
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}

.suggestion-header {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.suggestion-title {
  font-weight: 600;
  font-size: 14px;
  flex: 1;
}

.suggestion-content {
  margin: 6px 0;
  color: #555;
  font-size: 13px;
  line-height: 1.5;
}

.suggestion-reply {
  background: #f0f9ff;
  border-left: 3px solid #3498db;
  padding: 10px;
  margin: 8px 0;
  border-radius: 0 4px 4px 0;
}

.reply-label {
  font-size: 12px;
  color: #3498db;
  font-weight: 600;
  margin-bottom: 4px;
}

.reply-content {
  margin: 0;
  color: #444;
  font-size: 13px;
  line-height: 1.5;
}

.suggestion-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.suggestion-time {
  color: #999;
  font-size: 11px;
}

.suggestion-status {
  font-size: 12px;
  color: #666;
}

.feedback-item {
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}

.feedback-header {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.feedback-restaurant {
  font-weight: 600;
  font-size: 14px;
  color: #2c3e50;
}

.feedback-content {
  margin: 6px 0;
  color: #555;
  font-size: 13px;
  line-height: 1.5;
}

.feedback-reply {
  background: #f0f9ff;
  border-left: 3px solid #3498db;
  padding: 10px;
  margin: 8px 0;
  border-radius: 0 4px 4px 0;
}

.feedback-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.feedback-time {
  color: #999;
  font-size: 11px;
}

.empty {
  text-align: center;
  color: #999;
  padding: 30px 0;
  font-size: 13px;
}

@media (max-width: 1200px) {
  .profile-page {
    flex-direction: column;
    height: auto;
    overflow-y: auto;
  }
  .profile-left {
    width: 100%;
  }
  .profile-card {
    height: auto;
  }
  .profile-right {
    display: flex;
    flex-direction: column;
  }
  .chart-card {
    height: 350px;
  }
  .chart-container,
  .chart-container.radar,
  .chart-container.expense {
    min-height: 200px;
  }
}
</style>