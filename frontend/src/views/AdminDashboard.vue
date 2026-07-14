<!--
  ================================================================
  管理员后台组件（AdminDashboard.vue）
  功能：
    1. 顶部展示全平台统计概览（用户、餐厅、订单、评论总数）
    2. 使用 Element Plus Tabs 切换管理模块：
       - 用户管理：展示用户列表，支持审核（通过/拒绝）、角色变更、删除用户（自我保护）
       - 餐厅管理：展示餐厅列表，支持添加、编辑、删除餐厅，提取并显示关键词标签
       - 订单管理：以卡片形式展示订单详情，支持状态修改和删除
       - 评论管理：展示评论列表，支持删除评论
       - 公告管理：展示公告列表，支持发布、编辑、删除公告
       - 反馈管理：展示用户建议/反馈，支持状态变更和回复
    3. 通用弹窗用于添加/编辑各类资源，及回复反馈
  权限：仅管理员角色（manager）可访问
  数据来源：后端 /api/admin/* 接口，配合前端 Axios 请求
  ================================================================
-->
<template>
  <div class="admin-dashboard">
    <h2>🔐 管理员后台</h2>

    <!-- ===== 统计概览卡片 ===== -->
    <el-row :gutter="16" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <span class="stat-num">{{ stats.users }}</span>
            <span class="stat-label">总用户</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <span class="stat-num">{{ stats.restaurants }}</span>
            <span class="stat-label">总餐厅</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <span class="stat-num">{{ stats.orders }}</span>
            <span class="stat-label">总订单</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <span class="stat-num">{{ stats.reviews }}</span>
            <span class="stat-label">总评论</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <!-- ===== 主标签页区域 ===== -->
    <el-tabs v-model="activeTab">
      <!-- ===== 用户管理标签页 ===== -->
      <el-tab-pane label="用户管理" name="users">
        <div class="tab-header">
          <el-button type="primary" size="small" @click="openAddUser"
            >添加用户</el-button
          >
        </div>
        <el-table :data="users" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="email" label="邮箱" />
          <el-table-column prop="role" label="角色" width="120">
            <template #default="{ row }">
              <!-- 角色标签：管理员红色，企业用户橙色，普通用户灰色 -->
              <el-tag
                :type="
                  row.role === 'manager'
                    ? 'danger'
                    : row.role === 'boss'
                      ? 'warning'
                      : 'info'
                "
              >
                {{
                  row.role === "manager"
                    ? "管理员"
                    : row.role === "boss"
                      ? "企业用户"
                      : "普通用户"
                }}
              </el-tag>
            </template>
          </el-table-column>
          <!-- 审核状态列 -->
          <el-table-column label="审核状态" width="120">
            <template #default="{ row }">
              <el-tag
                :type="
                  row.auditStatus === 'approved'
                    ? 'success'
                    : row.auditStatus === 'rejected'
                      ? 'danger'
                      : 'warning'
                "
              >
                {{
                  row.auditStatus === "approved"
                    ? "已通过"
                    : row.auditStatus === "rejected"
                      ? "已拒绝"
                      : "待审核"
                }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="250">
            <template #default="{ row }">
            <!-- 审核操作：仅当状态为 pending 时显示通过/拒绝按钮 -->
              <template v-if="row.auditStatus === 'pending'">
                <el-button type="success" size="small" @click="auditUser(row, 'approved')">通过</el-button>
                <el-button type="danger" size="small" @click="auditUser(row, 'rejected')" >拒绝</el-button>
              </template>
              <!-- 角色下拉框：禁用当前管理员修改自己的角色（自我降级保护） -->
              <el-select
                v-model="userRoles[row.id]"
                size="small"
                @change="(val) => updateRole(row, val)"
                style="width: 100px; margin-left: 4px"
                :disabled="row.id === currentUserId"
              >
                <el-option label="普通用户" value="user" />
                <el-option label="企业用户" value="boss" />
                <el-option label="管理员" value="manager" />
              </el-select>
              <!-- 删除按钮：禁止删除自己 -->
              <el-button
                type="danger"
                size="small"
                @click="deleteUser(row)"
                :disabled="row.id === currentUserId"
              >删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ===== 餐厅管理标签页 ===== -->
      <el-tab-pane label="餐厅管理" name="restaurants">
        <div class="tab-header">
          <el-button type="primary" size="small" @click="openAddRestaurant"
            >添加餐厅</el-button
          >
        </div>
        <el-table :data="restaurants" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="name" label="餐厅名" />
          <el-table-column prop="city" label="城市" />
          <el-table-column prop="avgPrice" label="人均" width="100" />
          <!-- 展示从 description 中提取的关键词标签 -->
          <el-table-column label="关键词">
            <template #default="{ row }">
              <div class="keywords-wrap">
                <el-tag
                  v-for="(kw, idx) in getKeywords(row)"
                  :key="idx"
                  size="small"
                  type="primary"
                  effect="plain"
                >
                  {{ kw }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="{ row }">
              <el-button size="small" @click="editRestaurant(row)"
                >编辑</el-button
              >
              <el-button
                type="danger"
                size="small"
                @click="deleteRestaurant(row)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ===== 订单管理标签页 ===== -->
      <el-tab-pane label="订单管理" name="orders">
        <div class="order-list">
          <!-- 以卡片形式展示每个订单，信息更直观 -->
          <div class="order-card" v-for="row in orders" :key="row.id">
            <div class="order-info">
              <span class="order-id">ID: {{ row.id }}</span>
              <span class="order-no">{{ row.orderNo }}</span>
              <span class="order-user">用户: {{ row.username }}</span>
              <span class="order-restaurant"
                >餐厅: {{ row.restaurantName }}</span
              >
              <span class="order-amount"
                >¥{{ formatMoney(row.totalAmount) }}</span
              >
              <el-tag
                :type="getOrderStatusType(row.status)"
                class="order-status"
              >
                {{ getOrderStatusText(row.status) }}
              </el-tag>
              <span class="order-time">{{ row.createTime }}</span>
            </div>
            <div class="order-actions">
              <el-button size="small" @click="updateOrderStatus(row)"
                >修改状态</el-button
              >
              <el-button size="small" type="danger" @click="deleteOrder(row)"
                >删除</el-button
              >
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- ===== 评论管理标签页 ===== -->
      <el-tab-pane label="评论管理" name="reviews">
        <el-table :data="reviews" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="username" label="用户" min-width="120" />
          <el-table-column prop="restaurantName" label="餐厅" min-width="150" />
          <el-table-column prop="rating" label="评分" width="80" />
          <el-table-column prop="comment" label="评论内容" min-width="200" />
          <el-table-column prop="createTime" label="时间" width="180" />
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button type="danger" size="small" @click="deleteReview(row)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ===== 公告管理标签页 ===== -->
      <el-tab-pane label="公告管理" name="notices">
        <div class="tab-header">
          <el-button type="primary" size="small" @click="openAddNotice"
            >发布公告</el-button
          >
        </div>
        <el-table :data="notices" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="title" label="标题" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'">
                {{ row.status === 1 ? "已发布" : "草稿" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="发布时间" width="180" />
          <el-table-column label="操作" width="200">
            <template #default="{ row }">
              <el-button size="small" @click="editNotice(row)">编辑</el-button>
              <el-button type="danger" size="small" @click="deleteNotice(row)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ===== 反馈管理标签页 ===== -->
      <el-tab-pane label="反馈管理" name="suggestions">
        <div class="tab-header">
          <el-select
            v-model="suggestionStatusFilter"
            placeholder="全部状态"
            size="small"
            style="width: 150px"
          >
            <el-option label="全部" value="" />
            <el-option label="待处理" value="pending" />
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
            <el-option label="已拒绝" value="rejected" />
          </el-select>
        </div>
        <el-table :data="filteredSuggestions" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="type" label="类型" width="100">
            <template #default="{ row }">
              <el-tag :type="getSuggestionType(row.type)">{{
                row.type
              }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="标题" min-width="150" />
          <el-table-column prop="userName" label="用户" width="100" />
          <el-table-column prop="userEmail" label="邮箱" width="150" />
          <el-table-column prop="content" label="内容" min-width="200" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-select
                v-model="suggestionStatuses[row.id]"
                size="small"
                @change="(val) => updateSuggestionStatus(row, val)"
                style="width: 100%"
              >
                <el-option label="待处理" value="pending" />
                <el-option label="处理中" value="processing" />
                <el-option label="已解决" value="resolved" />
                <el-option label="已拒绝" value="rejected" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column prop="reply" label="回复" min-width="150">
            <template #default="{ row }">
              <span v-if="row.reply" class="reply-text">{{ row.reply }}</span>
              <span v-else class="no-reply">暂无回复</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="提交时间" width="180" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button size="small" @click="openReplySuggestion(row)"
                >回复</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- ==========================================================
             通用对话框：用于添加/编辑用户、餐厅、公告、订单状态等
             ========================================================== -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
      <el-form :model="dialogForm" label-width="100px" ref="dialogFormRef">
        <!-- 动态渲染表单项，根据 dialogFields 配置 -->
        <el-form-item
          v-for="(field, key) in dialogFields"
          :key="key"
          :label="field.label"
          :prop="key"
        >
          <!-- 文本输入 -->
          <el-input v-if="field.type === 'text'" v-model="dialogForm[key]" />
          <!-- 文本域 -->
          <el-input
            v-else-if="field.type === 'textarea'"
            type="textarea"
            v-model="dialogForm[key]"
            :rows="4"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="field.type === 'select'"
            v-model="dialogForm[key]"
            placeholder="请选择"
          >
            <el-option
              v-for="opt in field.options"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
          <!-- 数字输入 -->
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="dialogForm[key]"
            :min="0"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitDialog" :loading="dialogLoading"
          >确认</el-button
        >
      </template>
    </el-dialog>

    <!-- ==========================================================
         回复反馈对话框
         ========================================================== -->
    <el-dialog title="回复反馈" v-model="replyVisible" width="500px">
      <el-form :model="replyForm" label-width="80px">
        <el-form-item label="建议内容">
          <!-- 只读显示当前反馈内容 -->
          <el-input
            type="textarea"
            :model-value="currentSuggestion?.content"
            :rows="3"
            disabled
          />
        </el-form-item>
        <el-form-item label="回复内容" required>
          <el-input
            type="textarea"
            v-model="replyForm.reply"
            :rows="4"
            placeholder="请输入回复内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReply" :loading="replyLoading"
          >发送回复</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * AdminDashboard 脚本
 * 使用 Vue 3 组合式 API，管理后台所有资源
 * 主要功能：加载数据、CRUD 操作、审核、回复等
 */
