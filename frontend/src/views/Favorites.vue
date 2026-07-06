<!--
  ================================================================
  我的收藏页面（Favorites.vue）
  功能：展示当前用户收藏的餐厅列表，支持分页查看、取消收藏、
        点击餐厅名称跳转到对应餐厅详情页。
  数据来源：后端 /api/favorites/list 接口（支持分页）
  交互：取消收藏时弹出确认框，成功后刷新列表。
  注意：分页由后端支持，前端传递 pageNum 和 pageSize 参数。
  ================================================================
-->
<template>
  <div class="favorites-page">
    <!-- ===== 页面头部 ===== -->
    <div class="page-header">
      <!-- 返回按钮：调用路由的 go(-1) 返回上一页 -->
      <el-button @click="$router.go(-1)" class="back-btn">← 返回</el-button>
      <h2>我的收藏</h2>
      <!-- 收藏总数显示 -->
      <span class="total">共 {{ total }} 家</span>
    </div>
    <!-- ===== 收藏列表表格 ===== -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <!-- 餐厅名称列：点击可跳转到详情 -->
      <el-table-column prop="name" label="餐厅名称" min-width="180">
        <template #default="{ row }">
          <span class="restaurant-name" @click="goDetail(row.id)">{{ row.name }}</span>
        </template>
      </el-table-column>
      <!-- 城市 -->
      <el-table-column prop="city" label="城市" width="120" />
      <!-- 菜系 -->
      <el-table-column prop="cuisine" label="菜系" width="120" />
      <!-- 人均消费 -->
      <el-table-column prop="avgPrice" label="人均消费" width="120">
        <template #default="{ row }">¥{{ row.avgPrice }}</template>
      </el-table-column>
      <!-- 操作列：取消收藏按钮（固定在右侧） -->
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" plain @click="removeFavorite(row.id)">取消收藏</el-button>
        </template>
      </el-table-column>
    </el-table>
   <!-- ===== 分页组件 ===== -->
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
/**
 * Favorites 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 依赖：
 *   - vue-router：用于路由跳转
 *   - element-plus：UI 组件（ElMessage、ElMessageBox 等）
 *   - axios：封装后的请求实例
 * 功能：
 *   1. 加载用户收藏列表（支持分页）
 *   2. 取消收藏（调用后端删除接口）
 *   3. 跳转到餐厅详情页
 */

import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '@/utils/request'
// ============================================================
// 路由实例
// ============================================================
const router = useRouter()
// ============================================================
// 响应式状态
// ============================================================

/** 当前页显示的收藏列表（餐厅对象数组） */
const list = ref([])
/** 加载状态（控制表格的 loading 遮罩） */
const loading = ref(false)

/** 收藏总条数 */
const total = ref(0)
/** 当前页码（从 1 开始） */
const pageNum = ref(1)
/** 每页显示条数（默认 10） */
const pageSize = ref(10)
// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载收藏列表（支持分页）
 * 调用后端 /api/favorites/list 接口，传递 pageNum 和 pageSize 参数
 * 后端返回分页对象（包含 records 和 total）
 */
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
// ============================================================
// 操作函数
// ============================================================

/**
 * 取消收藏
 * 1. 弹出确认框
 * 2. 调用后端删除接口（DELETE /api/favorites/{restaurantId}）
 * 3. 成功后刷新当前页列表
 *
 * @param {number} restaurantId - 要取消收藏的餐厅 ID
 */
const removeFavorite = async (restaurantId) => {
  try {
    // 使用 ElMessageBox.confirm 弹出确认对话框
    await ElMessageBox.confirm('确定取消收藏该餐厅吗？', '提示', {
      type: 'warning'
    })
    // 执行删除请求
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
/**
 * 跳转到餐厅详情页
 * @param {number} id - 餐厅 ID
 */
const goDetail = (id) => {
  router.push(`/restaurant/${id}`)
}
// ============================================================
// 生命周期钩子：组件挂载时加载数据
// ============================================================
onMounted(() => {
  loadData()
})
</script>

<style scoped>
/* 页面整体容器：居中、最大宽度限制、内边距 */
.favorites-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}
/* 页面头部：flex 布局，居中对齐 */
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
/* 返回按钮样式：透明背景，无边框，悬停变色 */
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
/* 餐厅名称：可点击，悬停变色 */
.restaurant-name {
  color: #2c3e50;
  cursor: pointer;
  font-weight: 600;
}
.restaurant-name:hover {
  color: #e67e22;
}
/* 分页容器：右对齐，上边距 */
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>