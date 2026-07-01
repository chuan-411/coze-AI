<template>
  <div class="owner-dashboard">
    <div class="stats-row" v-if="activeTab !== 'stats'">
      <el-row :gutter="16">
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-icon">📋</div>
            <div class="stat-content">
              <span class="stat-num">{{ statsOverview.todayOrders || 0 }}</span>
              <span class="stat-label">今日订单</span>
            </div>
            <div class="stat-trend" :class="statsOverview.orderGrowth >= 0 ? 'up' : 'down'">
              <span>{{ statsOverview.orderGrowth >= 0 ? '↑' : '↓' }} {{ Math.abs(statsOverview.orderGrowth || 0) }}%</span>
              <span class="trend-label">较昨日</span>
            </div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card revenue">
            <div class="stat-icon">💰</div>
            <div class="stat-content">
              <span class="stat-num">¥{{ formatMoney(statsOverview.todayRevenue) }}</span>
              <span class="stat-label">今日营收</span>
            </div>
            <div class="stat-trend" :class="statsOverview.revenueGrowth >= 0 ? 'up' : 'down'">
              <span>{{ statsOverview.revenueGrowth >= 0 ? '↑' : '↓' }} {{ Math.abs(statsOverview.revenueGrowth || 0) }}%</span>
              <span class="trend-label">较昨日</span>
            </div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-icon">🍲</div>
            <div class="stat-content">
              <span class="stat-num">{{ statsOverview.activeDishes || 0 }}</span>
              <span class="stat-label">在售菜品</span>
            </div>
            <div class="stat-desc">菜品数量</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-icon">👥</div>
            <div class="stat-content">
              <span class="stat-num">{{ statsOverview.totalCustomers || 0 }}</span>
              <span class="stat-label">累计顾客</span>
            </div>
            <div class="stat-desc">注册顾客</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card pending">
            <div class="stat-icon">⏳</div>
            <div class="stat-content">
              <span class="stat-num">{{ statsOverview.pendingOrders || 0 }}</span>
              <span class="stat-label">待处理订单</span>
            </div>
            <div class="stat-desc">待确认订单</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-icon">📊</div>
            <div class="stat-content">
              <span class="stat-num">¥{{ formatMoney(customerStats.avgOrderValue) }}</span>
              <span class="stat-label">客单价</span>
            </div>
            <div class="stat-desc">平均订单金额</div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <el-tabs v-model="activeTab" @tab-click="handleTabClick">
      <el-tab-pane label="我的店铺" name="restaurants">
        <div class="toolbar">
          <el-button type="primary" @click="openCreateDialog">
            <el-icon><Plus /></el-icon> 创建店铺
          </el-button>
        </div>
        <div class="restaurant-list" v-if="restaurants.length > 0">
          <el-row :gutter="16">
            <el-col :span="8" v-for="item in restaurants" :key="item.id">
              <el-card class="restaurant-card" shadow="hover">
                <div class="card-image">
                  <img :src="getFirstImage(item.imageUrl) || '/default-restaurant.jpg'" alt="店铺图片" @error="handleImageError" />
                </div>
                <div class="card-body">
                  <h3>{{ item.name }}</h3>
                  <div class="info">
                    <span>📍 {{ item.city }}</span>
                    <span>💰 ¥{{ item.avgPrice }}</span>
                  </div>
                  <div class="info">
                    <span>🍽️ {{ item.cuisine || '特色美食' }}</span>
                  </div>
                  <div class="actions">
                    <el-button size="small" type="primary" @click="editRestaurant(item)">编辑</el-button>
                    <el-button size="small" type="danger" @click="deleteRestaurant(item.id)">删除</el-button>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
        <el-empty v-else description="您还没有店铺">
          <el-button type="primary" @click="openCreateDialog">创建店铺</el-button>
        </el-empty>
      </el-tab-pane>

      <el-tab-pane label="绑定美食" name="bind">
        <div class="toolbar">
          <el-input v-model="searchKeyword" placeholder="搜索店铺名称" style="width: 200px;" clearable @keyup.enter="loadUnboundRestaurants">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </div>
        <div v-if="loadingUnbound" v-loading="loadingUnbound" style="min-height: 200px;"></div>
        <div class="restaurant-list" v-else-if="unboundRestaurants.length > 0">
          <el-row :gutter="16">
            <el-col :span="8" v-for="item in filteredUnbound" :key="item.id">
              <el-card class="restaurant-card bind-card" shadow="hover">
                <div class="card-image">
                  <img :src="getFirstImage(item.imageUrl) || '/default-restaurant.jpg'" alt="店铺图片" @error="handleImageError" />
                </div>
                <div class="card-body">
                  <h3>{{ item.name }}</h3>
                  <div class="info">
                    <span>📍 {{ item.city }}</span>
                    <span>💰 ¥{{ item.avgPrice }}</span>
                  </div>
                  <div class="info">
                    <span>🍽️ {{ item.cuisine || '特色美食' }}</span>
                  </div>
                  <div class="actions">
                    <el-button size="small" type="success" @click="bindRestaurant(item.id)" :loading="bindingId === item.id">绑定</el-button>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
        <el-empty v-else description="暂无未绑定的店铺">
          <span>所有店铺已被商家绑定，您可以创建新店铺</span>
        </el-empty>
      </el-tab-pane>

      <el-tab-pane label="反馈管理" name="feedbacks">
        <div class="toolbar">
          <el-select v-model="feedbackFilter" placeholder="全部状态" size="small" style="width: 150px">
            <el-option label="全部" value="" />
            <el-option label="已回复" value="replied" />
            <el-option label="未回复" value="unreplied" />
          </el-select>
        </div>
        <div v-if="loadingFeedbacks" v-loading="loadingFeedbacks" style="min-height: 200px;"></div>
        <el-table v-else :data="filteredFeedbacks" border style="width:100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="restaurantName" label="店铺" width="150" />
          <el-table-column prop="userName" label="用户" width="100" />
          <el-table-column prop="rating" label="评分" width="80">
            <template #default="{row}">
              <el-rate v-model="row.rating" disabled size="small" show-score text-color="#ff9900" score-template="{value}分" />
            </template>
          </el-table-column>
          <el-table-column prop="content" label="反馈内容" min-width="200" />
          <el-table-column prop="reply" label="回复" min-width="150">
            <template #default="{row}">
              <span v-if="row.reply" class="reply-text">{{ row.reply }}</span>
              <span v-else class="no-reply">暂无回复</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="提交时间" width="180" />
          <el-table-column label="操作" width="120">
            <template #default="{row}">
              <el-button size="small" @click="openReplyDialog(row)">回复</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loadingFeedbacks && feedbacks.length === 0" description="暂无用户反馈" />
      </el-tab-pane>

      <el-tab-pane label="预约管理" name="reservations">
        <div class="toolbar">
          <el-select v-model="reservationFilter" placeholder="全部状态" size="small" style="width: 150px">
            <el-option label="全部" value="" />
            <el-option label="待确认" :value="0" />
            <el-option label="已确认" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已取消" :value="3" />
          </el-select>
        </div>
        <div v-if="loadingReservations" v-loading="loadingReservations" style="min-height: 200px;"></div>
        <el-table v-else :data="filteredReservations" border style="width:100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="reserveNo" label="预约编号" width="150" />
          <el-table-column prop="username" label="用户" width="100" />
          <el-table-column prop="reserveDate" label="预约日期" width="120">
            <template #default="{row}">
              {{ formatDate(row.reserveDate) }}
            </template>
          </el-table-column>
          <el-table-column prop="reserveTime" label="预约时间" width="100" />
          <el-table-column prop="peopleCount" label="人数" width="80" />
          <el-table-column prop="contactName" label="联系人" width="100" />
          <el-table-column prop="contactPhone" label="联系电话" width="130" />
          <el-table-column prop="remark" label="备注" min-width="150" />
          <el-table-column label="状态" width="100">
            <template #default="{row}">
              <el-tag :type="getReservationStatusType(row.status)">
                {{ getReservationStatusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="预约时间" width="180" />
          <el-table-column label="操作" width="200">
            <template #default="{row}">
              <el-button size="small" type="primary" @click="confirmReservation(row)" v-if="row.status === 0">确认预约</el-button>
              <el-button size="small" type="success" @click="completeReservation(row)" v-if="row.status === 1">标记完成</el-button>
              <el-button size="small" type="danger" @click="cancelReservation(row)">取消预约</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loadingReservations && reservations.length === 0" description="暂无预约记录" />
      </el-tab-pane>

      <el-tab-pane label="数据报表" name="stats">
        <div class="stats-container">
          <div class="chart-row">
            <el-card class="chart-card" shadow="hover">
              <div class="chart-header">
                <h3>📈 营收趋势</h3>
                <el-radio-group v-model="revenuePeriod" size="small" @change="loadRevenueTrend">
                  <el-radio-button value="day">日</el-radio-button>
                  <el-radio-button value="week">周</el-radio-button>
                  <el-radio-button value="month">月</el-radio-button>
                </el-radio-group>
              </div>
              <div ref="revenueChartRef" class="chart-container" v-loading="loadingRevenue"></div>
            </el-card>

            <el-card class="chart-card" shadow="hover">
              <div class="chart-header">
                <h3>📊 订单趋势</h3>
              </div>
              <div ref="orderChartRef" class="chart-container" v-loading="loadingOrder"></div>
            </el-card>
          </div>

          <div class="chart-row">
            <el-card class="chart-card" shadow="hover">
              <div class="chart-header">
                <h3>🏆 热销菜品排行</h3>
              </div>
              <div class="top-dishes-list" v-loading="loadingTopDishes">
                <div class="dish-item" v-for="item in topDishes" :key="item.rank">
                  <div class="dish-rank" :class="'rank-' + item.rank">{{ item.rank }}</div>
                  <div class="dish-info">
                    <div class="dish-name">{{ item.name }}</div>
                    <div class="dish-restaurant">{{ item.restaurant }}</div>
                  </div>
                  <div class="dish-stats">
                    <div class="dish-sales">销量: {{ item.sales }}</div>
                    <div class="dish-revenue">营收: ¥{{ formatMoney(item.revenue) }}</div>
                  </div>
                </div>
                <el-empty v-if="!loadingTopDishes && topDishes.length === 0" description="暂无菜品数据" />
              </div>
            </el-card>

            <el-card class="chart-card" shadow="hover">
              <div class="chart-header">
                <h3>👥 客单价统计</h3>
              </div>
              <div class="customer-stats-grid">
                <div class="stat-box">
                  <div class="stat-value">¥{{ formatMoney(customerStats.avgOrderValue) }}</div>
                  <div class="stat-name">平均客单价</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ customerStats.newCustomers || 0 }}</div>
                  <div class="stat-name">新顾客数</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ customerStats.returningCustomers || 0 }}</div>
                  <div class="stat-name">回头客数</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ customerStats.avgVisitFrequency || 0 }}</div>
                  <div class="stat-name">平均到访次数</div>
                </div>
              </div>
            </el-card>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="地址" prop="address">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="城市" prop="city">
          <el-select v-model="form.city" placeholder="选择城市">
            <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="人均消费" prop="avgPrice">
          <el-input-number v-model="form.avgPrice" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="菜系" prop="cuisine">
          <el-select v-model="form.cuisine" placeholder="选择菜系">
            <el-option v-for="c in cuisines" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="评分" prop="rating">
          <el-rate v-model="form.rating" :max="5" allow-half />
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input type="textarea" v-model="form.description" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="店铺图片">
          <div class="upload-container">
            <el-upload class="upload-demo" action="/api/upload" :headers="{ Authorization: 'Bearer ' + token }" :file-list="fileList" :on-success="handleUploadSuccess" :on-remove="handleRemove" :before-upload="beforeUpload" list-type="picture-card" :limit="6" multiple>
              <el-icon><Plus /></el-icon>
            </el-upload>
            <div class="upload-tip">支持 JPG/PNG 格式，最多上传 6 张</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRestaurant" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog title="回复反馈" v-model="replyVisible" width="500px">
      <el-form :model="replyForm" label-width="80px">
        <el-form-item label="反馈内容">
          <el-input type="textarea" :model-value="currentFeedback?.content" :rows="3" disabled />
        </el-form-item>
        <el-form-item label="回复内容" required>
          <el-input type="textarea" v-model="replyForm.reply" :rows="4" placeholder="请输入回复内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReply" :loading="replyLoading">发送回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, reactive, nextTick, watch } from 'vue'