import { ref, onMounted, reactive, computed } from "vue";
import axios from "@/utils/request";
import { ElMessage, ElMessageBox } from "element-plus";
// ============================================================
// 响应式状态
// ============================================================

// 当前激活的标签页名称
const activeTab = ref("users");
// 各模块数据
const users = ref([]);  // 用户列表
const restaurants = ref([]);  //餐厅列表
const orders = ref([]);  // 订单列表
const reviews = ref([]);  // 评论列表
const notices = ref([]);  // 公告列表
const suggestions = ref([]);  // 反馈列表
// 用户角色选中状态（避免直接修改表格行数据导致的递归更新）
const userRoles = reactive({});
// 反馈状态选中状态
const suggestionStatuses = reactive({});
// 筛选条件
const suggestionStatusFilter = ref("");  // 反馈状态筛选
const userStatusFilter = ref(""); // 用户审核状态筛选（暂未使用，但预留）

// 当前登录用户 ID（从 localStorage 获取，用于自我保护）
const currentUserId = computed(() => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      return JSON.parse(userStr)?.id;
    } catch (error) {
      return null;
    }
  }
  return null;
});
// 统计概览
const stats = reactive({ users: 0, restaurants: 0, orders: 0, reviews: 0 });

// ===== 通用弹窗相关 =====
const dialogVisible = ref(false);
const dialogLoading = ref(false);
const dialogTitle = ref("");
const dialogForm = ref({});
const dialogFields = ref({});
const dialogFormRef = ref();
const dialogMode = ref("create");   // 'create' 或 'edit'
const dialogApi = ref("");   // 提交的 API 路径

