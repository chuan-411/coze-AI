<template>
  <div class="detail-page">
    <div class="detail-card" v-if="restaurant">
      <button class="back-btn" @click="goBack">← 返回</button>

      <div class="restaurant-header">
        <h1>{{ restaurant.name }}</h1>
        <button class="favorite-btn" :class="{ favorited: isFavorited }" @click="toggleFavorite">
          {{ isFavorited ? '❤️ 已收藏' : '🤍 收藏' }}
        </button>
      </div>

      <div class="restaurant-info">
        <div class="info-grid">
          <div class="info-item"><span class="label">📍 地址</span><span>{{ restaurant.address }}</span></div>
          <div class="info-item"><span class="label">🏙️ 城市</span><span>{{ restaurant.city }}</span></div>
          <div class="info-item"><span class="label">🍽️ 菜系</span><span>{{ restaurant.cuisine || '暂无' }}</span></div>
          <div class="info-item"><span class="label">💰 人均消费</span><span>¥{{ restaurant.avgPrice || 0 }}</span></div>
          <div class="info-item"><span class="label">⭐ 评分</span><span>{{ restaurant.rating || '暂无' }}</span></div>
          <div class="info-item"><span class="label">📝 简介</span><span>{{ restaurant.description || '暂无简介' }}</span></div>
        </div>
      </div>

      <div class="review-section">
        <h3>💬 用户评论 ({{ reviews.length }})</h3>

        <div class="review-form">
          <div class="rating-select">
            <span>评分：</span>
            <span v-for="star in 5" :key="star" class="star" :class="{ active: star <= newRating }" @click="newRating = star">
              {{ star <= newRating ? '⭐' : '☆' }}
            </span>
          </div>
          <textarea v-model="newComment" placeholder="分享你的用餐体验..." rows="3"></textarea>
          <button class="submit-review-btn" @click="submitReview" :disabled="submitting">
            {{ submitting ? '提交中...' : '发表评论' }}
          </button>
        </div>

        <div class="reviews-list">
          <div v-if="reviews.length === 0" class="empty">暂无评论，快来发表第一条吧！</div>
          <div v-for="item in reviews" :key="item.id" class="review-item">
            <div class="review-header">
              <span class="review-user">{{ item.username || '匿名用户' }}</span>
              <span class="review-rating">⭐ {{ item.rating }}</span>
            </div>
            <p class="review-comment">{{ item.comment || '（无文字评论）' }}</p>
            <span class="review-time">{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div v-else class="loading">加载中...</div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from '../utils/request'

const router = useRouter()
const route = useRoute()
const restaurantId = ref(route.params.id)

const restaurant = ref(null)
const reviews = ref([])
const isFavorited = ref(false)
const newRating = ref(0)
const newComment = ref('')
const submitting = ref(false)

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
    alert('操作失败，请重试')
  }
}

const submitReview = async () => {
  if (newRating.value === 0) {
    alert('请选择评分')
    return
  }
  submitting.value = true
  try {
    const res = await axios.post('/reviews', null, {
      params: {
        restaurantId: restaurantId.value,
        rating: newRating.value,
        comment: newComment.value
      }
    })
    if (res.data.code === 200) {
      alert('评论成功！')
      newRating.value = 0
      newComment.value = ''
      loadReviews()
    }
  } catch (error) {
    alert('评论失败，请重试')
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  router.go(-1)
}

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
.back-btn {
  background: none;
  border: none;
  color: #e67e22;
  font-size: 15px;
  cursor: pointer;
  padding: 0 0 16px 0;
}
.back-btn:hover {
  color: #d35400;
}
.restaurant-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.restaurant-header h1 {
  margin: 0;
  font-size: 28px;
  color: #2c3e50;
}
.favorite-btn {
  padding: 8px 20px;
  border: 2px solid #e67e22;
  border-radius: 20px;
  background: transparent;
  color: #e67e22;
  cursor: pointer;
  font-size: 14px;
  transition: 0.2s;
}
.favorite-btn:hover {
  background: #fef3e8;
}
.favorite-btn.favorited {
  background: #e67e22;
  color: white;
}
.favorite-btn.favorited:hover {
  background: #d35400;
}
.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  background: #faf6f0;
  padding: 16px;
  border-radius: 12px;
}
.info-item {
  display: flex;
  flex-direction: column;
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
.review-section {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f0ebe6;
}
.review-section h3 {
  margin: 0 0 16px 0;
  color: #2c3e50;
}
.review-form {
  background: #faf6f0;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 20px;
}
.rating-select {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 10px;
}
.rating-select span:first-child {
  color: #555;
  margin-right: 8px;
}
.star {
  font-size: 24px;
  cursor: pointer;
  transition: 0.2s;
  color: #ddd;
}
.star.active {
  color: #f39c12;
}
.star:hover {
  transform: scale(1.2);
}
.review-form textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
}
.submit-review-btn {
  margin-top: 10px;
  padding: 8px 24px;
  background: #e67e22;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.submit-review-btn:disabled {
  background: #ccc;
}
.reviews-list {
  max-height: 400px;
  overflow-y: auto;
}
.review-item {
  padding: 14px 0;
  border-bottom: 1px solid #f5f0eb;
}
.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.review-user {
  font-weight: 600;
  color: #2c3e50;
}
.review-rating {
  color: #e67e22;
}
.review-comment {
  margin: 4px 0 6px;
  color: #555;
  line-height: 1.6;
}
.review-time {
  color: #999;
  font-size: 12px;
}
.loading {
  text-align: center;
  padding: 60px 0;
  color: #999;
}
.empty {
  text-align: center;
  padding: 30px 0;
  color: #999;
}
</style>