import axios from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import * as echarts from 'echarts'

const token = computed(() => localStorage.getItem('token'))
const activeTab = ref('restaurants')

const restaurants = ref([])
const unboundRestaurants = ref([])
const feedbacks = ref([])

const searchKeyword = ref('')
const feedbackFilter = ref('')

const loadingUnbound = ref(false)
const loadingFeedbacks = ref(false)
const loadingReservations = ref(false)
const bindingId = ref(null)

const reservations = ref([])
const reservationFilter = ref('')

const dialogVisible = ref(false)
const dialogTitle = ref('创建店铺')
const saving = ref(false)
const formRef = ref()
const fileList = ref([])
const isEdit = ref(false)
const editId = ref(null)

const replyVisible = ref(false)
const replyLoading = ref(false)
const replyForm = ref({ reply: '' })
const currentFeedback = ref(null)

const cities = ['北京', '上海', '广州', '深圳', '天津', '成都', '杭州', '长沙', '西安', '哈尔滨', '乌鲁木齐', '重庆', '昆明', '武汉']
const cuisines = ['北京菜', '火锅', '川菜', '粤菜', '西北菜', '日料', '湘菜', '浙菜', '东北菜', '鲁菜', '徽菜', '闽菜', '云南菜', '新疆菜', '东南亚菜', '湖北菜', '西餐']