// ===== 回复弹窗相关 =====
const replyVisible = ref(false);
const replyLoading = ref(false);
const replyForm = ref({ reply: "" });
const currentSuggestion = ref(null);
// ============================================================
// 数据加载函数
// ============================================================

/**
 * 加载用户列表（支持审核状态筛选，但当前未使用）
 * 后端返回 Page 对象，数据在 records 字段中
 */
const loadUsers = async () => {
  try {
    const params = userStatusFilter.value ? { status: userStatusFilter.value } : {};
    const res = await axios.get("admin/users", { params });
    if (res.data.code === 200) {
      const data = res.data.data || {};
      const records = Array.isArray(data.records) ? data.records : [];
      users.value = records.map(u => ({
        ...u,
        auditStatus: u.auditStatus || 'pending'
      }));
      records.forEach(u => {
        userRoles[u.id] = u.role;
      });
    }
  } catch (e) {
    console.error("加载用户失败", e);
  }
};

/**
 * 加载餐厅列表
 * 后端返回 Page 对象，数据在 records 字段中
 */
const loadRestaurants = async () => {
  try {
    const res = await axios.get("admin/restaurants");
    if (res.data.code === 200) {
      const data = res.data.data || {};
      restaurants.value = Array.isArray(data.records) ? data.records : [];
    }
  } catch (e) {
    console.error("加载餐厅失败", e);
  }
};

