<template>
  <div class="reviews-page">
    <div class="page-header">
      <el-button @click="$router.go(-1)" class="back-btn">← 返回</el-button>
      <h2>我的评论</h2>
      <span class="total">共 {{ total }} 条</span>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="restaurantName" label="餐厅" min-width="180">
        <template #default="{ row }">
          <span class="restaurant-name" @click="goDetail(row.restaurantId)">{{ row.restaurantName || '未知餐厅' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="rating" label="评分" width="120">
        <template #default="{ row }">
          <el-rate v-model="row.rating" disabled size="small" />
        </template>
      </el-table-column>
      <el-table-column prop="comment" label="评论内容" min-width="200" />
      <el-table-column prop="createTime" label="评论时间" width="180">
        <template #default="{ row }">
          {{ formatTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" plain @click="deleteReview(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="loadData"
        @size-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '@/utils/request'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const formatTime = (time) => {
  if (!time) return ''
  const d = new Date(time)
  return d.toLocaleString('zh-CN', { hour12: false })
}

const loadData = async () => {
  loading.value = true
  try {
    // 注意：评论接口可能不支持分页，这里先获取全部然后前端分页
    // 如果后端支持分页，可以传入参数
    const res = await axios.get('/user/reviews')
    if (res.data.code === 200) {
      const all = res.data.data || []
      total.value = all.length
      // 前端分页
      const start = (pageNum.value - 1) * pageSize.value
      const end = start + pageSize.value
      list.value = all.slice(start, end)
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (e) {
    console.error('加载评论失败', e)
    ElMessage.error('加载失败，请重试')
  } finally {
    loading.value = false
  }
}

const deleteReview = async (reviewId) => {
  try {
    await ElMessageBox.confirm('确定删除该评论吗？', '提示', { type: 'warning' })
    await axios.delete(`/reviews/${reviewId}`)
    ElMessage.success('已删除')
    await loadData()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const goDetail = (restaurantId) => {
  if (restaurantId) {
    router.push(`/restaurant/${restaurantId}`)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.reviews-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}
.page-header h2 {
  margin: 0;
  font-size: 22px;
  color: #2c3e50;
}
.page-header .total {
  color: #999;
  font-size: 14px;
  margin-left: auto;
}
.back-btn {
  background: transparent;
  border: none;
  color: #666;
  cursor: pointer;
  font-size: 14px;
}
.back-btn:hover {
  color: #e67e22;
}
.restaurant-name {
  color: #2c3e50;
  cursor: pointer;
  font-weight: 600;
}
.restaurant-name:hover {
  color: #e67e22;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>