const statsOverview = reactive({
  todayOrders: 0,
  todayRevenue: 0,
  yesterdayOrders: 0,
  yesterdayRevenue: 0,
  orderGrowth: 0,
  revenueGrowth: 0,
  activeDishes: 0,
  totalCustomers: 0,
  pendingOrders: 0
})

const customerStats = reactive({
  newCustomers: 0,
  returningCustomers: 0,
  avgVisitFrequency: 0,
  avgOrderValue: 0
})

const topDishes = ref([])
const revenuePeriod = ref('day')
const revenueTrend = ref({ labels: [], data: [] })
const orderTrendData = ref({ labels: [], orderCount: [], avgOrderValue: [] })

const loadingRevenue = ref(false)
const loadingOrder = ref(false)
const loadingTopDishes = ref(false)

const revenueChartRef = ref(null)
const orderChartRef = ref(null)
let revenueChart = null
let orderChart = null

const form = ref({ name: '', address: '', city: '', avgPrice: 0, cuisine: '', rating: 0, description: '', imageUrl: '' })
const rules = {
  name: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  address: [{ required: true, message: '请输入地址', trigger: 'blur' }],
  city: [{ required: true, message: '请选择城市', trigger: 'change' }],
  cuisine: [{ required: true, message: '请选择菜系', trigger: 'change' }]
}