/**
 * 加载订单列表
 * 后端返回 Page 对象，数据在 records 字段中
 */
const loadOrders = async () => {
  try {
    const res = await axios.get("admin/orders");
    if (res.data.code === 200) {
      const data = res.data.data || {};
      orders.value = Array.isArray(data.records) ? data.records : [];
    }
  } catch (e) {
    console.error("加载订单失败", e);
  }
};

/**
 * 加载评论列表
 * 后端返回 Page 对象，数据在 records 字段中
 */
const loadReviews = async () => {
  try {
    const res = await axios.get("admin/reviews");
    if (res.data.code === 200) {
      const data = res.data.data || {};
      reviews.value = Array.isArray(data.records) ? data.records : [];
    }
  } catch (e) {
    console.error("加载评论失败", e);
  }
};

/**
 * 加载公告列表
 * 后端返回 Page 对象，数据在 records 字段中
 */
const loadNotices = async () => {
  try {
    const res = await axios.get("admin/notices");
    if (res.data.code === 200) {
      const data = res.data.data || {};
      notices.value = Array.isArray(data.records) ? data.records : [];
    }
  } catch (e) {
    console.error("加载公告失败", e);
  }
};
const loadSuggestions = async () => {
  try {
    const res = await axios.get("suggestion/list");
    if (res.data.code === 200) {
      const data = res.data.data || {};
      suggestions.value = Array.isArray(data.records) ? data.records : [];
      suggestions.value.forEach(s => {
        suggestionStatuses[s.id] = s.status;
      });
    }
  } catch (e) {
    console.error("加载反馈失败", e);
  }
};
const loadStats = async () => {
  try {
    const res = await axios.get("admin/stats");
    if (res.data.code === 200) Object.assign(stats, res.data.data);
  } catch (e) {
    console.error("加载统计失败", e);
  }
};

// ============================================================
// 用户操作
// ============================================================

/**
 * 审核用户（通过/拒绝），仅当状态为 pending 时可用
 */
