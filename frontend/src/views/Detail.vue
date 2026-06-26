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
            <el-tag size="default" type="success">{{ restaurant.cuisine || '特色美食' }}</el-tag>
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
    </div>

    <!-- ===== 加载状态 ===== -->
    <div v-else class="loading">
      <el-skeleton :rows="10" animated />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from '../utils/request'
import {
  ElButton, ElRate, ElTag, ElRow, ElCol,
  ElCard, ElInput, ElEmpty, ElSkeleton,
  ElCarousel, ElCarouselItem, ElIcon, ElProgress,
  ElMessage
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

// ===== 餐厅图片（使用占位图） =====
const restaurantImages = computed(() => {
  if (!restaurant.value) return []
  // 如果当前餐厅是潮汕牛肉火锅（id=15），显示三张图片
  if (restaurant.value.id === 15) {
    return [
      '/images/chaoshan_beef.jpg',
      '/images/chaoshan_beef_1.jpg',
      '/images/chaoshan_beef_2.jpg'
    ]
  }
  if (restaurant.value.id === 1) {
      return [
        '/images/quanjude_duck.jpg',
        '/images/quanjude_duck_1.jpg',
        '/images/quanjude_duck_2.jpg'
      ]
  }
  if (restaurant.value.id === 2) {
      return [
        '/images/haidilao.jpg',
        '/images/haidilao_1.jpg',
        '/images/haidilao_2.jpg'
      ]
    }
  if (restaurant.value.id === 3) {
        return [
          '/images/chuanwei.jpg',
          '/images/chuanwei_1.jpg',
          '/images/chuanwei_2.jpg'
        ]
    }
  if (restaurant.value.id === 4) {
          return [
            '/images/yuezhen.jpg',
            '/images/yuezhen_1.jpg',
            '/images/yuezhen_2.jpg'
          ]
    }
  if (restaurant.value.id === 5) {
        return [
          '/images/lanzhou_noodles.jpg',
          '/images/lanzhou_noodles_1.jpg',
          '/images/lanzhou_noodles_2.jpg'
        ]
  }
  if (restaurant.value.id === 6) {
        return [
          '/images/sichuan_hotpot.jpg',
          '/images/sichuan_hotpot_1.jpg',
          '/images/sichuan_hotpot_2.jpg'
        ]
  }
  if (restaurant.value.id === 7) {
            return [
              '/images/yuewei.jpg',
              '/images/yuewei_1.jpg',
              '/images/yuewei_2.jpg'
            ]
  }
  if (restaurant.value.id === 8) {
          return [
            '/images/Japan_food.jpg',
            '/images/Japan_food_1.jpg',
            '/images/Japan_food_2.jpg'
          ]
    }
  if (restaurant.value.id === 9) {
          return [
            '/images/xibei_noodles.jpg',
            '/images/xibei_noodles_1.jpg',
            '/images/xibei_noodles_2.jpg'
          ]
  }
  if (restaurant.value.id === 10) {
              return [
                '/images/beijing_duck.jpg',
                '/images/beijing_duck_1.jpg',
                '/images/beijing_duck_2.jpg'
              ]
    }
  if (restaurant.value.id === 11) {
          return [
            '/images/xiangwei_people.jpg',
            '/images/xiangwei_people_1.jpg',
            '/images/xiangwei_people_2.jpg'
          ]
    }
  if (restaurant.value.id === 12) {
            return [
              '/images/hangzhou_food.jpg',
              '/images/hangzhou_food_1.jpg',
              '/images/hangzhou_food_2.jpg'
            ]
  }
  if (restaurant.value.id === 13) {
          return [
            '/images/dumpling.jpg',
            '/images/dumpling_1.jpg',
            '/images/dumpling_2.jpg'
          ]
    }
  if (restaurant.value.id === 14) {
        return [
          '/images/xinjiang_chicken.jpg',
          '/images/xinjiang_chicken_1.jpg',
          '/images/xinjiang_chicken_2.jpg'
        ]
    }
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
    } else {
      await axios.post(`/favorites/${restaurantId.value}`)
      isFavorited.value = true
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
    }
  } catch (error) {
    ElMessage.error('评论失败，请重试')
  } finally {
    submitting.value = false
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
  object-fit: contain;   /* 改为 contain，图片完整显示 */
  background-color: #f5f0eb; /* 留白区域填充浅色背景 */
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