const getFirstImage = (imageUrl) => {
  if (!imageUrl) return null
  const urls = imageUrl.split(',').filter(url => url.trim())
  if (urls.length === 0) return null
  let first = urls[0].trim()
  if (first.startsWith('/')) first = `http://localhost:8081${first}`
  return first
}

const loadRestaurants = async () => {
  try {
    const res = await axios.get('owner/restaurants')
    if (res.data.code === 200) restaurants.value = res.data.data || []
  } catch (error) { console.error('加载店铺失败', error) }
}

const loadUnboundRestaurants = async () => {
  loadingUnbound.value = true
  try {
    const res = await axios.get('owner/unbound')
    if (res.data.code === 200) unboundRestaurants.value = res.data.data || []
  } catch (error) { console.error('加载未绑定店铺失败', error) }
  finally { loadingUnbound.value = false }
}

const loadFeedbacks = async () => {
  loadingFeedbacks.value = true
  try {
    const res = await axios.get('owner/feedbacks')
    if (res.data.code === 200) feedbacks.value = res.data.data || []
  } catch (error) { console.error('加载反馈失败', error) }
  finally { loadingFeedbacks.value = false }
}

const loadReservations = async () => {
  loadingReservations.value = true
  try {
    const res = await axios.get('owner/reservations')
    if (res.data.code === 200) reservations.value = res.data.data || []
  } catch (error) { console.error('加载预约失败', error) }
  finally { loadingReservations.value = false }
}

const loadStatsOverview = async () => {
  try {
    const res = await axios.get('owner/stats/overview')
    if (res.data.code === 200) {
      Object.assign(statsOverview, res.data.data)
    }
  } catch (error) { console.error('加载统计概览失败', error) }
}

const loadCustomerStats = async () => {
  try {
    const res = await axios.get('owner/stats/customer-stats')
    if (res.data.code === 200) {
      Object.assign(customerStats, res.data.data)
    }
  } catch (error) { console.error('加载顾客统计失败', error) }
}

