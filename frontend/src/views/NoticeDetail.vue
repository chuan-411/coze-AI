<!--
  ================================================================
  公告详情页
  功能：展示单条公告的完整内容，包括标题、发布时间、状态和正文。
  数据来源：后端 /api/notices/{id} 接口
  路由参数：从 URL 中获取公告 ID（如 /notice/1）
  交互：
    - 点击返回按钮回到上一页（浏览器历史回退）
    - 公告内容支持 HTML 渲染（使用 v-html）
  权限：公开访问，无需登录（公告详情为公开信息）
  ================================================================
-->
<template>
  <div class="notice-detail">
    <!-- 返回按钮：使用图标 + 文字，点击后返回上一页 -->
    <el-button class="back-btn" text @click="goBack">
      <el-icon><ArrowLeft /></el-icon> 返回
    </el-button>
    <!-- 公告详情卡片：仅当 notice 数据存在时显示 -->
    <el-card v-if="notice" class="detail-card">
      <!-- 公告标题 -->
      <h1>{{ notice.title }}</h1>
      <!-- 元信息区域：发布时间 + 状态标签 -->
      <div class="meta">
        <span class="time">📅 {{ formatTime(notice.createTime) }}</span>
        <el-tag :type="notice.status === 1 ? 'success' : 'info'" size="small">
          {{ notice.status === 1 ? '已发布' : '草稿' }}
        </el-tag>
      </div>
      <!-- 公告正文：使用 v-html 渲染 HTML 内容（如换行、加粗等） -->
      <div class="content" v-html="notice.content"></div>
    </el-card>
    <!-- 公告不存在时的空状态 -->
    <el-empty v-else description="公告不存在" />
  </div>
</template>

<script setup>
/**
 * NoticeDetail 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 依赖：
 *   - vue-router：获取路由参数（id）和返回上一页
 *   - element-plus：UI 组件
 *   - axios：封装后的请求实例
 * 功能：
 *   1. 从 URL 获取公告 ID
 *   2. 调用后端接口获取公告详情
 *   3. 格式化时间
 *   4. 返回上一页
 */
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from '@/utils/request'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
// ============================================================
// 路由实例
// ============================================================
const router = useRouter()
const route = useRoute()
// ============================================================
// 响应式状态
// ============================================================

/** 公告详情数据（初始为 null） */

const notice = ref(null)
// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载公告详情
 * 从路由参数中获取公告 ID，调用后端接口获取数据
 */
const loadNotice = async () => {
  try {
    // route.params.id 对应路由路径中的 /notice/:id
    const id = route.params.id
    // 请求后端 /api/notices/{id} 接口
    const res = await axios.get(`notices/${id}`)
    if (res.data.code === 200) {
      notice.value = res.data.data
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    ElMessage.error('加载公告失败')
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
// 导航函数
// ============================================================

/**
 * 返回上一页（使用浏览器历史记录）
 */
const goBack = () => {
  router.go(-1)
}
// ============================================================
// 生命周期钩子：组件挂载时加载数据
// ============================================================
onMounted(loadNotice)
</script>

<style scoped>
/* 页面容器：居中、最大宽度限制、内边距 */
.notice-detail { max-width: 800px; margin: 0 auto; padding: 20px; }
/* 返回按钮：透明背景，橙色文字 */
.back-btn { padding: 0 0 16px 0; font-size: 15px; color: #e67e22; }
/* 详情卡片内边距 */
.detail-card { padding: 24px; }
/* 标题样式 */
.detail-card h1 { margin: 0 0 12px 0; font-size: 24px; color: #2c3e50; }
/* 元信息区域：flex 布局，带下分割线 */
.meta { display: flex; gap: 16px; align-items: center; margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid #f0ebe6; }
.meta .time { color: #999; font-size: 14px; }
/* 正文内容：行高、颜色、字体大小，保留换行和空格 */
.content { line-height: 1.8; color: #333; font-size: 15px; white-space: pre-wrap; }
</style>