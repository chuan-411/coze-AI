<template>
  <div class="profile-page">
    <div class="profile-card">
      <!-- ===== 头像区域 ===== -->
      <div class="avatar-section">
        <div class="avatar-wrapper" @click="triggerUpload">
          <img v-if="user?.avatar" :src="getAvatarUrl(user.avatar)" alt="头像" />
          <span v-else class="avatar-text">{{ user?.username?.charAt(0)?.toUpperCase() || '?' }}</span>
          <div class="avatar-overlay">📷 更换</div>
        </div>
        <input type="file" ref="fileInput" accept="image/*" style="display:none" @change="uploadAvatar" />
        <h2>{{ user?.username }}</h2>
        <p>{{ user?.email }}</p>
      </div>

      <!-- ===== 个人信息设置 ===== -->
      <div class="info-section">
        <div class="info-item">
          <label>偏好城市</label>
          <select v-model="form.preferCity">
            <option value="">请选择</option>
            <option v-for="city in cities" :key="city" :value="city">{{ city }}</option>
          </select>
        </div>
        <div class="info-item">
          <label>偏好菜系</label>
          <select v-model="form.preferCuisine">
            <option value="">请选择</option>
            <option v-for="cuisine in cuisines" :key="cuisine" :value="cuisine">{{ cuisine }}</option>
          </select>
        </div>
        <button class="save-btn" @click="saveProfile">保存设置</button>
      </div>

      <!-- ===== Tab 切换 ===== -->
      <div class="tabs">
        <button :class="['tab-btn', { active: activeTab === 'favorites' }]" @click="switchTab('favorites')">
          ❤️ 我的收藏 ({{ favorites.length }})
        </button>
        <button :class="['tab-btn', { active: activeTab === 'reviews' }]" @click="switchTab('reviews')">
          💬 我的评论 ({{ reviews.length }})
        </button>
      </div>

      <!-- ===== 收藏列表 ===== -->
      <div v-if="activeTab === 'favorites'" class="favorites-list">
        <div v-if="loadingFavorites" class="loading-text">加载中...</div>
        <div v-else-if="favorites.length === 0" class="empty">暂无收藏，去首页挑选喜欢的餐厅吧 🍽️</div>
        <div v-else v-for="item in favorites" :key="item.id" class="favorite-item">
          <div class="fav-info" @click="goToRestaurant(item.id)">
            <span class="fav-name">{{ item.name }}</span>
            <div class="fav-tags">
              <span class="tag">{{ item.city }}</span>
              <span class="tag">{{ item.cuisine }}</span>
              <span class="price">¥{{ item.avgPrice }}</span>
            </div>
          </div>
          <button class="remove-btn" @click="removeFavorite(item.id)">✕</button>
        </div>
      </div>

      <!-- ===== 评论列表 ===== -->
      <div v-if="activeTab === 'reviews'" class="reviews-list">
        <div v-if="loadingReviews" class="loading-text">加载中...</div>
        <div v-else-if="reviews.length === 0" class="empty">暂无评论，去餐厅发表你的看法吧 💬</div>
        <div v-else v-for="item in reviews" :key="item.id" class="review-item">
          <div class="review-header">
            <span class="review-restaurant">{{ item.restaurantName || '餐厅' }}</span>
            <span class="rating">⭐ {{ item.rating }}</span>
          </div>
          <p class="review-comment">{{ item.comment || '（无文字评论）' }}</p>
          <div class="review-footer">
            <span class="review-time">{{ formatTime(item.createTime) }}</span>
            <button class="delete-btn" @click="deleteReview(item.id)">删除</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../utils/request'

const router = useRouter()
const user = ref(null)
const activeTab = ref('favorites')
const favorites = ref([])
const reviews = ref([])
const loadingFavorites = ref(false)
const loadingReviews = ref(false)
const fileInput = ref(null)

const cities = ['北京', '上海', '广州', '深圳', '天津', '成都', '杭州', '长沙', '西安', '哈尔滨', '乌鲁木齐']
const cuisines = ['北京菜', '火锅', '川菜', '粤菜', '西北菜', '日料', '湘菜', '浙菜', '东北菜']

const form = reactive({
  preferCity: '',
  preferCuisine: ''
})

// ===== 加载用户信息 =====
const loadProfile = async () => {
  try {
    const res = await axios.get('/user/profile')
    if (res.data.code === 200) {
      user.value = res.data.data
      form.preferCity = user.value.preferCity || ''
      form.preferCuisine = user.value.preferCuisine || ''
    }
  } catch (error) {
    console.error('加载用户信息失败', error)
  }
}

// ===== 保存用户信息 =====
const saveProfile = async () => {
  try {
    const res = await axios.put('/user/profile', form)
    if (res.data.code === 200) {
      alert('保存成功')
      loadProfile()
    }
  } catch (error) {
    alert('保存失败')
  }
}

// ===== 头像上传 =====
const triggerUpload = () => {
  fileInput.value?.click()
}

const uploadAvatar = async (event) => {
  const file = event.target.files[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    alert('请选择图片文件')
    return
  }
  const formData = new FormData()
  formData.append('file', file)
  try {
    const res = await axios.post('/user/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 200) {
      user.value.avatar = res.data.data
      alert('头像上传成功')
    }
  } catch (error) {
    alert('上传失败')
  }
  event.target.value = ''
}

