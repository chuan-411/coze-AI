<template>
  <div class="notice-list">
    <h2>📢 全部公告</h2>
    <el-table :data="notices" border style="width:100%" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="title" label="标题" min-width="200">
        <template #default="{row}">
          <span class="title-link" @click="goToDetail(row.id)">{{ row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="发布时间" width="180">
        <template #default="{row}">
          {{ formatTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button size="small" @click="goToDetail(row.id)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && notices.length === 0" description="暂无公告" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from '@/utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const notices = ref([])
const loading = ref(false)

const loadNotices = async () => {
  loading.value = true
  try {
    const res = await axios.get('/notices/public')
    if (res.data.code === 200) {
      notices.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    ElMessage.error('加载公告列表失败')
  } finally {
    loading.value = false
  }
}

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN', { hour12: false })
}

const goToDetail = (id) => {
  router.push(`/notice/${id}`)
}

onMounted(loadNotices)
</script>

<style scoped>
.notice-list { max-width: 1000px; margin: 0 auto; padding: 20px; }
.title-link { color: #409EFF; cursor: pointer; }
.title-link:hover { text-decoration: underline; }
</style>