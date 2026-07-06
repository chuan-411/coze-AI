<!--
  ================================================================
  我的评论页面
  功能：展示当前登录用户发表的所有评论，支持分页查看、删除评论、
        点击餐厅名称跳转到对应餐厅详情页。
  数据来源：后端 /api/user/reviews 接口（返回用户的所有评论）
  交互：删除评论时弹出确认框，成功后刷新列表。
  ================================================================
-->
<template>
  <div class="reviews-page">
    <!-- ===== 页面头部 ===== -->
    <div class="page-header">
      <!-- 返回按钮：调用路由的 go(-1) 返回上一页 -->
      <el-button @click="$router.go(-1)" class="back-btn">← 返回</el-button>
      <h2>我的评论</h2>
      <!-- 评论总数显示 -->
      <span class="total">共 {{ total }} 条</span>
    </div>
    <!-- ===== 评论列表表格 ===== -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <!-- 餐厅列：点击餐厅名称跳转到详情 -->
      <el-table-column prop="restaurantName" label="餐厅" min-width="180">
        <template #default="{ row }">
          <span class="restaurant-name" @click="goDetail(row.restaurantId)">{{ row.restaurantName || '未知餐厅' }}</span>
        </template>
      </el-table-column>
      <!-- 评分列：使用 el-rate 展示只读评分 -->
      <el-table-column prop="rating" label="评分" width="120">
        <template #default="{ row }">
          <el-rate v-model="row.rating" disabled size="small" />
        </template>
      </el-table-column>
      <!-- 评论内容列 -->
      <el-table-column prop="comment" label="评论内容" min-width="200" />
      <!-- 评论时间列：通过格式化函数显示 -->
      <el-table-column prop="createTime" label="评论时间" width="180">
        <template #default="{ row }">
          {{ formatTime(row.createTime) }}
        </template>
      </el-table-column>
      <!-- 操作列：删除按钮（固定在右侧） -->
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" plain @click="deleteReview(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- ===== 分页组件 ===== -->
    <!-- 当前页码（双向绑定） -->
    <!-- 每页条数（双向绑定） -->
    <!-- 可选的每页条数 -->
    <!-- 总记录数 -->
    <!-- 布局 -->
    <!-- 页码变化时重新加载 -->
    <!-- 每页条数变化时重新加载 -->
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
 * Reviews 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 依赖：
 *   - vue-router：用于路由跳转
 *   - element-plus：UI 组件（ElMessage、ElMessageBox、ElRate 等）
 *   - axios：封装后的请求实例
 * 功能：
 *   1. 加载用户评论列表（从后端获取全部数据）
 *   2. 前端分页（slice 截取）
 *   3. 删除评论（调用后端删除接口）
 *   4. 跳转到餐厅详情页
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

/** 当前页显示的评论列表 */
const list = ref([])
/** 加载状态（控制表格的 loading 遮罩） */
const loading = ref(false)
/** 评论总条数 */
const total = ref(0)
/** 当前页码（从 1 开始） */
const pageNum = ref(1)
/** 每页显示条数（默认 10） */
const pageSize = ref(10)
// ============================================================
// 工具函数
// ============================================================

/**
 * 格式化时间为本地日期时间字符串（不含秒和时区）
 * @param {string} time - ISO 时间字符串或可解析的日期
 * @returns {string} 格式化的日期时间（如 "2026-07-04 14:30"）
 */
const formatTime = (time) => {
  if (!time) return ''
  const d = new Date(time)
  return d.toLocaleString('zh-CN', { hour12: false })
}
// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载评论数据（从后端获取全部数据，然后前端分页）
 * 注意：若评论数量很大，建议后端支持分页查询，
 *      当前实现仅适用于数据量较小的场景。
 */
const loadData = async () => {
  loading.value = true
  try {
    // 调用后端接口 /api/user/reviews（无需参数，返回用户所有评论）
    const res = await axios.get('/user/reviews')
    if (res.data.code === 200) {
      const all = res.data.data || []
      total.value = all.length
       // 前端分页：根据 pageNum 和 pageSize 截取数据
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
// ============================================================
// 操作函数
// ============================================================

/**
 * 删除评论
 * 1. 弹出确认框
 * 2. 调用后端删除接口（DELETE /api/reviews/{reviewId}）
 * 3. 成功后刷新列表
 *
 * @param {number} reviewId - 要删除的评论 ID
 */
const deleteReview = async (reviewId) => {
  try {
    // 使用 ElMessageBox.confirm 弹出确认对话框
    await ElMessageBox.confirm('确定删除该评论吗？', '提示', { type: 'warning' })
    // 执行删除请求
    await axios.delete(`/reviews/${reviewId}`)
    ElMessage.success('已删除')
    // 重新加载列表（刷新当前页）
    await loadData()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}
/**
 * 跳转到餐厅详情页
 * @param {number} restaurantId - 餐厅 ID
 */
const goDetail = (restaurantId) => {
  if (restaurantId) {
    router.push(`/restaurant/${restaurantId}`)
  }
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
.reviews-page {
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
  margin-left: auto;   /* 将总数推到右侧 */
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