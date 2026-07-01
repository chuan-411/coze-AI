<template>
  <div class="detail-page">
    <div class="detail-card" v-if="restaurant">
      <!-- ===== 返回按钮 ===== -->
      <el-button class="back-btn" text @click="goBack">
        <el-icon><ArrowLeft /></el-icon> 返回
      </el-button>

      <!-- ===== 餐厅图片轮播 ===== -->
      <el-carousel :interval="4000" height="320px" class="detail-carousel">
        <el-carousel-item v-for="(img, idx) in restaurantImages" :key="idx">
          <img :src="img" class="detail-img" :alt="restaurant.name" />
        </el-carousel-item>
      </el-carousel>

      <!-- ===== 餐厅标题 + 收藏 ===== -->
      <div class="restaurant-header">
        <div class="header-left">
          <h1>{{ restaurant.name }}</h1>
          <div class="sub-info">
            <el-rate
              v-model="restaurant.rating"
              disabled
              show-score
              :colors="['#f39c12', '#f39c12', '#f39c12']"
              :allow-half="true"
              text-color="#e67e22"
            />
            <span class="review-count">{{ reviews.length }} 条评论</span>
          </div>
        </div>
        <el-button
          class="favorite-btn"
          :type="isFavorited ? 'danger' : 'default'"
          :plain="!isFavorited"
          round
          @click="toggleFavorite"
        >
          <el-icon><StarFilled v-if="isFavorited" /><Star v-else /></el-icon>
          {{ isFavorited ? '已收藏' : '收藏' }}
        </el-button>
      </div>

      <!-- ===== 餐厅信息 ===== -->
      <el-row :gutter="16" class="info-grid">
        <el-col :xs="24" :sm="12">
          <div class="info-item">
            <span class="label">📍 地址</span>
            <span>{{ restaurant.address }}</span>
          </div>
        </el-col>
        <el-col :xs="24" :sm="12">
          <div class="info-item">
            <span class="label">🏙️ 城市</span>
            <span>{{ restaurant.city }}</span>
          </div>
        </el-col>
        <el-col :xs="24" :sm="12">
          <div class="info-item">
            <span class="label">🍽️ 菜系</span>
            <el-tag size="default" type="success">{{ restaurant.category || '特色美食' }}</el-tag>
          </div>
        </el-col>
        <el-col :xs="24" :sm="12">
          <div class="info-item">
            <span class="label">💰 人均消费</span>
            <span class="price-text">¥{{ restaurant.avgPrice || 0 }}</span>
          </div>
        </el-col>
        <el-col :span="24">
          <div class="info-item">
            <span class="label">📝 简介</span>
            <span>{{ restaurant.description || '暂无简介' }}</span>
          </div>
        </el-col>
      </el-row>

      <!-- ===== 评分分布 ===== -->
      <div class="rating-distribution" v-if="reviews.length > 0">
        <h4>📊 评分分布</h4>
        <div v-for="(item, idx) in ratingDistribution" :key="idx" class="rating-bar">
          <span class="star-label">{{ idx + 1 }}星</span>
          <el-progress
            :percentage="item.percentage"
            :color="ratingColors[idx]"
            :stroke-width="8"
          />
          <span class="count">{{ item.count }}</span>
        </div>
      </div>

      <!-- ===== 评论区域 ===== -->
      <div class="review-section">
        <h3>💬 用户评论 <span class="review-count-badge">{{ reviews.length }}</span></h3>

        <!-- 发表评论 -->
        <el-card class="review-form-card" shadow="never">
          <div class="rating-select">
            <span class="label">评分：</span>
            <el-rate v-model="newRating" :colors="['#f39c12', '#f39c12', '#f39c12']" />
            <span class="rating-hint" v-if="newRating">{{ newRating }} 星</span>
          </div>
          <el-input
            v-model="newComment"
            type="textarea"
            :rows="3"
            placeholder="分享你的用餐体验..."
            maxlength="500"
            show-word-limit
          />
          <el-button
            class="submit-review-btn"
            type="primary"
            @click="submitReview"
            :loading="submitting"
            :disabled="newRating === 0 || !newComment.trim()"
          >
            {{ submitting ? '提交中...' : '发表评论' }}
          </el-button>
        </el-card>

        <!-- 评论列表 -->
        <div class="reviews-list">
          <div v-if="reviews.length === 0" class="empty">
            <el-empty description="暂无评论，快来发表第一条吧！" />
          </div>
          <div v-for="item in reviews" :key="item.id" class="review-item">
            <div class="review-header">
              <div class="review-user-info">
                <span class="review-user">{{ item.username || '匿名用户' }}</span>
                <el-rate :model-value="item.rating" disabled :colors="['#f39c12', '#f39c12', '#f39c12']" />
              </div>
              <span class="review-time">{{ formatTime(item.createTime) }}</span>
            </div>
            <p class="review-comment">{{ item.comment || '（无文字评论）' }}</p>
          </div>
        </div>
      </div>

      <!-- ===== 下单区域 ===== -->
      <div class="order-section">
        <h3>🛒 立即下单</h3>
        <el-card class="order-form-card" shadow="never">
          <div class="order-input-group">
            <el-input-number
              v-model="orderAmount"
              :min="0.01"
              :max="99999"
              :step="0.01"
              :precision="2"
              class="amount-input"
              placeholder="请输入支付金额"
            />
            <span class="amount-label">¥</span>
          </div>
          <el-input
            v-model="orderRemark"
            placeholder="备注（选填）"
            class="remark-input"
          />
          <div class="order-buttons">
            <el-button
              class="order-btn"
              type="primary"
              @click="submitOrder"
              :loading="orderSubmitting"
              :disabled="orderAmount <= 0"
            >
              {{ orderSubmitting ? '下单中...' : '确认下单' }}
            </el-button>
            <el-button
              class="reserve-btn"
              type="success"
              @click="openReserveDialog"
            >
              预约餐厅
            </el-button>
          </div>
        </el-card>
      </div>

      <!-- ===== 反馈区域 ===== -->
      <div class="feedback-section">
        <h3>📮 向商家反馈 <span class="feedback-count-badge">{{ feedbacks.length }}</span></h3>

        <!-- 提交反馈 -->
        <el-card class="feedback-form-card" shadow="never">
          <div class="feedback-rating">
            <span class="label">评分：</span>
            <el-rate v-model="feedbackRating" :colors="['#f39c12', '#f39c12', '#f39c12']" />
            <span class="rating-hint" v-if="feedbackRating">{{ feedbackRating }} 星</span>
          </div>
          <el-input
            v-model="feedbackContent"
            type="textarea"
            :rows="3"
            placeholder="有任何意见或建议，请告诉我们..."
            maxlength="500"
            show-word-limit
          />
          <el-input
            v-model="feedbackUserName"
            placeholder="您的昵称（选填）"
            class="feedback-name-input"
          />
          <el-button
            class="submit-feedback-btn"
            type="primary"
            @click="submitFeedback"
            :loading="feedbackSubmitting"
            :disabled="!feedbackContent.trim()"
          >
            {{ feedbackSubmitting ? '提交中...' : '提交反馈' }}
          </el-button>
        </el-card>

        <!-- 反馈列表 -->
        <div class="feedbacks-list">
          <div v-if="feedbacks.length === 0" class="empty">
            <el-empty description="暂无反馈，快来提交第一条吧！" />
          </div>
          <div v-for="item in feedbacks" :key="item.id" class="feedback-item">
            <div class="feedback-header">
              <div class="feedback-user-info">
                <span class="feedback-user">{{ item.userName || '匿名用户' }}</span>
                <el-rate v-if="item.rating" :model-value="item.rating" disabled :colors="['#f39c12', '#f39c12', '#f39c12']" />
              </div>
              <span class="feedback-time">{{ formatTime(item.createTime) }}</span>
            </div>
            <p class="feedback-content">{{ item.content }}</p>
            <div v-if="item.reply" class="feedback-reply">
              <span class="reply-label">商家回复：</span>
              <span class="reply-content">{{ item.reply }}</span>
              <span class="reply-time">{{ formatTime(item.replyTime) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 加载状态 ===== -->
    <div v-else class="loading">
      <el-skeleton :rows="10" animated />
    </div>
  </div>

  <!-- ===== 预约弹窗 ===== -->
  <el-dialog title="预约餐厅" v-model="reserveVisible" width="500px">
    <el-form :model="reserveForm" label-width="100px" :rules="reserveRules" ref="reserveFormRef">
      <el-form-item label="预约日期" prop="date">
        <el-date-picker
          v-model="reserveForm.date"
          type="date"
          placeholder="请选择预约日期"
          :min-date="new Date()"
        />
      </el-form-item>
      <el-form-item label="预约时间" prop="time">
        <el-time-picker
          v-model="reserveForm.time"
          placeholder="请选择预约时间"
          :picker-options="{ selectableRange: '10:00:00 - 22:00:00' }"
        />
      </el-form-item>
      <el-form-item label="人数" prop="people">
        <el-input-number
          v-model="reserveForm.people"
          :min="1"
          :max="20"
          placeholder="请输入人数"
        />
      </el-form-item>
      <el-form-item label="联系人" prop="name">
        <el-input v-model="reserveForm.name" placeholder="请输入联系人姓名" />
      </el-form-item>
      <el-form-item label="联系电话" prop="phone">
        <el-input v-model="reserveForm.phone" placeholder="请输入联系电话" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input
          v-model="reserveForm.remark"
          type="textarea"
          :rows="3"
          placeholder="特殊要求（选填）"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="reserveVisible = false">取消</el-button>
      <el-button type="primary" @click="submitReserve" :loading="reserveSubmitting">确认预约</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from '../utils/request'
import {
  ElButton, ElRate, ElTag, ElRow, ElCol,
  ElCard, ElInput, ElEmpty, ElSkeleton,
  ElCarousel, ElCarouselItem, ElIcon, ElProgress,
  ElMessage, ElDialog, ElForm, ElFormItem,
  ElInputNumber, ElDatePicker, ElTimePicker
} from 'element-plus'
import { ArrowLeft, Star, StarFilled } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const restaurantId = ref(route.params.id)

const restaurant = ref(null)
const reviews = ref([])
const isFavorited = ref(false)
const newRating = ref(0)
const newComment = ref('')
const submitting = ref(false)

const feedbacks = ref([])
const feedbackRating = ref(0)
const feedbackContent = ref('')
const feedbackUserName = ref('')
const feedbackSubmitting = ref(false)

const orderAmount = ref(0)
const orderRemark = ref('')
const orderSubmitting = ref(false)

const reserveVisible = ref(false)
const reserveSubmitting = ref(false)
const reserveFormRef = ref()
const reserveForm = ref({
  date: '',
  time: '',
  people: 1,
  name: '',
  phone: '',
  remark: ''
})
const reserveRules = {
  date: [{ required: true, message: '请选择预约日期', trigger: 'change' }],
  time: [{ required: true, message: '请选择预约时间', trigger: 'change' }],
  people: [{ required: true, message: '请输入人数', trigger: 'blur' }],
  name: [{ required: true, message: '请输入联系人姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }]
}

// ===== 餐厅图片（从 image_url 解析多张图片） =====
const restaurantImages = computed(() => {
  if (!restaurant.value) return []

  // ✅ 如果 image_url 存在，解析多张图片（逗号分隔）
  if (restaurant.value.imageUrl) {
    const urls = restaurant.value.imageUrl.split(',').filter(url => url.trim())

    // 如果只有一张图片，自动补充 _1.jpg 和 _2.jpg
    if (urls.length === 1 && urls[0].endsWith('.jpg')) {
      const baseUrl = urls[0]
      const imageUrls = [baseUrl]
      // 自动生成第二张和第三张图片路径
      imageUrls.push(baseUrl.replace('.jpg', '_1.jpg'))
      imageUrls.push(baseUrl.replace('.jpg', '_2.jpg'))

      return imageUrls
    }
    
    if (urls.length > 0) {
      return urls
    }
  }

  // ✅ 降级方案：使用占位图
  const id = restaurant.value.id
  return [
    `https://picsum.photos/seed/${id}/800/400`,
    `https://picsum.photos/seed/${id + 1}/800/400`,
    `https://picsum.photos/seed/${id + 2}/800/400`
  ]
})

// ===== 评分分布 =====
const ratingDistribution = computed(() => {
  if (!reviews.value.length) return []
  const total = reviews.value.length
  const counts = [0, 0, 0, 0, 0]
  reviews.value.forEach(r => {
    if (r.rating >= 1 && r.rating <= 5) counts[r.rating - 1]++
  })
  return counts.map((count, idx) => ({
    count,
    percentage: Math.round((count / total) * 100)
  }))
})

const ratingColors = ['#e74c3c', '#e67e22', '#f1c40f', '#2ecc71', '#27ae60']

// ===== 加载餐厅详情 =====
const loadRestaurant = async () => {
  try {
    const res = await axios.get(`/restaurants/${restaurantId.value}`)
    if (res.data.code === 200) {
      restaurant.value = res.data.data
      loadReviews()
      loadFeedbacks()
      checkFavorite()
    }
  } catch (error) {
    console.error('加载餐厅详情失败', error)
  }
}

// ===== 加载评论 =====
const loadReviews = async () => {
  try {
    const res = await axios.get(`/reviews/restaurant/${restaurantId.value}`)
    if (res.data.code === 200) {
      reviews.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载评论失败', error)
  }
}

// ===== 加载反馈 =====
const loadFeedbacks = async () => {
  try {
    const res = await axios.get(`/feedback/restaurant/${restaurantId.value}`)
    if (res.data.code === 200) {
      feedbacks.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载反馈失败', error)
  }
}

// ===== 检查收藏 =====
const checkFavorite = async () => {
  try {
    const res = await axios.get(`/favorites/check/${restaurantId.value}`)
    if (res.data.code === 200) {
      isFavorited.value = res.data.data
    }
  } catch (error) {
    console.error('检查收藏失败', error)
  }
}

// ===== 切换收藏 =====
const toggleFavorite = async () => {
  try {
    if (isFavorited.value) {
      await axios.delete(`/favorites/${restaurantId.value}`)
      isFavorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await axios.post(`/favorites/${restaurantId.value}`)
      isFavorited.value = true
      ElMessage.success('收藏成功')
    }
  } catch (error) {
    ElMessage.error('操作失败，请重试')
  }
}

// ===== 发表评论 =====
const submitReview = async () => {
  if (newRating.value === 0 || !newComment.value.trim()) {
    ElMessage.warning('请选择评分并输入评论内容')
    return
  }
  submitting.value = true
  try {
    const res = await axios.post('/reviews', null, {
      params: {
        restaurantId: restaurantId.value,
        rating: newRating.value,
        comment: newComment.value.trim()
      }
    })
    if (res.data.code === 200) {
      ElMessage.success('评论成功！')
      newRating.value = 0
      newComment.value = ''
      loadReviews()
    } else {
      ElMessage.error(res.data.message || '评论失败')
    }
  } catch (error) {
    ElMessage.error('评论失败，请重试')
  } finally {
    submitting.value = false
  }
}

// ===== 提交反馈 =====
const submitFeedback = async () => {
  if (!feedbackContent.value.trim()) {
    ElMessage.warning('请输入反馈内容')
    return
  }
  feedbackSubmitting.value = true
  try {
    const res = await axios.post('/feedback/submit', null, {
      params: {
        restaurantId: restaurantId.value,
        content: feedbackContent.value.trim(),
        rating: feedbackRating.value,
        userName: feedbackUserName.value
      }
    })
    if (res.data.code === 200) {
      ElMessage.success('反馈提交成功，商家会尽快回复您')
      feedbackRating.value = 0
      feedbackContent.value = ''
      feedbackUserName.value = ''
      loadFeedbacks()
    } else {
      ElMessage.error(res.data.message || '提交失败')
    }
  } catch (error) {
    ElMessage.error('提交失败，请重试')
  } finally {
    feedbackSubmitting.value = false
  }
}

// ===== 提交订单 =====
const submitOrder = async () => {
  if (orderAmount.value <= 0) {
    ElMessage.warning('请输入有效的支付金额')
    return
  }
  orderSubmitting.value = true
  try {
    const res = await axios.post('/orders/create', null, {
      params: {
        restaurantId: restaurantId.value,
        totalAmount: orderAmount.value,
        remark: orderRemark.value.trim()
      }
    })
    if (res.data.code === 200) {
      ElMessage.success(`下单成功！订单号：${res.data.data.orderNo}`)
      orderAmount.value = 0
      orderRemark.value = ''
    } else {
      ElMessage.error(res.data.message || '下单失败')
    }
  } catch (error) {
    if (error.response?.data?.message === '请先登录') {
      ElMessage.warning('请先登录后再下单')
      router.push('/login')
    } else {
      ElMessage.error('下单失败，请重试')
    }
  } finally {
    orderSubmitting.value = false
  }
}

// ===== 打开预约弹窗 =====
const openReserveDialog = () => {
  reserveVisible.value = true
}

// ===== 提交预约 =====
const submitReserve = async () => {
  if (!reserveFormRef.value) return
  await reserveFormRef.value.validate()
  reserveSubmitting.value = true
  try {
    const dateStr = reserveForm.value.date ? new Date(reserveForm.value.date).toISOString().split('T')[0] : ''
    const timeStr = reserveForm.value.time ? new Date(reserveForm.value.time).toTimeString().slice(0, 8) : ''
    const response = await axios.post('/reservations/create', {
      restaurantId: restaurant.value.id,
      reserveDate: dateStr,
      reserveTime: timeStr,
      peopleCount: reserveForm.value.people,
      contactName: reserveForm.value.name,
      contactPhone: reserveForm.value.phone,
      remark: reserveForm.value.remark
    })
    if (response.data.code === 200) {
      ElMessage.success('预约成功！商家会尽快确认您的预约')
      reserveVisible.value = false
      reserveForm.value = {
        date: '',
        time: '',
        people: 1,
        name: '',
        phone: '',
        remark: ''
      }
    } else {
      ElMessage.error(response.data.message || '预约失败')
    }
  } catch (error) {
    console.error('预约请求失败:', error)
    ElMessage.error('预约失败，请重试')
  } finally {
    reserveSubmitting.value = false
  }
}

// ===== 返回 =====
const goBack = () => {
  router.go(-1)
}

// ===== 格式化时间 =====
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', { hour12: false })
}

onMounted(() => {
  loadRestaurant()
})
</script>

<style scoped>
.detail-page {
  padding: 20px;
  max-width: 900px;
  margin: 0 auto;
}
.detail-card {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}

/* ===== 返回按钮 ===== */
.back-btn {
  padding: 0 0 16px 0;
  font-size: 15px;
  color: #e67e22;
}
.back-btn:hover {
  color: #d35400;
}

/* ===== 轮播图 ===== */
.detail-carousel {
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 16px;
}
.detail-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background-color: #f5f0eb;
}

/* ===== 餐厅标题 ===== */
.restaurant-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.header-left h1 {
  margin: 0 0 6px 0;
  font-size: 28px;
  color: #2c3e50;
}
.sub-info {
  display: flex;
  align-items: center;
  gap: 12px;
}
.review-count {
  color: #888;
  font-size: 14px;
}
.favorite-btn {
  flex-shrink: 0;
}

/* ===== 信息网格 ===== */
.info-grid {
  background: #faf6f0;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 16px;
}
.info-item {
  display: flex;
  flex-direction: column;
  padding: 6px 0;
}
.info-item .label {
  font-size: 12px;
  color: #999;
  margin-bottom: 2px;
}
.info-item span:last-child {
  font-weight: 500;
  color: #333;
}
.price-text {
  font-size: 18px;
  font-weight: 700;
  color: #e67e22;
}

/* ===== 评分分布 ===== */
.rating-distribution {
  padding: 16px 0;
  border-top: 1px solid #f0ebe6;
}
.rating-distribution h4 {
  margin: 0 0 12px 0;
  color: #2c3e50;
}
.rating-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}
.star-label {
  width: 50px;
  font-size: 13px;
  color: #555;
  flex-shrink: 0;
}
.rating-bar .el-progress {
  flex: 1;
}
.rating-bar .count {
  width: 30px;
  font-size: 13px;
  color: #888;
  text-align: right;
  flex-shrink: 0;
}

/* ===== 评论区域 ===== */
.review-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0ebe6;
}
.review-section h3 {
  margin: 0 0 16px 0;
  color: #2c3e50;
}
.review-count-badge {
  background: #e67e22;
  color: white;
  font-size: 12px;
  padding: 2px 10px;
  border-radius: 12px;
  margin-left: 8px;
}

.review-form-card {
  background: #faf6f0;
  border: none;
  border-radius: 12px;
  margin-bottom: 20px;
  padding: 4px 0;
}
.rating-select {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.rating-select .label {
  font-size: 14px;
  color: #555;
}
.rating-hint {
  font-size: 14px;
  font-weight: 600;
  color: #f39c12;
}
.submit-review-btn {
  margin-top: 12px;
  background: #e67e22;
  border-color: #e67e22;
  width: 100%;
}
.submit-review-btn:hover {
  background: #d35400;
  border-color: #d35400;
}

/* ===== 评论列表 ===== */
.reviews-list {
  max-height: 500px;
  overflow-y: auto;
}
.review-item {
  padding: 14px 0;
  border-bottom: 1px solid #f5f0eb;
}
.review-item:last-child {
  border-bottom: none;
}
.review-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
}
.review-user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.review-user {
  font-weight: 600;
  color: #2c3e50;
}
.review-time {
  color: #999;
  font-size: 12px;
  white-space: nowrap;
}
.review-comment {
  margin: 6px 0 0 0;
  color: #555;
  line-height: 1.6;
}

/* ===== 下单区域 ===== */
.order-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0ebe6;
}
.order-section h3 {
  margin: 0 0 16px 0;
  color: #2c3e50;
}

.order-form-card {
  background: #fff5f0;
  border: 1px solid #ffe4d4;
  border-radius: 12px;
  margin-bottom: 20px;
  padding: 20px;
}

.order-input-group {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.amount-input {
  flex: 1;
}

.amount-label {
  font-size: 24px;
  font-weight: 700;
  color: #e67e22;
}

.remark-input {
  margin-bottom: 16px;
}

.order-buttons {
  display: flex;
  gap: 12px;
}

.order-btn {
  flex: 1;
  background: #e67e22;
  border-color: #e67e22;
  height: 44px;
  font-size: 16px;
  font-weight: 600;
}

.order-btn:hover {
  background: #d35400;
  border-color: #d35400;
}

.reserve-btn {
  flex: 1;
  height: 44px;
  font-size: 16px;
  font-weight: 600;
}

/* ===== 反馈区域 ===== */
.feedback-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0ebe6;
}
.feedback-section h3 {
  margin: 0 0 16px 0;
  color: #2c3e50;
}
.feedback-count-badge {
  background: #3498db;
  color: white;
  font-size: 12px;
  padding: 2px 10px;
  border-radius: 12px;
  margin-left: 8px;
}

.feedback-form-card {
  background: #f0f7ff;
  border: none;
  border-radius: 12px;
  margin-bottom: 20px;
  padding: 4px 0;
}
.feedback-rating {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.feedback-rating .label {
  font-size: 14px;
  color: #555;
}
.feedback-name-input {
  margin-top: 12px;
}
.submit-feedback-btn {
  margin-top: 12px;
  background: #3498db;
  border-color: #3498db;
  width: 100%;
}
.submit-feedback-btn:hover {
  background: #2980b9;
  border-color: #2980b9;
}

/* ===== 反馈列表 ===== */
.feedbacks-list {
  max-height: 500px;
  overflow-y: auto;
}
.feedback-item {
  padding: 14px 0;
  border-bottom: 1px solid #f5f0eb;
}
.feedback-item:last-child {
  border-bottom: none;
}
.feedback-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.feedback-user-info {
  display: flex;
  align-items: center;
  gap: 8px;
}
.feedback-user {
  font-size: 15px;
  font-weight: 600;
  color: #2c3e50;
}
.feedback-time {
  font-size: 13px;
  color: #aaa;
}
.feedback-content {
  margin: 6px 0 0 0;
  color: #555;
  line-height: 1.6;
}
.feedback-reply {
  margin-top: 10px;
  padding: 10px 14px;
  background: #f0f7ff;
  border-radius: 8px;
  border-left: 3px solid #3498db;
}
.reply-label {
  font-size: 13px;
  font-weight: 600;
  color: #3498db;
}
.reply-content {
  font-size: 14px;
  color: #555;
  margin-left: 6px;
}
.reply-time {
  font-size: 12px;
  color: #aaa;
  margin-left: 8px;
}

/* ===== 加载状态 ===== */
.loading {
  padding: 40px 0;
}

.empty {
  padding: 30px 0;
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .detail-page {
    padding: 12px;
  }
  .detail-card {
    padding: 16px;
  }
  .restaurant-header {
    flex-direction: column;
  }
  .header-left h1 {
    font-size: 22px;
  }
  .info-grid {
    padding: 12px;
  }
  .info-item {
    padding: 4px 0;
  }
  .detail-carousel {
    height: 200px;
  }
}
</style>