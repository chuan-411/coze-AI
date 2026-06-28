<template>
  <div class="notice-detail">
    <el-button class="back-btn" text @click="goBack">
      <el-icon><ArrowLeft /></el-icon> 返回
    </el-button>
    <el-card v-if="notice" class="detail-card">
      <h1>{{ notice.title }}</h1>
      <div class="meta">
        <span class="time">📅 {{ formatTime(notice.createTime) }}</span>
        <el-tag :type="notice.status === 1 ? 'success' : 'info'" size="small">
          {{ notice.status === 1 ? '已发布' : '草稿' }}
        </el-tag>
      </div>
      <div class="content" v-html="notice.content"></div>
    </el-card>
    <el-empty v-else description="公告不存在" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from '@/utils/request'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const notice = ref(null)

const loadNotice = async () => {
  try {
    const id = route.params.id
    const res = await axios.get(`/notices/${id}`)
    if (res.data.code === 200) {
      notice.value = res.data.data
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    ElMessage.error('加载公告失败')
  }
}

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN', { hour12: false })
}

const goBack = () => {
  router.go(-1)
}

onMounted(loadNotice)
</script>

<style scoped>
.notice-detail { max-width: 800px; margin: 0 auto; padding: 20px; }
.back-btn { padding: 0 0 16px 0; font-size: 15px; color: #e67e22; }
.detail-card { padding: 24px; }
.detail-card h1 { margin: 0 0 12px 0; font-size: 24px; color: #2c3e50; }
.meta { display: flex; gap: 16px; align-items: center; margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid #f0ebe6; }
.meta .time { color: #999; font-size: 14px; }
.content { line-height: 1.8; color: #333; font-size: 15px; white-space: pre-wrap; }
</style>