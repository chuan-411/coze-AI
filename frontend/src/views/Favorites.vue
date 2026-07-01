<template>
  <div class="favorites-page">
    <div class="page-header">
      <el-button @click="$router.go(-1)" class="back-btn">← 返回</el-button>
      <h2>我的收藏</h2>
      <span class="total">共 {{ total }} 家</span>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="name" label="餐厅名称" min-width="180">
        <template #default="{ row }">
          <span class="restaurant-name" @click="goDetail(row.id)">{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="city" label="城市" width="120" />
      <el-table-column prop="cuisine" label="菜系" width="120" />
      <el-table-column prop="avgPrice" label="人均消费" width="120">
        <template #default="{ row }">¥{{ row.avgPrice }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" plain @click="removeFavorite(row.id)">取消收藏</el-button>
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

const loadData = async () => {
  loading.value = true
  try {
    const res = await axios.get('/favorites/list', {
      params: { pageNum: pageNum.value, pageSize: pageSize.value }
    })
    if (res.data.code === 200) {
      list.value = res.data.data.records || []
      total.value = res.data.data.total || 0
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (e) {
    console.error('加载收藏失败', e)
    ElMessage.error('加载失败，请重试')
  } finally {
    loading.value = false
  }
}

const removeFavorite = async (restaurantId) => {
  try {
    await ElMessageBox.confirm('确定取消收藏该餐厅吗？', '提示', {
      type: 'warning'
    })
    await axios.delete(`/favorites/${restaurantId}`)
    ElMessage.success('已取消收藏')
    // 重新加载当前页
    await loadData()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

const goDetail = (id) => {
  router.push(`/restaurant/${id}`)
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.favorites-page {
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