const loadRevenueTrend = async () => {
  loadingRevenue.value = true
  try {
    const res = await axios.get(`owner/stats/revenue-trend?period=${revenuePeriod.value}`)
    if (res.data.code === 200) {
      revenueTrend.value = res.data.data
      nextTick(() => initRevenueChart())
    }
  } catch (error) { console.error('加载营收趋势失败', error) }
  finally { loadingRevenue.value = false }
}

const loadTopDishes = async () => {
  loadingTopDishes.value = true
  try {
    const res = await axios.get('owner/stats/top-dishes')
    if (res.data.code === 200) {
      topDishes.value = res.data.data || []
    }
  } catch (error) { console.error('加载热销菜品失败', error) }
  finally { loadingTopDishes.value = false }
}

const loadOrderTrend = async () => {
  loadingOrder.value = true
  try {
    const res = await axios.get('owner/stats/order-trend')
    if (res.data.code === 200) {
      orderTrendData.value = res.data.data
      nextTick(() => initOrderChart())
    }
  } catch (error) { console.error('加载订单趋势失败', error) }
  finally { loadingOrder.value = false }
}

const initRevenueChart = () => {
  if (!revenueChartRef.value) return
  if (revenueChart) {
    revenueChart.dispose()
    revenueChart = null
  }
  revenueChart = echarts.init(revenueChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>营收: ¥{c}'
    },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: revenueTrend.value.labels || [], axisLine: { lineStyle: { color: '#ddd' } } },
    yAxis: { type: 'value', axisLine: { lineStyle: { color: '#ddd' } } },
    series: [{
      name: '营收',
      type: 'line',
      smooth: true,
      data: revenueTrend.value.data ? revenueTrend.value.data.map(v => Number(v)) : [],
      lineStyle: { color: '#e67e22', width: 3 },
      itemStyle: { color: '#e67e22' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(230, 126, 34, 0.3)' },
          { offset: 1, color: 'rgba(230, 126, 34, 0.05)' }
        ])
      }
    }]
  }
  revenueChart.setOption(option)
}

const initOrderChart = () => {
  if (!orderChartRef.value) return
  if (orderChart) {
    orderChart.dispose()
    orderChart = null
  }
  orderChart = echarts.init(orderChartRef.value)
  const option = {
    tooltip: { trigger: 'axis' },
    legend: { data: ['订单数', '客单价'], top: 0 },
    grid: { left: '3%', right: '4%', bottom: '3%', top: '15%', containLabel: true },
    xAxis: { type: 'category', data: orderTrendData.value.labels || [], axisLine: { lineStyle: { color: '#ddd' } } },
    yAxis: [
      { type: 'value', name: '订单数', position: 'left', axisLine: { lineStyle: { color: '#3498db' } } },
      { type: 'value', name: '客单价(¥)', position: 'right', axisLine: { lineStyle: { color: '#e67e22' } } }
    ],
    series: [
      { name: '订单数', type: 'bar', data: orderTrendData.value.orderCount || [], itemStyle: { color: '#3498db' } },
      { name: '客单价', type: 'line', yAxisIndex: 1, smooth: true, data: orderTrendData.value.avgOrderValue ? orderTrendData.value.avgOrderValue.map(v => Number(v)) : [], lineStyle: { color: '#e67e22', width: 2 }, itemStyle: { color: '#e67e22' } }
    ]
  }
  orderChart.setOption(option)
}

const formatMoney = (value) => {
  if (!value) return '0.00'
  return Number(value).toFixed(2)
}

const handleTabClick = (tab) => {
  if (tab.props.name === 'restaurants') loadRestaurants()
  if (tab.props.name === 'bind') loadUnboundRestaurants()
  if (tab.props.name === 'feedbacks') loadFeedbacks()
  if (tab.props.name === 'reservations') loadReservations()
  if (tab.props.name === 'stats') {
    loadRevenueTrend()
    loadOrderTrend()
    loadTopDishes()
    loadCustomerStats()
  }
}

const filteredUnbound = computed(() => {
  if (!searchKeyword.value) return unboundRestaurants.value
  const keyword = searchKeyword.value.toLowerCase()
  return unboundRestaurants.value.filter(item => item.name.toLowerCase().includes(keyword) || item.city.toLowerCase().includes(keyword))
})

