<template>
  <div class="profile-page">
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
        <el-form-item label="偏好城市">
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
            <el-button type="text" size="small" @click="deleteReview(item.id)">删除</el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import axios from '../utils/request'

const router = useRouter()
const token = computed(() => localStorage.getItem('token'))

const user = ref(null)
const activeTab = ref('favorites')
const favorites = ref([])
const reviews = ref([])
const loadingFavorites = ref(false)
const loadingReviews = ref(false)

const cities = ['北京','上海','广州','深圳','天津','成都','杭州','长沙','西安','哈尔滨','乌鲁木齐']
const cuisines = ['北京菜','火锅','川菜','粤菜','西北菜','日料','湘菜','浙菜','东北菜']

const form = reactive({ preferCity: '', preferCuisine: '' })

// 加载用户信息
const loadProfile = async () => {
  try {
    const res = await axios.get('/user/profile')
    if (res.data.code === 200) {
      user.value = res.data.data
      form.preferCity = user.value.preferCity || ''
      form.preferCuisine = user.value.preferCuisine || ''
    }
  } catch {
    ElMessage.error('加载用户信息失败')
  }
}

// 保存
const saveProfile = async () => {
  try {
    await axios.put('/user/profile', form)
    ElMessage.success('保存成功')
    loadProfile()
  } catch {
    ElMessage.error('保存失败')
  }
}

// 头像上传
const handleAvatarSuccess = (res) => {
  if (res.code === 200) {
    user.value.avatar = res.data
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
  return path.startsWith('http') ? path : `http://localhost:8081${path}`
}

// 加载收藏/评论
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
}
const formatTime = (time) => time ? new Date(time).toLocaleString('zh-CN', { hour12: false }) : ''

onMounted(() => {
  loadProfile()
  loadFavorites()
})
</script>

<style scoped>
.profile-page { padding: 20px; max-width: 800px; margin: 0 auto; }
.profile-card { padding: 24px; }
.avatar-section { text-align: center; margin-bottom: 20px; }
.avatar-uploader .el-upload {
  border: 2px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  width: 100px;
  height: 100px;
  line-height: 100px;
  text-align: center;
  margin: 0 auto 12px;
  overflow: hidden;
}
.avatar-uploader .avatar { width: 100px; height: 100px; border-radius: 50%; object-fit: cover; }
.avatar-uploader-icon { font-size: 28px; color: #8c939d; }
.info-form { max-width: 400px; margin: 0 auto 16px; }
.favorite-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}
.fav-info { flex:1; cursor:pointer; }
.fav-name { font-weight: 600; }
.fav-tags { display: flex; gap: 6px; margin-top: 4px; flex-wrap: wrap; }
.fav-tags .price { font-weight: 700; color: #e67e22; }
.review-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.review-header { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.review-restaurant { font-weight: 600; }
.review-time { color: #999; font-size: 12px; margin-left: auto; }
.review-comment { margin: 6px 0; color: #555; }
.empty { text-align: center; color: #999; padding: 30px 0; }
</style>