const auditUser = async (row, status) => {
  try {
    await ElMessageBox.confirm(
      `确定要${status === 'approved' ? '通过' : '拒绝'}用户 "${row.username}" 的审核吗？`,
      '提示',
      { type: 'warning' }
    );
    await axios.put(`admin/users/${row.id}/audit`, null, {
      params: { status } // 后端接口根据此参数更新审核状态
    });
    ElMessage.success(`已${status === 'approved' ? '通过' : '拒绝'}审核`);
    loadUsers(); // 刷新列表
  } catch (e) {
    if (e !== 'cancel') {
      const msg = e?.response?.data?.message || '操作失败';
      ElMessage.error(msg);
    }
  }
};
/**
 * 更新用户角色
 */
const updateRole = async (row, val) => {
  try {
    await axios.put(`admin/users/${row.id}/role?role=${val}`);
    ElMessage.success("角色已更新");
    loadUsers();
  } catch (e) {
    const msg = e?.response?.data?.message || "更新失败";
    ElMessage.error(msg);
    loadUsers();
  }
};
/**
 * 删除用户（自我保护：不能删除自己）
 */
const deleteUser = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除用户 "${row.username}" 吗？`);
    await axios.delete(`admin/users/${row.id}`);
    ElMessage.success("已删除");
    loadUsers();
  } catch (e) {
    if (e !== "cancel") {
      const msg = e?.response?.data?.message || "删除失败";
      ElMessage.error(msg);
    }
  }
};

// ============================================================
// 餐厅操作
// ============================================================

/**
 * 编辑餐厅（打开通用弹窗）
 */
const editRestaurant = (row) => {
  dialogMode.value = "edit";
  dialogTitle.value = "编辑餐厅";
  dialogForm.value = { ...row };
  dialogFields.value = {
    name: { label: "餐厅名", type: "text" },
    address: { label: "地址", type: "text" },
    city: { label: "城市", type: "text" },
    avgPrice: { label: "人均", type: "number" },
    category: {
      label: "关键词",
      type: "text",
      placeholder: "多个关键词用顿号分隔，如：川菜、火锅、麻辣",
    },
    description: { label: "描述", type: "textarea" },
  };
  dialogApi.value = `admin/restaurants/${row.id}`;
  dialogVisible.value = true;
};
/**
 * 删除餐厅
 */
const deleteRestaurant = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除餐厅 "${row.name}" 吗？`);
    await axios.delete(`admin/restaurants/${row.id}`);
    ElMessage.success("已删除");
    loadRestaurants();
  } catch (e) {
    if (e !== "cancel") ElMessage.error("删除失败");
  }
};

// ============================================================
// 公告操作
// ============================================================