const filteredFeedbacks = computed(() => {
  if (!feedbackFilter.value) return feedbacks.value
  if (feedbackFilter.value === 'replied') return feedbacks.value.filter(f => f.reply)
  return feedbacks.value.filter(f => !f.reply)
})

const filteredReservations = computed(() => {
  if (!reservationFilter.value && reservationFilter.value !== 0) return reservations.value
  return reservations.value.filter(r => r.status === reservationFilter.value)
})

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN')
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

const confirmReservation = async (row) => {
  try {
    await axios.put(`owner/reservation/${row.id}/status`, null, { params: { status: 1 } })
    ElMessage.success('预约已确认')
    loadReservations()
  } catch (error) { ElMessage.error('操作失败') }
}

const completeReservation = async (row) => {
  try {
    await axios.put(`owner/reservation/${row.id}/status`, null, { params: { status: 2 } })
    ElMessage.success('预约已完成')
    loadReservations()
  } catch (error) { ElMessage.error('操作失败') }
}

const cancelReservation = async (row) => {
  try {
    await ElMessageBox.confirm('确定要取消此预约吗？', '警告', { type: 'warning' })
    await axios.put(`owner/reservation/${row.id}/status`, null, { params: { status: 3 } })
    ElMessage.success('预约已取消')
    loadReservations()
  } catch (error) { if (error !== 'cancel') ElMessage.error('操作失败') }
}

const openCreateDialog = () => {
  isEdit.value = false
  editId.value = null
  dialogTitle.value = '创建店铺'
  form.value = { name: '', address: '', city: '', avgPrice: 0, cuisine: '', rating: 0, description: '', imageUrl: '' }
  fileList.value = []
  dialogVisible.value = true
}

const editRestaurant = (item) => {
  isEdit.value = true
  editId.value = item.id
  dialogTitle.value = '编辑店铺'
  form.value = { ...item, cuisine: item.cuisine || '特色美食' }
  if (item.imageUrl) {
    const urls = item.imageUrl.split(',').filter(url => url.trim())
    fileList.value = urls.map((url, index) => ({ name: `图片${index + 1}`, url: url.startsWith('/') ? `http://localhost:8081${url}` : url, response: { data: url } }))
  } else { fileList.value = [] }
  dialogVisible.value = true
}

const saveRestaurant = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  saving.value = true
  try {
    const imageUrls = fileList.value.filter(item => item.response && item.response.data).map(item => item.response.data)
    form.value.imageUrl = imageUrls.join(',')
    let res
    if (isEdit.value) res = await axios.put(`owner/restaurant/${editId.value}`, form.value)
    else res = await axios.post('owner/restaurant', form.value)
    if (res.data.code === 200) {
      ElMessage.success(isEdit.value ? '店铺更新成功' : '店铺创建成功')
      dialogVisible.value = false
      loadRestaurants()
    } else { ElMessage.error(res.data.message || '操作失败') }
  } catch (error) { ElMessage.error('操作失败，请检查网络') }
  finally { saving.value = false }
}

const deleteRestaurant = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除此店铺吗？此操作不可撤销！', '警告', { type: 'warning' })
    const res = await axios.delete(`owner/restaurant/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('店铺已删除')
      loadRestaurants()
    } else { ElMessage.error(res.data.message || '删除失败') }
  } catch (error) { if (error !== 'cancel') ElMessage.error('删除失败') }
}

const bindRestaurant = async (id) => {
  bindingId.value = id
  try {
    const res = await axios.post(`owner/bind/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('绑定成功')
      loadUnboundRestaurants()
      loadRestaurants()
    } else { ElMessage.error(res.data.message || '绑定失败') }
  } catch (error) { ElMessage.error('绑定失败') }
  finally { bindingId.value = null }
}

const openReplyDialog = (row) => {
  currentFeedback.value = row
  replyForm.value = { reply: row.reply || '' }
  replyVisible.value = true
}

