<!--
  ================================================================
  公告列表页面
  功能：展示平台上所有已发布的公告列表，供用户浏览。
  数据来源：后端 /api/notices/public 接口（返回所有已发布的公告）
  交互：
    - 点击公告标题或“查看详情”按钮跳转到公告详情页（/notice/{id}）
    - 表格展示公告的 ID、标题、状态、发布时间
  权限：无需登录即可访问（公开接口）
  ================================================================
-->
<template>
  <div class="notice-list">
    <!-- 页面标题 -->
    <h2>📢 全部公告</h2>

    <!-- 公告列表表格 -->
    <el-table :data="notices" border style="width:100%" v-loading="loading">
      <!-- 公告 ID -->
      <el-table-column prop="id" label="ID" width="80" />
      <!-- 公告标题：点击可跳转到详情 -->
      <el-table-column prop="title" label="标题" min-width="200">
        <template #default="{row}">
          <span class="title-link" @click="goToDetail(row.id)">{{ row.title }}</span>
        </template>
      </el-table-column>
      <!-- 公告状态：已发布 / 草稿 -->
      <el-table-column label="状态" width="100">
        <template #default="{row}">
          <!-- status 为 1 表示已发布，0 表示草稿 -->
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- 发布时间（格式化显示） -->
      <el-table-column prop="createTime" label="发布时间" width="180">
        <template #default="{row}">
          {{ formatTime(row.createTime) }}
        </template>
      </el-table-column>
      <!-- 操作列：查看详情按钮 -->
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button size="small" @click="goToDetail(row.id)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 空状态：当公告列表为空时显示 -->
    <el-empty v-if="!loading && notices.length === 0" description="暂无公告" />
  </div>
</template>

<script setup>
/**
 * NoticeList 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 依赖：
 *   - vue-router：用于路由跳转
 *   - element-plus：UI 组件
 *   - axios：封装后的请求实例
 * 功能：
 *   1. 加载公告列表
 *   2. 跳转到公告详情
 *   3. 格式化时间
 */
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from '@/utils/request'
import { ElMessage } from 'element-plus'
// ============================================================
// 路由实例
// ============================================================
const router = useRouter()
// ============================================================
// 响应式状态
// ============================================================

/** 公告列表数据 */
const notices = ref([])

/** 加载状态（控制表格的 loading 遮罩） */
const loading = ref(false)
// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载公告列表
 * 调用后端 /api/notices/public 接口，仅返回已发布的公告（status = 1）
 */
const loadNotices = async () => {
  loading.value = true
  try {
    const res = await axios.get('notices/public')  // 注意：路径与后端 @RequestMapping("/api/notices") 对应
    if (res.data.code === 200) {
      notices.value = res.data.data?.records || []
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    ElMessage.error('加载公告列表失败')
  } finally {
    loading.value = false
  }
}
// ============================================================
// 工具函数
// ============================================================

/**
 * 格式化时间为本地日期时间字符串
 * @param {string} time - ISO 时间字符串
 * @returns {string} 格式化的日期时间
 */
const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN', { hour12: false })
}
// ============================================================
// 路由跳转函数
// ============================================================

/**
 * 跳转到公告详情页
 * @param {number} id - 公告 ID
 */
const goToDetail = (id) => {
  router.push(`/notice/${id}`)
}
// ============================================================
// 生命周期钩子：组件挂载时加载数据
// ============================================================
onMounted(loadNotices)
</script>

<style scoped>
/* 页面容器：居中、最大宽度限制、内边距 */
.notice-list { max-width: 1000px; margin: 0 auto; padding: 20px; }
/* 标题链接：蓝色、可点击、悬停加下划线 */
.title-link { color: #409EFF; cursor: pointer; }
.title-link:hover { text-decoration: underline; }
</style>