const openAddNotice = () => {
  dialogMode.value = "create";
  dialogTitle.value = "发布公告";
  dialogForm.value = { title: "", content: "", status: 1 };
  dialogFields.value = {
    title: { label: "标题", type: "text" },
    content: { label: "内容", type: "textarea" },
    status: {
      label: "状态",
      type: "select",
      options: [
        { label: "发布", value: 1 },
        { label: "草稿", value: 0 },
      ],
    },
  };
  dialogApi.value = "admin/notices";
  dialogVisible.value = true;
};
const editNotice = (row) => {
  dialogMode.value = "edit";
  dialogTitle.value = "编辑公告";
  dialogForm.value = { ...row };
  dialogFields.value = {
    title: { label: "标题", type: "text" },
    content: { label: "内容", type: "textarea" },
    status: {
      label: "状态",
      type: "select",
      options: [
        { label: "发布", value: 1 },
        { label: "草稿", value: 0 },
      ],
    },
  };
  dialogApi.value = `admin/notices/${row.id}`;
  dialogVisible.value = true;
};
const deleteNotice = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除公告 "${row.title}" 吗？`);
    await axios.delete(`admin/notices/${row.id}`);
    ElMessage.success("已删除");
    loadNotices();
  } catch (e) {
    if (e !== "cancel") ElMessage.error("删除失败");
  }
};

// ============================================================
// 通用弹窗提交（适用于创建/更新用户、餐厅、公告、订单状态）
// ============================================================
const submitDialog = async () => {
  dialogLoading.value = true;
  try {
    const method = dialogMode.value === "create" ? "post" : "put";
    await axios[method](dialogApi.value, dialogForm.value);
    ElMessage.success(dialogMode.value === "create" ? "创建成功" : "更新成功");
    dialogVisible.value = false;
    // 根据当前标签页刷新对应数据
    if (activeTab.value === "users") loadUsers();
    else if (activeTab.value === "restaurants") loadRestaurants();
    else if (activeTab.value === "notices") loadNotices();
  } catch (e) {
    ElMessage.error("操作失败");
  } finally {
    dialogLoading.value = false;
  }
};
// ===== 添加用户（复用通用弹窗） =====
const openAddUser = () => {
  dialogMode.value = "create";
  dialogTitle.value = "添加用户";
  dialogForm.value = { username: "", password: "", email: "", role: "user" };
  dialogFields.value = {
    username: { label: "用户名", type: "text" },
    password: { label: "密码", type: "text" },
    email: { label: "邮箱", type: "text" },
    role: {
      label: "角色",
      type: "select",
      options: [
        { label: "普通用户", value: "user" },
        { label: "企业用户", value: "boss" },
        { label: "管理员", value: "manager" },
      ],
    },
  };
  dialogApi.value = "/auth/register";  // 使用注册接口添加用户
  dialogVisible.value = true;
};
// ===== 添加餐厅 =====
const openAddRestaurant = () => {
  dialogMode.value = "create";
  dialogTitle.value = "添加餐厅";
  dialogForm.value = {
    name: "",
    address: "",
    city: "",
    avgPrice: 0,
    category: "",
    description: "",
  };
  dialogFields.value = {
    name: { label: "餐厅名", type: "text" },
    address: { label: "地址", type: "text" },
    city: { label: "城市", type: "text" },
    avgPrice: { label: "人均", type: "number" },
    category: {
      label: "关键词",
      type: "text",
      placeholder: "多个关键词用顿号分隔，如：川菜、火锅、麻辣",
    },
    description: { label: "描述", type: "textarea" },
  };
  dialogApi.value = "/admin/restaurants";
  dialogVisible.value = true;
};
// ============================================================
// 订单操作
// ============================================================

/**
 * 修改订单状态（打开通用弹窗）
 */
const updateOrderStatus = (row) => {
  dialogMode.value = "edit";
  dialogTitle.value = "修改订单状态";
  dialogForm.value = { id: row.id, status: row.status };
  dialogFields.value = {
    status: {
      label: "状态",
      type: "select",
      options: [
        { label: "待支付", value: 0 },
        { label: "已支付", value: 1 },
        { label: "已完成", value: 2 },
        { label: "已取消", value: 3 },
      ],
    },
  };
  dialogApi.value = `/admin/orders/${row.id}/status`;
  dialogVisible.value = true;
};
/**
 * 删除订单
 */
const deleteOrder = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除订单 "${row.orderNo}" 吗？`);
    await axios.delete(`/admin/orders/${row.id}`);
    ElMessage.success("已删除");
    loadOrders();
  } catch (e) {
    if (e !== "cancel") ElMessage.error("删除失败");
  }
};
// ============================================================
// 评论操作
// ============================================================
const deleteReview = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除该评论吗？`);
    await axios.delete(`/admin/reviews/${row.id}`);
    ElMessage.success("已删除");
    loadReviews();
  } catch (e) {
    if (e !== "cancel") ElMessage.error("删除失败");
  }
};
// ============================================================
// 工具函数
// ============================================================
const getOrderStatusText = (status) => {
  const map = { 0: "待支付", 1: "已支付", 2: "已完成", 3: "已取消" };
  return map[status] || "未知";
};
const getOrderStatusType = (status) => {
  const map = { 0: "warning", 1: "success", 2: "info", 3: "danger" };
  return map[status] || "info";
};
const formatMoney = (value) => {
  if (!value) return "0.00";
  return Number(value).toFixed(2);
};
/**
 * 从餐厅对象中提取关键词标签（优先使用 category，再从 description 解析关键词）
 */
const getKeywords = (row) => {
  const keywords = new Set();
  if (row.category || row.cuisine) {
    keywords.add(row.category || row.cuisine);
  }
  if (row.description) {
    const match = row.description.match(/关键词：(.+)/);
    if (match) {
      match[1].split("、").forEach((k) => {
        const kw = k.trim();
        if (kw) keywords.add(kw);
      });
    }
  }
  return Array.from(keywords).slice(0, 8);
};

// ============================================================
// 反馈管理相关
// ============================================================

/**
 * 计算属性：根据状态筛选反馈列表
 */
const filteredSuggestions = computed(() => {
  if (!suggestionStatusFilter.value) return suggestions.value;
  return suggestions.value.filter(
    (s) => s.status === suggestionStatusFilter.value,
  );
});
/**
 * 获取反馈类型的标签颜色
 */
const getSuggestionType = (type) => {
  const map = {
    功能建议: "success",
    Bug反馈: "danger",
    服务建议: "warning",
    其他: "info",
  };
  return map[type] || "info";
};
/**
 * 更新反馈状态
 */
const updateSuggestionStatus = async (row, val) => {
  try {
    await axios.put(`/suggestion/${row.id}/status`, null, {
      params: { status: val },
    });
    ElMessage.success("状态已更新");
    loadSuggestions();
  } catch (e) {
    ElMessage.error("更新失败");
  }
};
/**
 * 打开回复反馈对话框
 */
const openReplySuggestion = (row) => {
  currentSuggestion.value = row;
  replyForm.value = { reply: row.reply || "" };
  replyVisible.value = true;
};
/**
 * 提交回复
 */
const submitReply = async () => {
  if (!replyForm.value.reply.trim()) {
    ElMessage.warning("请输入回复内容");
    return;
  }
  replyLoading.value = true;
  try {
    await axios.put(`/suggestion/${currentSuggestion.value.id}/reply`, null, {
      params: { reply: replyForm.value.reply.trim() },
    });
    ElMessage.success("回复成功");
    replyVisible.value = false;
    loadSuggestions();
  } catch (e) {
    ElMessage.error("回复失败");
  } finally {
    replyLoading.value = false;
  }
};
// ============================================================
// 生命周期钩子：组件挂载时加载所有数据
// ============================================================
onMounted(() => {
  loadUsers();
  loadRestaurants();
  loadOrders();
  loadReviews();
  loadNotices();
  loadSuggestions();
  loadStats();
});
</script>

<style scoped>
.admin-dashboard {
  padding: 20px;
  max-width: 1400px;
  margin: 0 auto;
}
.stats-row {
  margin-bottom: 20px;
}
.stat-item {
  text-align: center;
  padding: 10px 0;
}
.stat-num {
  font-size: 28px;
  font-weight: 700;
  color: #e67e22;
  display: block;
}
.stat-label {
  font-size: 14px;
  color: #888;
}
/* 标签页头部（操作按钮右对齐） */
.tab-header {
  margin-bottom: 12px;
  display: flex;
  justify-content: flex-end;
}
/* 反馈列表中的回复样式 */
.reply-text {
  color: #3498db;
  font-weight: 500;
}
.no-reply {
  color: #aaa;
  font-style: italic;
}
/* 订单卡片列表 */
.order-list {
  margin-top: 12px;
}
.order-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  margin-bottom: 12px;
  background: #fff;
}
.order-card:hover {
  border-color: #dcdfe6;
  background: #fafafa;
}
.order-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  flex: 1;
}
.order-id {
  font-size: 14px;
  color: #666;
}
.order-no {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}
.order-user {
  font-size: 14px;
  color: #666;
}
.order-restaurant {
  font-size: 14px;
  color: #666;
}
.order-amount {
  font-size: 16px;
  font-weight: 600;
  color: #e67e22;
}
.order-status {
  flex-shrink: 0;
}
.order-time {
  font-size: 14px;
  color: #999;
}
.order-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
  margin-left: 16px;
}
/* 餐厅关键词标签容器 */
.keywords-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
</style>