const submitReply = async () => {
  if (!replyForm.value.reply.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  replyLoading.value = true
  try {
    await axios.put(`owner/feedback/${currentFeedback.value.id}/reply`, null, { params: { reply: replyForm.value.reply.trim() } })
    ElMessage.success('回复成功')
    replyVisible.value = false
    loadFeedbacks()
  } catch (error) { ElMessage.error('回复失败') }
  finally { replyLoading.value = false }
}

const handleUploadSuccess = (res, file) => {
  if (res.code === 200) {
    fileList.value.push({ name: file.name, url: `http://localhost:8081${res.data}`, response: { data: res.data } })
    ElMessage.success('图片上传成功')
  } else { ElMessage.error(res.message || '上传失败') }
}

const handleRemove = (file) => {
  const index = fileList.value.findIndex(item => item.uid === file.uid)
  if (index !== -1) fileList.value.splice(index, 1)
}

const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) { ElMessage.error('请上传图片文件'); return false }
  if (file.size > 2 * 1024 * 1024) { ElMessage.error('图片大小不能超过 2MB'); return false }
  if (fileList.value.length >= 6) { ElMessage.warning('最多上传 6 张图片'); return false }
  return true
}

const handleImageError = (e) => { e.target.src = '/default-restaurant.jpg' }

onMounted(() => { 
  loadRestaurants()
  loadStatsOverview()
  loadCustomerStats()
})
</script>

<style scoped>
.owner-dashboard { padding: 20px; max-width: 1400px; margin: 0 auto; }
.toolbar { margin-bottom: 16px; display: flex; justify-content: flex-end; gap: 12px; }
.restaurant-list { margin-top: 16px; }
.restaurant-card { margin-bottom: 16px; transition: transform 0.2s; }
.restaurant-card:hover { transform: translateY(-4px); }
.restaurant-card.bind-card { border: 1px dashed #d9d9d9; }
.card-image { height: 160px; overflow: hidden; border-radius: 8px 8px 0 0; background: #f5f0eb; }
.card-image img { width: 100%; height: 100%; object-fit: cover; }
.card-body { padding: 12px; }
.card-body h3 { margin: 0 0 8px; font-size: 16px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.card-body .info { display: flex; gap: 12px; font-size: 13px; color: #666; margin-bottom: 4px; }
.actions { margin-top: 10px; display: flex; gap: 8px; }
.upload-tip { font-size: 12px; color: #999; margin-top: 4px; }
.reply-text { color: #3498db; font-weight: 500; }
.no-reply { color: #aaa; font-style: italic; }

.stats-row { margin-bottom: 20px; }
.stat-card { display: flex; align-items: center; gap: 12px; padding: 16px; border-radius: 8px; transition: transform 0.2s; }
.stat-card:hover { transform: translateY(-2px); }
.stat-card.revenue { border-left: 4px solid #e67e22; }
.stat-card.pending { border-left: 4px solid #f39c12; }
.stat-icon { font-size: 28px; }
.stat-content { flex: 1; }
.stat-num { display: block; font-size: 24px; font-weight: 700; color: #333; }
.stat-label { font-size: 13px; color: #888; }
.stat-trend { font-size: 12px; }
.stat-trend.up { color: #27ae60; }
.stat-trend.down { color: #e74c3c; }
.trend-label { margin-left: 4px; color: #999; }
.stat-desc { font-size: 12px; color: #999; }

.stats-container { padding: 10px 0; }
.chart-row { display: flex; gap: 16px; margin-bottom: 16px; }
.chart-card { flex: 1; }
.chart-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.chart-header h3 { margin: 0; font-size: 16px; }
.chart-container { height: 280px; }

.top-dishes-list { max-height: 320px; overflow-y: auto; }
.dish-item { display: flex; align-items: center; padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.dish-item:last-child { border-bottom: none; }
.dish-rank { width: 32px; height: 32px; line-height: 32px; text-align: center; border-radius: 50%; font-weight: bold; font-size: 14px; margin-right: 12px; background: #f5f5f5; color: #666; }
.dish-rank.rank-1 { background: #e67e22; color: #fff; }
.dish-rank.rank-2 { background: #95a5a6; color: #fff; }
.dish-rank.rank-3 { background: #d35400; color: #fff; }
.dish-info { flex: 1; }
.dish-name { font-weight: 500; font-size: 14px; }
.dish-restaurant { font-size: 12px; color: #999; }
.dish-stats { text-align: right; }
.dish-sales { font-size: 13px; color: #666; }
.dish-revenue { font-size: 14px; font-weight: 600; color: #e67e22; }

.customer-stats-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; }
.stat-box { text-align: center; padding: 20px; background: #fafafa; border-radius: 8px; }
.stat-value { font-size: 28px; font-weight: 700; color: #e67e22; }
.stat-name { font-size: 13px; color: #888; margin-top: 4px; }
</style>