// ===== 加载收藏 =====
const loadFavorites = async () => {
  loadingFavorites.value = true
  try {
    const res = await axios.get('/favorites/list')
    if (res.data.code === 200) {
      favorites.value = res.data.data.records || []
    }
  } catch (error) {
    console.error('加载收藏失败', error)
  } finally {
    loadingFavorites.value = false
  }
}

// ===== 加载评论 =====
const loadReviews = async () => {
  loadingReviews.value = true
  try {
    const res = await axios.get('/user/reviews')
    if (res.data.code === 200) {
      reviews.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载评论失败', error)
  } finally {
    loadingReviews.value = false
  }
}

// ===== 取消收藏 =====
const removeFavorite = async (restaurantId) => {
  if (!confirm('确定取消收藏？')) return
  try {
    const res = await axios.delete(`/favorites/${restaurantId}`)
    if (res.data.code === 200) {
      loadFavorites()
    }
  } catch (error) {
    alert('操作失败')
  }
}

// ===== 删除评论 =====
const deleteReview = async (reviewId) => {
  if (!confirm('确定删除评论？')) return
  try {
    const res = await axios.delete(`/reviews/${reviewId}`)
    if (res.data.code === 200) {
      loadReviews()
    }
  } catch (error) {
    alert('删除失败')
  }
}

// ===== 跳转到餐厅详情 =====
const goToRestaurant = (id) => {
  router.push(`/restaurant/${id}`)
}

// ===== 切换 Tab =====
const switchTab = (tab) => {
  activeTab.value = tab
  if (tab === 'favorites') loadFavorites()
  if (tab === 'reviews') loadReviews()
}

// ===== 格式化时间 =====
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', { hour12: false })
}
// ===== 获取头像完整URL =====
const getAvatarUrl = (path) => {
  if (!path) return ''
  if (path.startsWith('http')) return path
  return `http://localhost:8081${path}`
}

// ===== 初始化 =====
onMounted(() => {
  loadProfile()
  loadFavorites()
})
</script>

<style scoped>
.profile-page {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
}
.profile-card {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}

/* ===== 头像 ===== */
.avatar-section {
  text-align: center;
  padding: 20px 0;
  border-bottom: 1px solid #f0ebe6;
}
.avatar-wrapper {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: #e67e22;
  margin: 0 auto 12px;
  position: relative;
  cursor: pointer;
  overflow: hidden;
}
.avatar-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 40px;
  color: white;
  font-weight: 700;
}
.avatar-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: rgba(0,0,0,0.5);
  color: white;
  font-size: 12px;
  padding: 4px 0;
  opacity: 0;
  transition: opacity 0.2s;
}
.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}
.avatar-section h2 {
  margin: 0 0 4px;
  font-size: 20px;
}
.avatar-section p {
  color: #888;
  margin: 0;
}

/* ===== 信息设置 ===== */
.info-section {
  padding: 20px 0;
  border-bottom: 1px solid #f0ebe6;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
}
.info-item label {
  width: 80px;
  font-weight: 500;
  color: #555;
}
.info-item select {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 14px;
}
.save-btn {
  padding: 8px 24px;
  background: #e67e22;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}
.save-btn:hover {
  background: #d35400;
}

/* ===== Tabs ===== */
.tabs {
  display: flex;
  gap: 8px;
  padding: 16px 0;
}
.tab-btn {
  padding: 8px 20px;
  border: none;
  border-radius: 20px;
  background: #f0ebe6;
  cursor: pointer;
  font-size: 14px;
  transition: 0.2s;
}
.tab-btn.active {
  background: #e67e22;
  color: white;
}
.tab-btn:hover {
  background: #e8ddd2;
}
.tab-btn.active:hover {
  background: #d35400;
}

/* ===== 收藏列表 ===== */
.favorites-list, .reviews-list {
  max-height: 400px;
  overflow-y: auto;
}
.favorite-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid #f5f0eb;
}
.fav-info {
  flex: 1;
  cursor: pointer;
}
.fav-name {
  font-weight: 600;
  color: #2c3e50;
}
.fav-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 4px;
}
.fav-tags .tag {
  background: #f0ebe6;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  color: #666;
}
.fav-tags .price {
  font-weight: 700;
  color: #e67e22;
  font-size: 13px;
}
.remove-btn {
  background: none;
  border: none;
  color: #e74c3c;
  cursor: pointer;
  font-size: 18px;
  padding: 0 8px;
}
.remove-btn:hover {
  color: #c0392b;
}

/* ===== 评论列表 ===== */
.review-item {
  padding: 14px 0;
  border-bottom: 1px solid #f5f0eb;
}
.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.review-restaurant {
  font-weight: 600;
  color: #2c3e50;
}
.review-item .rating {
  color: #e67e22;
  font-weight: 600;
}
.review-comment {
  margin: 6px 0 8px;
  color: #555;
  line-height: 1.6;
}
.review-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.review-time {
  color: #999;
  font-size: 12px;
}
.delete-btn {
  background: #f0ebe6;
  border: none;
  padding: 4px 14px;
  border-radius: 4px;
  cursor: pointer;
  color: #e74c3c;
  font-size: 13px;
}
.delete-btn:hover {
  background: #fde8e8;
}

.loading-text {
  text-align: center;
  padding: 30px 0;
  color: #999;
}
.empty {
  text-align: center;
  padding: 40px 0;
  color: #999;
  font-size: 15px;
}
</style>