<template>
  <div class="profile-page">
    <div class="profile-left">
      <el-card class="profile-card" shadow="hover">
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

        <div class="favorites-section">
          <h3>❤️ 我的收藏</h3>
          <div v-if="loadingFavorites" v-loading="loadingFavorites" style="min-height:60px;"></div>
          <div v-else-if="favorites.length === 0" class="empty">暂无收藏</div>
          <div v-else>
            <div v-for="item in favorites.slice(0, 5)" :key="item.id" class="favorites-item">
              <div class="favorites-info" @click="goToRestaurant(item.id)">
                <span class="favorites-name">{{ item.name }}</span>
                <span class="favorites-tag">{{ item.city }}</span>
              </div>
              <el-button type="danger" size="small" plain @click="removeFavorite(item.id)">取消</el-button>
            </div>
            <div v-if="favorites.length > 5" class="more-link" @click="showFavoritesDialog = true">查看全部 →</div>
          </div>
        </div>
      </el-card>
    </div>

    <div class="profile-right">
      <div class="content-grid">
        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>💬 我的评论</h3>
            <span class="card-count">{{ reviews.length }}</span>
          </div>
          <div v-if="loadingReviews" v-loading="loadingReviews" style="min-height:60px;"></div>
          <div v-else-if="reviews.length === 0" class="empty">暂无评论</div>
          <div v-else class="card-content">
            <div v-for="item in reviews.slice(0, 5)" :key="item.id" class="list-item">
              <div class="item-info">
                <span class="item-name">{{ item.restaurantName || '餐厅名' }}</span>
                <el-rate v-model="item.rating" disabled size="small" />
              </div>
              <el-button text size="small" @click="deleteReview(item.id)">删除</el-button>
            </div>
            <div v-if="reviews.length > 5" class="more-link" @click="showReviewsDialog = true">查看全部 →</div>
          </div>
        </el-card>

        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>🛒 我的订单</h3>
            <span class="card-count">{{ orders.length }}</span>
          </div>
          <div v-if="loadingOrders" v-loading="loadingOrders" style="min-height:60px;"></div>
          <div v-else-if="orders.length === 0" class="empty">暂无订单</div>
          <div v-else class="card-content">
            <div v-for="item in orders.slice(0, 5)" :key="item.id" class="order-item">
              <div class="order-header">
                <span class="order-restaurant">{{ item.restaurantName || '餐厅名' }}</span>
                <el-tag :type="getOrderStatusType(item.status)" size="small">{{ item.statusText }}</el-tag>
              </div>
              <div class="order-info">
                <span class="order-amount">¥{{ formatMoney(item.totalAmount) }}</span>
                <span class="order-time">{{ formatTimeShort(item.createTime) }}</span>
              </div>
            </div>
            <div v-if="orders.length > 5" class="more-link" @click="showOrdersDialog = true">查看全部 →</div>
          </div>
        </el-card>

        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>📮 我的反馈</h3>
            <span class="card-count">{{ suggestions.length + userFeedbacks.length }}</span>
          </div>
          <div v-if="loadingSuggestions || loadingFeedbacks" v-loading="loadingSuggestions || loadingFeedbacks" style="min-height:60px;"></div>
          <div v-else-if="suggestions.length === 0 && userFeedbacks.length === 0" class="empty">暂无反馈</div>
          <div v-else class="card-content">
            <div v-for="item in suggestions.slice(0, 3)" :key="'s-' + item.id" class="list-item">
              <div class="item-info">
                <span class="item-name">{{ item.title }}</span>
                <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{ item.reply ? '已回复' : '待回复' }}</el-tag>
              </div>
            </div>
            <div v-for="item in userFeedbacks.slice(0, 3)" :key="'f-' + item.id" class="list-item">
              <div class="item-info">
                <span class="item-name">{{ item.restaurantName || '餐厅名' }}</span>
                <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{ item.reply ? '已回复' : '未回复' }}</el-tag>
              </div>
            </div>
            <div v-if="suggestions.length > 3 || userFeedbacks.length > 3" class="more-link" @click="showFeedbacksDialog = true">查看全部 →</div>
          </div>
        </el-card>

        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>📅 我的预约</h3>
            <span class="card-count">{{ reservations.length }}</span>
          </div>
          <div v-if="loadingReservations" v-loading="loadingReservations" style="min-height:60px;"></div>
          <div v-else-if="reservations.length === 0" class="empty">暂无预约</div>
          <div v-else class="card-content">
            <div v-for="item in reservations.slice(0, 5)" :key="item.id" class="reservation-item">
              <div class="reservation-header">
                <span class="reservation-restaurant">{{ item.restaurantName || '餐厅名' }}</span>
                <el-tag :type="getReservationStatusType(item.status)" size="small">{{ getReservationStatusText(item.status) }}</el-tag>
              </div>
              <div class="reservation-info">
                <span class="reservation-date">{{ formatDate(item.reserveDate) }} {{ item.reserveTime }}</span>
                <span class="reservation-people">{{ item.peopleCount }}人</span>
              </div>
              <el-button type="danger" size="small" plain @click="cancelReservation(item.id)" v-if="item.status === 0 || item.status === 1">取消预约</el-button>
            </div>
            <div v-if="reservations.length > 5" class="more-link" @click="showReservationsDialog = true">查看全部 →</div>
          </div>
        </el-card>
      </div>

      <div class="charts-section">
        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>🎯 口味偏好分析</h3>
            <p class="chart-desc">基于您的点击、收藏记录，展示口味偏好分布</p>
          </div>
          <div ref="tasteChartRef" class="chart-container" v-loading="loadingTaste"></div>
        </el-card>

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
        </el-card>

        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>📈 消费频次趋势</h3>
            <p class="chart-desc">近30天用餐记录，帮您发现用餐规律</p>
          </div>
          <div ref="consumeChartRef" class="chart-container" v-loading="loadingConsume"></div>
        </el-card>

        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>💰 饮食开销分布</h3>
            <p class="chart-desc">了解您的美食消费去向，合理规划开支</p>
          </div>
          <div ref="expenseChartRef" class="chart-container expense" v-loading="loadingExpense"></div>
          <div class="expense-summary">
            <span class="total-expense">本月总支出：<strong>¥{{ summaryData.totalExpense || 0 }}</strong></span>
          </div>
        </el-card>
      </div>
    </div>
  </div>

  <el-dialog title="我的收藏" v-model="showFavoritesDialog" width="500px">
    <div v-for="item in favorites" :key="item.id" class="dialog-item">
      <div class="dialog-info" @click="goToRestaurant(item.id)">
        <span class="dialog-name">{{ item.name }}</span>
        <span class="dialog-tag">{{ item.city }}</span>
      </div>
      <el-button type="danger" size="small" plain @click="removeFavorite(item.id)">取消</el-button>
    </div>
    <div v-if="favorites.length === 0" class="empty">暂无收藏</div>
  </el-dialog>

  <el-dialog title="我的评论" v-model="showReviewsDialog" width="500px">
    <div v-for="item in reviews" :key="item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || '餐厅名' }}</span>
        <el-rate v-model="item.rating" disabled size="small" />
      </div>
      <el-button text size="small" @click="deleteReview(item.id)">删除</el-button>
    </div>
    <div v-if="reviews.length === 0" class="empty">暂无评论</div>
  </el-dialog>

  <el-dialog title="我的订单" v-model="showOrdersDialog" width="600px">
    <div v-for="item in orders" :key="item.id" class="dialog-order-item">
      <div class="dialog-order-header">
        <span class="dialog-order-restaurant">{{ item.restaurantName || '餐厅名' }}</span>
        <el-tag :type="getOrderStatusType(item.status)" size="small">{{ item.statusText }}</el-tag>
      </div>
      <div class="dialog-order-info">
        <span class="dialog-order-amount">¥{{ formatMoney(item.totalAmount) }}</span>
        <span class="dialog-order-time">{{ formatTime(item.createTime) }}</span>
      </div>
    </div>
    <div v-if="orders.length === 0" class="empty">暂无订单</div>
  </el-dialog>

  <el-dialog title="我的反馈" v-model="showFeedbacksDialog" width="500px">
    <div v-for="item in suggestions" :key="'s-' + item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.title }}</span>
        <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{ item.reply ? '已回复' : '待回复' }}</el-tag>
      </div>
      <div v-if="item.reply" class="dialog-reply">{{ item.reply }}</div>
    </div>
    <div v-for="item in userFeedbacks" :key="'f-' + item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || '餐厅名' }}</span>
        <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{ item.reply ? '已回复' : '未回复' }}</el-tag>
      </div>
      <div v-if="item.reply" class="dialog-reply">{{ item.reply }}</div>
    </div>
    <div v-if="suggestions.length === 0 && userFeedbacks.length === 0" class="empty">暂无反馈</div>
  </el-dialog>

  <el-dialog title="我的预约" v-model="showReservationsDialog" width="500px">
    <div v-for="item in reservations" :key="item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || '餐厅名' }}</span>
        <el-tag :type="getReservationStatusType(item.status)" size="small">{{ getReservationStatusText(item.status) }}</el-tag>
      </div>
      <div class="dialog-reservation-info">
        <span>{{ formatDate(item.reserveDate) }} {{ item.reserveTime }} · {{ item.peopleCount }}人</span>
      </div>
      <el-button type="danger" size="small" plain @click="cancelReservation(item.id)" v-if="item.status === 0 || item.status === 1">取消预约</el-button>
    </div>
    <div v-if="reservations.length === 0" class="empty">暂无预约</div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElDialog } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import axios from '../utils/request'
import * as echarts from 'echarts'

const router = useRouter()
const token = computed(() => localStorage.getItem('token'))

const user = ref(null)
const favorites = ref([])
const reviews = ref([])
const suggestions = ref([])
const userFeedbacks = ref([])
const orders = ref([])
const reservations = ref([])

const loadingFavorites = ref(false)
const loadingReviews = ref(false)
const loadingSuggestions = ref(false)
const loadingFeedbacks = ref(false)
const loadingOrders = ref(false)
const loadingReservations = ref(false)

const showFavoritesDialog = ref(false)
const showReviewsDialog = ref(false)
const showOrdersDialog = ref(false)
const showFeedbacksDialog = ref(false)
const showReservationsDialog = ref(false)

const cities = ['北京','上海','广州','深圳','天津','成都','杭州','长沙','西安','哈尔滨','乌鲁木齐']
const cuisines = ['北京菜','火锅','川菜','粤菜','西北菜','日料','湘菜','浙菜','东北菜']

const form = reactive({ preferCity: '', preferCuisine: '' })

const tasteData = ref([])
const radarData = ref({ indicators: [], values: [] })
const consumeData = ref({ dates: [], values: [], peakDate: '', peakLabel: '', lowTip: '' })
const expenseData = ref([])
const summaryData = ref({ newTryCuisine: '西餐', totalExpense: 0, topCategory: '正餐' })

const loadingTaste = ref(false)
const loadingRadar = ref(false)
const loadingConsume = ref(false)
const loadingExpense = ref(false)

const tasteChartRef = ref(null)
const radarChartRef = ref(null)
const consumeChartRef = ref(null)
const expenseChartRef = ref(null)
const radarTimeRange = ref('30')

let tasteChart = null
let radarChart = null
let consumeChart = null
let expenseChart = null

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
      reviews.value = res.data.data?.records || res.data.data || []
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
      suggestions.value = res.data.data?.records || res.data.data || []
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
      userFeedbacks.value = res.data.data?.records || res.data.data || []
    }
  } finally {
    loadingFeedbacks.value = false
  }
}
const loadOrders = async () => {
  loadingOrders.value = true
  try {
    const res = await axios.get('/orders/my')
    if (res.data.code === 200) {
      orders.value = res.data.data?.records || res.data.data || []
    }
  } finally {
    loadingOrders.value = false
  }
}
const loadReservations = async () => {
  loadingReservations.value = true
  try {
    const res = await axios.get('/reservations/my')
    if (res.data.code === 200) {
      reservations.value = res.data.data?.records || res.data.data || []
    }
  } finally {
    loadingReservations.value = false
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

const cancelReservation = async (id) => {
  try {
    await axios.put(`/reservations/${id}/status`, null, { params: { status: 3 } })
    ElMessage.success('预约已取消')
    loadReservations()
  } catch {
    ElMessage.error('操作失败')
  }
}

const goToRestaurant = (id) => router.push(`/restaurant/${id}`)
const goToRoute = (route) => router.push(route)

const formatTime = (time) => time ? new Date(time).toLocaleString('zh-CN', { hour12: false }) : ''
const formatTimeShort = (time) => time ? new Date(time).toLocaleDateString('zh-CN') : ''
const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN')
}

const getOrderStatusType = (status) => {
  const map = { 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }
  return map[status] || 'info'
}

const getReservationStatusType = (status) => {
  switch (status) {
    case 0: return 'warning'
    case 1: return 'success'
    case 2: return 'info'
    case 3: return 'danger'
    default: return 'default'
  }
}

const getReservationStatusText = (status) => {
  switch (status) {
    case 0: return '待确认'
    case 1: return '已确认'
    case 2: return '已完成'
    case 3: return '已取消'
    default: return '未知'
  }
}

const formatMoney = (value) => {
  if (!value) return '0.00'
  return Number(value).toFixed(2)
}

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

const loadRadarData = async (days = 30) => {
  loadingRadar.value = true
  try {
    const res = await axios.get('/user/stats/cuisine', { params: { days } })
    if (res.data.code === 200) {
      radarData.value = res.data.data || { indicators: [], values: [] }
    }
  } catch (e) {
    console.error('加载雷达数据失败', e)
    radarData.value = {
      indicators: ['川菜', '粤菜', '日料', '火锅', '烘焙', '小吃', '西餐'],
      values: days === 7 ? [85, 50, 65, 95, 30, 45, 25] : [80, 60, 70, 90, 40, 55, 30]
    }
  } finally {
    loadingRadar.value = false
    nextTick(() => {
      if (radarChart) {
        updateRadarChart()
      } else {
        initRadarChart()
      }
    })
  }
}

const onRangeChange = (val) => {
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

const handleResize = () => {
  tasteChart?.resize()
  radarChart?.resize()
  consumeChart?.resize()
  expenseChart?.resize()
}

const initAllCharts = () => {
  setTimeout(() => {
    initTasteChart()
    initRadarChart()
    initConsumeChart()
    initExpenseChart()
  }, 300)
}

onMounted(async () => {
  await loadProfile()
  await Promise.all([
    loadFavorites(),
    loadReviews(),
    loadSuggestions(),
    loadUserFeedbacks(),
    loadOrders(),
    loadReservations(),
    loadTasteData(),
    loadRadarData(30),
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
  width: 320px;
  flex-shrink: 0;
}

.profile-card {
  height: 100%;
  padding: 20px;
  overflow-y: auto;
}

.profile-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
  overflow-y: auto;
}

.content-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.charts-section {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.content-card {
  padding: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-header h3 {
  margin: 0;
  font-size: 15px;
  color: #2c3e50;
}

.card-count {
  background: #f5f0eb;
  color: #e67e22;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 10px;
}

.card-content {
  max-height: 200px;
  overflow-y: auto;
}

.empty {
  text-align: center;
  color: #999;
  padding: 20px 0;
  font-size: 13px;
}

.list-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f5f5f5;
}

.list-item:last-child {
  border-bottom: none;
}

.item-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.item-name {
  font-size: 13px;
  font-weight: 500;
  color: #333;
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-tag {
  font-size: 11px;
  color: #999;
  margin-right: 6px;
}

.order-item {
  padding: 10px 0;
  border-bottom: 1px solid #f5f5f5;
}

.order-item:last-child {
  border-bottom: none;
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.order-restaurant {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}

.order-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-amount {
  font-size: 14px;
  font-weight: 700;
  color: #e67e22;
}

.order-time {
  font-size: 11px;
  color: #999;
}

.reservation-item {
  padding: 10px 0;
  border-bottom: 1px solid #f5f5f5;
}

.reservation-item:last-child {
  border-bottom: none;
}

.reservation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.reservation-restaurant {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}

.reservation-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.reservation-date {
  font-size: 12px;
  color: #666;
}

.reservation-people {
  font-size: 12px;
  color: #999;
}

.more-link {
  text-align: center;
  color: #e67e22;
  font-size: 12px;
  padding: 8px 0;
  cursor: pointer;
}

.more-link:hover {
  text-decoration: underline;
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

.expense-summary {
  padding: 8px 0;
  font-size: 13px;
  color: #666;
  text-align: center;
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

@media (max-width: 1400px) {
  .content-grid {
    grid-template-columns: repeat(3, 1fr);
  }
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
  .content-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .charts-section {
    grid-template-columns: 1fr;
  }
  .chart-card {
    height: 350px;
  }
}

@media (max-width: 768px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}

.favorites-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.favorites-section h3 {
  margin: 0 0 12px 0;
  font-size: 15px;
  color: #2c3e50;
}

.favorites-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f5f5f5;
}

.favorites-item:last-child {
  border-bottom: none;
}

.favorites-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.favorites-name {
  font-size: 13px;
  font-weight: 500;
  color: #333;
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.favorites-tag {
  font-size: 11px;
  color: #999;
}

.dialog-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f5f5f5;
}

.dialog-item:last-child {
  border-bottom: none;
}

.dialog-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.dialog-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dialog-tag {
  font-size: 12px;
  color: #999;
}

.dialog-reply {
  font-size: 13px;
  color: #666;
  margin-top: 8px;
  padding: 8px;
  background: #f8f9fa;
  border-radius: 4px;
}

.dialog-order-item {
  padding: 12px 0;
  border-bottom: 1px solid #f5f5f5;
}

.dialog-order-item:last-child {
  border-bottom: none;
}

.dialog-order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.dialog-order-restaurant {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.dialog-order-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dialog-order-amount {
  font-size: 14px;
  font-weight: 700;
  color: #e67e22;
}

.dialog-order-time {
  font-size: 12px;
  color: #999;
}

.dialog-reservation-info {
  font-size: 13px;
  color: #666;
  margin-top: 4px;
}
</style>