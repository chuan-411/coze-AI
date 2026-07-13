<!--
  ================================================================
  个人中心页面（Profile.vue）
  功能：展示和编辑用户个人信息，管理收藏、评论、订单、反馈、预约，
        以及展示口味偏好、菜系偏好、消费趋势和开销分布等数据图表。
  布局：左侧个人资料卡片 + 右侧内容区域（四个小卡片 + 四个图表卡片）
  数据来源：多个后端 API（用户信息、收藏、评论、订单、反馈、预约、统计图表）
  依赖：Element Plus 组件库、ECharts 图表库
  ================================================================
-->
<template>
  <div class="profile-page">
    <!-- ==========================================================
         左侧区域：个人信息卡片
         - 头像上传（点击后上传）
         - 用户名、邮箱
         - 偏好城市、偏好菜系下拉选择
         - 我的收藏列表（最多显示5条，点击查看全部弹出对话框）
         ========================================================== -->
    <div class="profile-left">
      <el-card class="profile-card" shadow="hover">
        <!-- 头像部分 -->
        <div class="avatar-section">
          <!-- 头像上传组件：使用 Element Plus 的 Upload，通过 /api/user/avatar 上传 -->
          <el-upload
            class="avatar-uploader"
            action="/api/user/avatar"
            :headers="{ Authorization: 'Bearer ' + token }"
            :show-file-list="false"
            :on-success="handleAvatarSuccess"
            :before-upload="beforeAvatarUpload"
          >
            <img
              v-if="user?.avatar"
              :src="getAvatarUrl(user.avatar)"
              class="avatar"
            />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <h2>{{ user?.username }}</h2>
          <p>{{ user?.email }}</p>
        </div>
        <!-- 个人设置表单 -->
        <el-form :model="form" label-width="80px" class="info-form">
          <el-form-item label="所在城市">
            <el-select v-model="form.preferCity" placeholder="请选择城市">
              <el-option
                v-for="city in cities"
                :key="city"
                :label="city"
                :value="city"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="偏好菜系">
            <el-select v-model="form.preferCuisine" placeholder="请选择菜系">
              <el-option
                v-for="cuisine in cuisines"
                :key="cuisine"
                :label="cuisine"
                :value="cuisine"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveProfile">保存设置</el-button>
            <el-button type="text" @click="showChangePasswordDialog = true"
              >修改密码</el-button
            >
          </el-form-item>
        </el-form>
        <!-- 我的收藏 -->
        <div class="favorites-section">
          <h3>❤️ 我的收藏</h3>
          <div
            v-if="loadingFavorites"
            v-loading="loadingFavorites"
            style="min-height: 60px"
          ></div>
          <div v-else-if="favorites.length === 0" class="empty">暂无收藏</div>
          <div v-else>
            <div
              v-for="item in favorites.slice(0, 5)"
              :key="item.id"
              class="favorites-item"
            >
              <div class="favorites-info" @click="goToRestaurant(item.id)">
                <span class="favorites-name">{{ item.name }}</span>
                <span class="favorites-tag">{{ item.city }}</span>
              </div>
              <el-button
                type="danger"
                size="small"
                plain
                @click="removeFavorite(item.id)"
                >取消</el-button
              >
            </div>
            <div
              v-if="favorites.length > 5"
              class="more-link"
              @click="showFavoritesDialog = true"
            >
              查看全部 →
            </div>
          </div>
        </div>
      </el-card>
    </div>
    <!-- ==========================================================
         右侧区域：展示各类列表和数据图表
         分为上下两部分：
         - 上部分：四个小卡片（评论、订单、反馈、预约），每个显示前5条
         - 下部分：四个图表卡片（口味偏好饼图、菜系偏好雷达图、消费趋势折线图、开销分布饼图）
         ========================================================== -->
    <div class="profile-right">
      <!-- 四个小卡片（网格布局） -->
      <div class="content-grid">
        <!-- 我的评论 -->
        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>💬 我的评论</h3>
            <span class="card-count">{{ reviews.length }}</span>
          </div>
          <div
            v-if="loadingReviews"
            v-loading="loadingReviews"
            style="min-height: 60px"
          ></div>
          <div v-else-if="reviews.length === 0" class="empty">暂无评论</div>
          <div v-else class="card-content">
            <div
              v-for="item in reviews.slice(0, 5)"
              :key="item.id"
              class="list-item"
            >
              <div class="item-info">
                <span class="item-name">{{
                  item.restaurantName || "餐厅名"
                }}</span>
                <el-rate v-model="item.rating" disabled size="small" />
                <span v-if="item.comment" class="item-desc">{{
                  item.comment
                }}</span>
              </div>
              <el-button text size="small" @click="deleteReview(item.id)"
                >删除</el-button
              >
            </div>
            <div
              v-if="reviews.length > 5"
              class="more-link"
              @click="showReviewsDialog = true"
            >
              查看全部 →
            </div>
          </div>
        </el-card>
        <!-- 我的订单 -->
        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>🛒 我的订单</h3>
            <span class="card-count">{{ orders.length }}</span>
          </div>
          <div
            v-if="loadingOrders"
            v-loading="loadingOrders"
            style="min-height: 60px"
          ></div>
          <div v-else-if="orders.length === 0" class="empty">暂无订单</div>
          <div v-else class="card-content">
            <div
              v-for="item in orders.slice(0, 5)"
              :key="item.id"
              class="order-item"
            >
              <div class="order-header">
                <span class="order-restaurant">{{
                  item.restaurantName || "餐厅名"
                }}</span>
                <el-tag :type="getOrderStatusType(item.status)" size="small">{{
                  item.statusText
                }}</el-tag>
              </div>
              <div class="order-info">
                <span class="order-amount"
                  >¥{{ formatMoney(item.totalAmount) }}</span
                >
                <span class="order-time">{{
                  formatTimeShort(item.createTime)
                }}</span>
              </div>
            </div>
            <div
              v-if="orders.length > 5"
              class="more-link"
              @click="showOrdersDialog = true"
            >
              查看全部 →
            </div>
          </div>
        </el-card>
        <!-- 我的反馈（建议 + 反馈） -->
        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>📮 我的反馈</h3>
            <span class="card-count">{{
              suggestions.length + userFeedbacks.length
            }}</span>
          </div>
          <div
            v-if="loadingSuggestions || loadingFeedbacks"
            v-loading="loadingSuggestions || loadingFeedbacks"
            style="min-height: 60px"
          ></div>
          <div
            v-else-if="suggestions.length === 0 && userFeedbacks.length === 0"
            class="empty"
          >
            暂无反馈
          </div>
          <div v-else class="card-content">
            <div
              v-for="item in suggestions.slice(0, 3)"
              :key="'s-' + item.id"
              class="list-item"
            >
              <div class="item-info">
                <span class="item-name">{{ item.title }}</span>
                <el-tag
                  :type="item.reply ? 'success' : 'warning'"
                  size="small"
                  >{{ item.reply ? "已回复" : "待回复" }}</el-tag
                >
              </div>
            </div>
            <div
              v-for="item in userFeedbacks.slice(0, 3)"
              :key="'f-' + item.id"
              class="list-item"
            >
              <div class="item-info">
                <span class="item-name">{{
                  item.restaurantName || "餐厅名"
                }}</span>
                <el-tag
                  :type="item.reply ? 'success' : 'warning'"
                  size="small"
                  >{{ item.reply ? "已回复" : "未回复" }}</el-tag
                >
              </div>
            </div>
            <div
              v-if="suggestions.length > 3 || userFeedbacks.length > 3"
              class="more-link"
              @click="showFeedbacksDialog = true"
            >
              查看全部 →
            </div>
          </div>
        </el-card>
        <!-- 我的预约 -->
        <el-card class="content-card" shadow="hover">
          <div class="card-header">
            <h3>📅 我的预约</h3>
            <span class="card-count">{{ reservations.length }}</span>
          </div>
          <div
            v-if="loadingReservations"
            v-loading="loadingReservations"
            style="min-height: 60px"
          ></div>
          <div v-else-if="reservations.length === 0" class="empty">
            暂无预约
          </div>
          <div v-else class="card-content">
            <div
              v-for="item in reservations.slice(0, 5)"
              :key="item.id"
              class="reservation-item"
            >
              <div class="reservation-header">
                <span class="reservation-restaurant">{{
                  item.restaurantName || "餐厅名"
                }}</span>
                <el-tag
                  :type="getReservationStatusType(item.status)"
                  size="small"
                  >{{ getReservationStatusText(item.status) }}</el-tag
                >
              </div>
              <div class="reservation-info">
                <span class="reservation-date"
                  >{{ formatDate(item.reserveDate) }}
                  {{ item.reserveTime }}</span
                >
                <span class="reservation-people">{{ item.peopleCount }}人</span>
              </div>
              <el-button
                type="danger"
                size="small"
                plain
                @click="cancelReservation(item.id)"
                v-if="item.status === 0 || item.status === 1"
                >取消预约</el-button
              >
            </div>
            <div
              v-if="reservations.length > 5"
              class="more-link"
              @click="showReservationsDialog = true"
            >
              查看全部 →
            </div>
          </div>
        </el-card>
      </div>
      <!-- 四个图表卡片（网格布局） -->
      <div class="charts-section">
        <!-- 口味偏好分析（饼图） -->
        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>🎯 口味偏好分析</h3>
            <p class="chart-desc">基于您的点击、收藏记录，展示口味偏好分布</p>
          </div>
          <div
            ref="tasteChartRef"
            class="chart-container"
            v-loading="loadingTaste"
          ></div>
        </el-card>
        <!-- 菜系偏好雷达图 -->
        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>📊 菜系偏好雷达图</h3>
            <div class="time-switch">
              <el-radio-group
                v-model="radarTimeRange"
                size="small"
                @change="onRangeChange"
              >
                <el-radio-button value="7">近7天</el-radio-button>
                <el-radio-button value="30">近30天</el-radio-button>
              </el-radio-group>
            </div>
          </div>
          <div
            ref="radarChartRef"
            class="chart-container radar"
            v-loading="loadingRadar"
          ></div>
        </el-card>
        <!-- 消费频次趋势（折线图） -->
        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>📈 消费频次趋势</h3>
            <p class="chart-desc">近30天用餐记录，帮您发现用餐规律</p>
          </div>
          <div
            ref="consumeChartRef"
            class="chart-container"
            v-loading="loadingConsume"
          ></div>
        </el-card>
        <!-- 饮食开销分布（饼图） -->
        <el-card class="chart-card" shadow="hover">
          <div class="chart-header">
            <h3>💰 饮食开销分布</h3>
            <p class="chart-desc">了解您的美食消费去向，合理规划开支</p>
          </div>
          <div
            ref="expenseChartRef"
            class="chart-container expense"
            v-loading="loadingExpense"
          ></div>
          <div class="expense-summary">
            <span class="total-expense"
              >本月总支出：<strong
                >¥{{ summaryData.totalExpense || 0 }}</strong
              ></span
            >
          </div>
        </el-card>
      </div>
    </div>
  </div>
  <!-- ==========================================================
       弹出对话框（查看全部）
       - 修改密码对话框
       - 我的收藏对话框
       - 我的评论对话框
       - 我的订单对话框
       - 我的反馈对话框
       - 我的预约对话框
       ========================================================== -->
  <el-dialog
    title="修改密码"
    v-model="showChangePasswordDialog"
    width="400px"
    class="profile-dialog"
  >
    <el-form
      :model="passwordForm"
      :rules="passwordRules"
      ref="passwordFormRef"
      label-width="100px"
    >
      <el-form-item label="原密码" prop="oldPassword">
        <el-input
          v-model="passwordForm.oldPassword"
          type="password"
          show-password
          placeholder="请输入原密码"
        />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input
          v-model="passwordForm.newPassword"
          type="password"
          show-password
          placeholder="请输入新密码"
        />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input
          v-model="passwordForm.confirmPassword"
          type="password"
          show-password
          placeholder="请再次输入新密码"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showChangePasswordDialog = false">取消</el-button>
      <el-button type="primary" @click="changePassword">确定</el-button>
    </template>
  </el-dialog>
  <el-dialog
    title="我的收藏"
    v-model="showFavoritesDialog"
    width="500px"
    class="profile-dialog"
  >
    <div v-for="item in favorites" :key="item.id" class="dialog-item">
      <div class="dialog-info" @click="goToRestaurant(item.id)">
        <span class="dialog-name">{{ item.name }}</span>
        <span class="dialog-tag">{{ item.city }}</span>
      </div>
      <el-button
        type="danger"
        size="small"
        plain
        @click="removeFavorite(item.id)"
        >取消</el-button
      >
    </div>
    <div v-if="favorites.length === 0" class="empty">暂无收藏</div>
  </el-dialog>

  <el-dialog
    title="我的评论"
    v-model="showReviewsDialog"
    width="600px"
    class="profile-dialog"
  >
    <div v-for="item in reviews" :key="item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || "餐厅名" }}</span>
        <el-rate v-model="item.rating" disabled size="small" />
        <div v-if="item.comment" class="dialog-comment">{{ item.comment }}</div>
      </div>
      <el-button text size="small" @click="deleteReview(item.id)"
        >删除</el-button
      >
    </div>
    <div v-if="reviews.length === 0" class="empty">暂无评论</div>
  </el-dialog>

  <el-dialog
    title="我的订单"
    v-model="showOrdersDialog"
    width="600px"
    class="profile-dialog"
  >
    <div v-for="item in orders" :key="item.id" class="dialog-order-item">
      <div class="dialog-order-header">
        <span class="dialog-order-restaurant">{{
          item.restaurantName || "餐厅名"
        }}</span>
        <el-tag :type="getOrderStatusType(item.status)" size="small">{{
          item.statusText
        }}</el-tag>
      </div>
      <div class="dialog-order-info">
        <span class="dialog-order-amount"
          >¥{{ formatMoney(item.totalAmount) }}</span
        >
        <span class="dialog-order-time">{{ formatTime(item.createTime) }}</span>
      </div>
    </div>
    <div v-if="orders.length === 0" class="empty">暂无订单</div>
  </el-dialog>

  <el-dialog
    title="我的反馈"
    v-model="showFeedbacksDialog"
    width="500px"
    class="profile-dialog"
  >
    <div v-for="item in suggestions" :key="'s-' + item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.title }}</span>
        <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{
          item.reply ? "已回复" : "待回复"
        }}</el-tag>
      </div>
      <div v-if="item.reply" class="dialog-reply">{{ item.reply }}</div>
    </div>
    <div
      v-for="item in userFeedbacks"
      :key="'f-' + item.id"
      class="dialog-item"
    >
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || "餐厅名" }}</span>
        <el-tag :type="item.reply ? 'success' : 'warning'" size="small">{{
          item.reply ? "已回复" : "未回复"
        }}</el-tag>
      </div>
      <div v-if="item.reply" class="dialog-reply">{{ item.reply }}</div>
    </div>
    <div
      v-if="suggestions.length === 0 && userFeedbacks.length === 0"
      class="empty"
    >
      暂无反馈
    </div>
  </el-dialog>

  <el-dialog
    title="我的预约"
    v-model="showReservationsDialog"
    width="500px"
    class="profile-dialog"
  >
    <div v-for="item in reservations" :key="item.id" class="dialog-item">
      <div class="dialog-info">
        <span class="dialog-name">{{ item.restaurantName || "餐厅名" }}</span>
        <el-tag :type="getReservationStatusType(item.status)" size="small">{{
          getReservationStatusText(item.status)
        }}</el-tag>
      </div>
      <div class="dialog-reservation-info">
        <span
          >{{ formatDate(item.reserveDate) }} {{ item.reserveTime }} ·
          {{ item.peopleCount }}人</span
        >
      </div>
      <el-button
        type="danger"
        size="small"
        plain
        @click="cancelReservation(item.id)"
        v-if="item.status === 0 || item.status === 1"
        >取消预约</el-button
      >
    </div>
    <div v-if="reservations.length === 0" class="empty">暂无预约</div>
  </el-dialog>
</template>

<script setup>
/**
 * Profile 组件脚本
 * 使用 Vue 3 组合式 API（<script setup>）
 * 核心功能：
 *   1. 用户信息加载、显示与更新（头像上传、偏好设置）
 *   2. 获取并展示各类列表（收藏、评论、订单、反馈、预约）
 *   3. 列表项的删除/取消操作
 *   4. 加载并渲染四个 ECharts 图表
 *   5. 响应式适配窗口变化
 * 依赖：Vue Router, Element Plus, Axios, ECharts
 */
import {
  ref,
  reactive,
  onMounted,
  computed,
  nextTick,
  onBeforeUnmount,
} from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElDialog } from "element-plus";
import { Plus } from "@element-plus/icons-vue";
import axios from "../utils/request";
import * as echarts from "echarts";
// ============================================================
// 路由和 token
// ============================================================
const router = useRouter();
const token = computed(() => localStorage.getItem("token")); // 从 localStorage 获取 token

/**
 * 更新 localStorage 中的用户信息
 * @param {Object} updates - 要更新的用户字段
 */
const updateUserInStorage = (updates) => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      Object.assign(user, updates);
      localStorage.setItem("user", JSON.stringify(user));
    } catch (error) {
      console.error("更新用户信息失败:", error);
    }
  }
};
// ============================================================
// 响应式数据（用户信息、各类列表）
// ============================================================
const user = ref(null); // 当前用户信息（本地副本，用于页面展示）
const favorites = ref([]); // 收藏列表
const reviews = ref([]); // 评论列表
const suggestions = ref([]); // 建议列表（来自 /suggestion 模块）
const userFeedbacks = ref([]); // 反馈列表（来自 /feedback 模块）
const orders = ref([]); // 订单列表
const reservations = ref([]); // 预约列表
// 加载状态
const loadingFavorites = ref(false);
const loadingReviews = ref(false);
const loadingSuggestions = ref(false);
const loadingFeedbacks = ref(false);
const loadingOrders = ref(false);
const loadingReservations = ref(false);
// 修改密码相关
const showChangePasswordDialog = ref(false);
const passwordFormRef = ref(null);
const passwordForm = reactive({
  oldPassword: "",
  newPassword: "",
  confirmPassword: "",
});
const validatePasswordComplexity = (rule, value, callback) => {
  if (!value) {
    callback();
    return;
  }
  if (value.length < 8) {
    callback(new Error("密码长度至少8位"));
    return;
  }
  if (!/[A-Z]/.test(value)) {
    callback(new Error("密码必须包含至少一个大写字母"));
    return;
  }
  if (!/[a-z]/.test(value)) {
    callback(new Error("密码必须包含至少一个小写字母"));
    return;
  }
  if (!/[0-9]/.test(value)) {
    callback(new Error("密码必须包含至少一个数字"));
    return;
  }
  if (!/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>/?]/.test(value)) {
    callback(new Error("密码必须包含至少一个特殊字符（如!@#$%^&*）"));
    return;
  }
  callback();
};

const passwordRules = {
  oldPassword: [{ required: true, message: "请输入原密码", trigger: "blur" }],
  newPassword: [
    { required: true, message: "请输入新密码", trigger: "blur" },
    { validator: validatePasswordComplexity, trigger: "blur" },
  ],
  confirmPassword: [
    { required: true, message: "请确认新密码", trigger: "blur" },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error("两次输入的密码不一致"));
        } else {
          callback();
        }
      },
      trigger: "blur",
    },
  ],
};
// 对话框显示控制
const showFavoritesDialog = ref(false);
const showReviewsDialog = ref(false);
const showOrdersDialog = ref(false);
const showFeedbacksDialog = ref(false);
const showReservationsDialog = ref(false);
const cities = ref([]);
const cuisines = ref([]);
// 表单数据（偏好城市、菜系）
const form = reactive({ preferCity: "", preferCuisine: "" });
// ============================================================
// 图表相关数据
// ============================================================
const tasteData = ref([]); // 口味偏好数据（饼图）
const radarData = ref({ indicators: [], values: [] }); // 雷达图数据
const consumeData = ref({
  dates: [],
  values: [],
  peakDate: "",
  peakLabel: "",
  lowTip: "",
}); // 消费趋势
const expenseData = ref([]); // 开销分布数据
const summaryData = ref({
  newTryCuisine: "西餐",
  totalExpense: 0,
  topCategory: "正餐",
}); // 汇总信息
// 图表加载状态
const loadingTaste = ref(false);
const loadingRadar = ref(false);
const loadingConsume = ref(false);
const loadingExpense = ref(false);
// DOM 引用（用于图表容器）
const tasteChartRef = ref(null);
const radarChartRef = ref(null);
const consumeChartRef = ref(null);
const expenseChartRef = ref(null);
// 雷达图时间范围（近7天/近30天）
const radarTimeRange = ref("30");
// 图表实例
let tasteChart = null;
let radarChart = null;
let consumeChart = null;
let expenseChart = null;
// ============================================================
// 工具函数
// ============================================================

/**
 * 根据口味名称生成推荐描述（用于饼图 tooltip）
 */
const getTasteRecommend = (taste) => {
  const recommends = {
    辣: "川菜、湘菜餐厅推荐",
    甜: "浙菜、本帮菜餐厅推荐",
    清淡: "粤菜餐厅推荐",
    酸: "东南亚菜餐厅推荐",
    咸鲜: "北京菜、鲁菜、天津菜餐厅推荐",
    麻辣: "火锅、麻辣烫餐厅推荐",
    西餐: "西餐厅推荐",
    日料: "日料餐厅推荐",
    西北: "西北菜、新疆菜餐厅推荐",
    小吃: "小吃、茶餐厅推荐",
  };
  return recommends[taste] || "更多相关餐厅";
};
// ============================================================
// API 请求函数
// ============================================================

/**
 * 加载用户个人信息
 */
const loadProfile = async () => {
  try {
    const res = await axios.get("/user/profile");
    if (res.data.code === 200) {
      user.value = res.data.data;
      form.preferCity = user.value.preferCity || "";
      form.preferCuisine = user.value.preferCuisine || "";
      // 更新 localStorage 中的用户信息
      updateUserInStorage({
        preferCity: user.value.preferCity,
        preferCuisine: user.value.preferCuisine,
      });
    }
  } catch {
    ElMessage.error("加载用户信息失败");
  }
};
/**
 * 保存用户偏好设置（城市和菜系）
 */
const saveProfile = async () => {
  try {
    const res = await axios.put("/user/profile", form);
    if (res.data.code === 200) {
      ElMessage.success("保存成功");
      loadProfile(); // 重新加载
      // 更新 localStorage 中的用户信息
      updateUserInStorage({
        preferCity: form.preferCity,
        preferCuisine: form.preferCuisine,
      });
    } else {
      ElMessage.error(res.data.message || "保存失败");
    }
  } catch {
    ElMessage.error("保存失败");
  }
};
/**
 * 头像上传成功回调
 */
const handleAvatarSuccess = (res) => {
  if (res.code === 200) {
    user.value.avatar = res.data;
    // 更新 localStorage 中的用户头像
    updateUserInStorage({ avatar: res.data });
    ElMessage.success("头像更新成功");
  }
};
/**
 * 头像上传前的校验
 */
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith("image/");
  if (!isImage) ElMessage.error("请上传图片文件");
  return isImage;
};
/**
 * 获取头像完整 URL（若为相对路径则原样返回）
 */
const getAvatarUrl = (path) => {
  if (!path) return "";
  return path.startsWith("http") ? path : path;
};
// ============================================================
// 加载各类列表数据
// ============================================================
const loadFavorites = async () => {
  loadingFavorites.value = true;
  try {
    const res = await axios.get("/favorites/list");
    if (res.data.code === 200) {
      favorites.value = res.data.data.records || [];
    }
  } finally {
    loadingFavorites.value = false;
  }
};
const loadReviews = async () => {
  loadingReviews.value = true;
  try {
    const res = await axios.get("/user/reviews");
    if (res.data.code === 200) {
      reviews.value = res.data.data?.records || res.data.data || [];
    }
  } finally {
    loadingReviews.value = false;
  }
};
const loadSuggestions = async () => {
  loadingSuggestions.value = true;
  try {
    const res = await axios.get("/suggestion/my");
    if (res.data.code === 200) {
      suggestions.value = res.data.data?.records || res.data.data || [];
    }
  } finally {
    loadingSuggestions.value = false;
  }
};
const loadUserFeedbacks = async () => {
  loadingFeedbacks.value = true;
  try {
    const res = await axios.get("/feedback/user");
    if (res.data.code === 200) {
      userFeedbacks.value = res.data.data?.records || res.data.data || [];
    }
  } finally {
    loadingFeedbacks.value = false;
  }
};
const loadOrders = async () => {
  loadingOrders.value = true;
  try {
    const res = await axios.get("/orders/my");
    if (res.data.code === 200) {
      orders.value = res.data.data?.records || res.data.data || [];
    }
  } finally {
    loadingOrders.value = false;
  }
};
const loadReservations = async () => {
  loadingReservations.value = true;
  try {
    const res = await axios.get("/reservations/my");
    if (res.data.code === 200) {
      reservations.value = res.data.data?.records || res.data.data || [];
    }
  } finally {
    loadingReservations.value = false;
  }
};
// ============================================================
// 列表项操作函数
// ============================================================

/**
 * 取消收藏
 */
const removeFavorite = async (id) => {
  try {
    await axios.delete(`/favorites/${id}`);
    ElMessage.success("已取消收藏");
    loadFavorites();
  } catch {
    ElMessage.error("操作失败");
  }
};
/**
 * 删除评论
 */
const deleteReview = async (id) => {
  try {
    await axios.delete(`/reviews/${id}`);
    ElMessage.success("评论已删除");
    loadReviews();
  } catch {
    ElMessage.error("删除失败");
  }
};
/**
 * 取消预约（状态设为 3-已取消）
 */
const cancelReservation = async (id) => {
  try {
    await axios.put(`/reservations/${id}/status`, null, {
      params: { status: 3 },
    });
    ElMessage.success("预约已取消");
    loadReservations();
  } catch (error) {
    ElMessage.error(error.response?.data?.message || "操作失败");
  }
};

const changePassword = async () => {
  try {
    await passwordFormRef.value.validate();
    const res = await axios.put("/user/password", {
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    });
    if (res.data.code === 200) {
      ElMessage.success("密码修改成功，请重新登录");
      showChangePasswordDialog.value = false;
      passwordForm.oldPassword = "";
      passwordForm.newPassword = "";
      passwordForm.confirmPassword = "";
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      localStorage.removeItem("refreshToken");
      router.push("/login");
    } else {
      ElMessage.error(res.data.message || "修改失败");
    }
  } catch (error) {
    if (error.name === "ValidateError") {
      return;
    }
    ElMessage.error(error.response?.data?.message || "修改失败");
  }
};
const loadFilters = async () => {
  try {
    const [cityRes, cuisineRes] = await Promise.all([
      axios.get("/restaurants/cities"),
      axios.get("/restaurants/cuisines"),
    ]);
    cities.value = cityRes.data.data || [];
    cuisines.value = cuisineRes.data.data || [];
  } catch (e) {
    console.error("加载筛选选项失败", e);
    cities.value = [
      "北京",
      "上海",
      "广州",
      "深圳",
      "天津",
      "成都",
      "杭州",
      "长沙",
      "西安",
      "哈尔滨",
      "乌鲁木齐",
    ];
    cuisines.value = [
      "北京菜",
      "火锅",
      "川菜",
      "粤菜",
      "西北菜",
      "日料",
      "湘菜",
      "浙菜",
      "东北菜",
    ];
  }
};

const goToRestaurant = (id) => router.push(`/restaurant/${id}`);
const goToRoute = (route) => router.push(route);
// 时间格式化
const formatTime = (time) =>
  time ? new Date(time).toLocaleString("zh-CN", { hour12: false }) : "";
const formatTimeShort = (time) =>
  time ? new Date(time).toLocaleDateString("zh-CN") : "";
const formatDate = (date) => {
  if (!date) return "";
  return new Date(date).toLocaleDateString("zh-CN");
};

// 订单状态标签类型
const getOrderStatusType = (status) => {
  const map = { 0: "warning", 1: "success", 2: "info", 3: "danger" };
  return map[status] || "info";
};
// 预约状态标签类型
const getReservationStatusType = (status) => {
  switch (status) {
    case 0:
      return "warning";
    case 1:
      return "success";
    case 2:
      return "info";
    case 3:
      return "danger";
    default:
      return "default";
  }
};
// 预约状态文本
const getReservationStatusText = (status) => {
  switch (status) {
    case 0:
      return "待确认";
    case 1:
      return "已确认";
    case 2:
      return "已完成";
    case 3:
      return "已取消";
    default:
      return "未知";
  }
};
// 格式化金额
const formatMoney = (value) => {
  if (!value) return "0.00";
  return Number(value).toFixed(2);
};
// ============================================================
// 加载图表数据并初始化图表
// ============================================================

/**
 * 加载口味偏好数据（饼图）
 */
const loadTasteData = async () => {
  loadingTaste.value = true;
  try {
    const res = await axios.get("/user/stats/taste");
    if (res.data.code === 200) {
      tasteData.value = res.data.data || [];
    }
  } catch (e) {
    console.error("加载口味数据失败", e);
    // 降级模拟数据
    tasteData.value = [
      { name: "辣", value: 35, percent: 35 },
      { name: "甜", value: 20, percent: 20 },
      { name: "清淡", value: 15, percent: 15 },
      { name: "酸", value: 10, percent: 10 },
      { name: "咸鲜", value: 12, percent: 12 },
      { name: "麻辣", value: 8, percent: 8 },
    ];
  } finally {
    loadingTaste.value = false;
    nextTick(initTasteChart);
  }
};
/**
 * 加载雷达图数据（菜系偏好）
 * @param {number} days - 统计天数（7 或 30）
 */
const loadRadarData = async (days = 30) => {
  loadingRadar.value = true;
  try {
    const res = await axios.get("/user/stats/cuisine", { params: { days } });
    if (res.data.code === 200) {
      radarData.value = res.data.data || { indicators: [], values: [] };
    }
  } catch (e) {
    console.error("加载雷达数据失败", e);
    radarData.value = {
      indicators: ["川菜", "粤菜", "日料", "火锅", "烘焙", "小吃", "西餐"],
      values:
        days === 7
          ? [85, 50, 65, 95, 30, 45, 25]
          : [80, 60, 70, 90, 40, 55, 30],
    };
  } finally {
    loadingRadar.value = false;
    nextTick(() => {
      if (radarChart) {
        updateRadarChart();
      } else {
        initRadarChart();
      }
    });
  }
};
/**
 * 雷达图时间范围切换
 */
const onRangeChange = (val) => {
  loadRadarData(parseInt(val));
};
/**
 * 加载消费频次趋势数据（折线图）
 */
const loadConsumeData = async () => {
  loadingConsume.value = true;
  try {
    const res = await axios.get("/user/stats/consume");
    if (res.data.code === 200) {
      consumeData.value = res.data.data || {
        dates: [],
        values: [],
        peakDate: "",
        peakLabel: "",
        lowTip: "",
      };
    }
  } catch (e) {
    console.error("加载消费数据失败", e);
  } finally {
    loadingConsume.value = false;
    nextTick(initConsumeChart);
  }
};
/**
 * 加载饮食开销分布数据（饼图）
 */
const loadExpenseData = async () => {
  loadingExpense.value = true;
  try {
    const res = await axios.get("/user/stats/expense");
    if (res.data.code === 200) {
      expenseData.value = res.data.data || [];
    }
  } catch (e) {
    console.error("加载开销数据失败", e);
    // 降级模拟数据
    expenseData.value = [
      { name: "正餐", value: 1200 },
      { name: "奶茶甜品", value: 350 },
      { name: "夜宵", value: 200 },
      { name: "小吃", value: 150 },
      { name: "外卖", value: 400 },
      { name: "堂食", value: 300 },
    ];
  } finally {
    loadingExpense.value = false;
    nextTick(initExpenseChart);
  }
};
/**
 * 加载汇总信息（用于展示总支出等）
 */
const loadSummary = async () => {
  try {
    const res = await axios.get("/user/stats/summary");
    if (res.data.code === 200) {
      summaryData.value = res.data.data || {
        newTryCuisine: "西餐",
        totalExpense: 0,
        topCategory: "正餐",
      };
    }
  } catch (e) {
    console.error("加载汇总数据失败", e);
  }
};
// ============================================================
// 图表初始化函数
// ============================================================

/**
 * 初始化口味偏好饼图
 */
const initTasteChart = () => {
  if (!tasteChartRef.value) return;
  // 若容器尺寸为0，跳过（可能尚未渲染完成）
  if (
    tasteChartRef.value.clientWidth === 0 ||
    tasteChartRef.value.clientHeight === 0
  )
    return;
  if (tasteChart) {
    tasteChart.dispose();
    tasteChart = null;
  }
  tasteChart = echarts.init(tasteChartRef.value);
  const data = tasteData.value.map((item) => ({
    name: item.name,
    value: item.value,
    itemStyle: {
      color:
        {
          辣: "#e74c3c",
          甜: "#f39c12",
          清淡: "#27ae60",
          酸: "#3498db",
          咸鲜: "#8e44ad",
          麻辣: "#c0392b",
        }[item.name] || "#e67e22",
    },
  }));
  const option = {
    tooltip: {
      trigger: "item",
      formatter: (params) => {
        return `<div style="font-weight:bold;color:${params.color}">${params.name}</div>
                <div>占比：${params.percent}%</div>
                <div style="color:#e67e22">推荐：${getTasteRecommend(params.name)}</div>`;
      },
    },
    legend: {
      orient: "vertical",
      right: 10,
      top: "center",
      textStyle: { fontSize: 12 },
    },
    series: [
      {
        name: "口味偏好",
        type: "pie",
        radius: ["40%", "70%"],
        center: ["40%", "50%"],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 8,
          borderColor: "#fff",
          borderWidth: 2,
        },
        label: { show: false },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: "bold",
          },
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: "rgba(0, 0, 0, 0.4)",
          },
        },
        data: data,
      },
    ],
  };
  tasteChart.setOption(option);
  // 点击饼图跳转到搜索页并传递口味参数
  tasteChart.on("click", (params) => {
    router.push(`/search?flavor=${encodeURIComponent(params.name)}`);
  });
};
/**
 * 初始化雷达图
 */
const initRadarChart = () => {
  if (!radarChartRef.value) return;
  if (
    radarChartRef.value.clientWidth === 0 ||
    radarChartRef.value.clientHeight === 0
  )
    return;
  if (radarChart) {
    radarChart.dispose();
    radarChart = null;
  }
  radarChart = echarts.init(radarChartRef.value);
  updateRadarChart();
};
/**
 * 更新雷达图（数据变化时调用）
 */
const updateRadarChart = () => {
  if (!radarChart) return;
  const indicators = radarData.value.indicators || [
    "川菜",
    "粤菜",
    "日料",
    "火锅",
    "烘焙",
    "小吃",
    "西餐",
  ];
  const values = radarData.value.values || [80, 60, 70, 90, 40, 55, 30];
  const option = {
    tooltip: { trigger: "item" },
    radar: {
      indicator: indicators.map((name) => ({ name, max: 100 })),
      center: ["50%", "55%"],
      radius: "65%",
      axisName: {
        color: "#2c3e50",
        fontSize: 12,
      },
      splitArea: {
        areaStyle: {
          color: [
            "rgba(243, 156, 18, 0.05)",
            "rgba(243, 156, 18, 0.1)",
            "rgba(243, 156, 18, 0.15)",
            "rgba(243, 156, 18, 0.2)",
          ],
        },
      },
    },
    series: [
      {
        type: "radar",
        data: [
          {
            value: values,
            name: "菜系偏好",
            areaStyle: {
              color: "rgba(230, 126, 34, 0.3)",
            },
            lineStyle: {
              color: "#e67e22",
              width: 2,
            },
            itemStyle: {
              color: "#e67e22",
            },
          },
        ],
      },
    ],
  };
  radarChart.setOption(option);
};
/**
 * 初始化消费频次趋势折线图
 */
const initConsumeChart = () => {
  if (!consumeChartRef.value) return;
  if (
    consumeChartRef.value.clientWidth === 0 ||
    consumeChartRef.value.clientHeight === 0
  )
    return;
  if (consumeChart) {
    consumeChart.dispose();
    consumeChart = null;
  }
  consumeChart = echarts.init(consumeChartRef.value);
  const dates = consumeData.value.dates || [];
  const values = consumeData.value.values || [];
  if (dates.length === 0) {
    // 若数据为空，生成模拟数据
    const now = new Date();
    for (let i = 29; i >= 0; i--) {
      const d = new Date(now);
      d.setDate(d.getDate() - i);
      dates.push(`${d.getMonth() + 1}/${d.getDate()}`);
      values.push(Math.floor(Math.random() * 5) + 1);
    }
    consumeData.value.dates = dates;
    consumeData.value.values = values;
  }
  const option = {
    tooltip: {
      trigger: "axis",
      formatter: (params) => {
        const val = params[0].value;
        return `${params[0].name}<br/>用餐次数：${val}次`;
      },
    },
    grid: {
      left: "3%",
      right: "4%",
      bottom: "3%",
      top: "10%",
      containLabel: true,
    },
    xAxis: {
      type: "category",
      boundaryGap: false,
      data: dates,
      axisLabel: { fontSize: 10, interval: 4 },
    },
    yAxis: {
      type: "value",
      name: "次数",
      min: 0,
      max: 6,
    },
    series: [
      {
        name: "消费频次",
        type: "line",
        smooth: true,
        data: values,
        lineStyle: { color: "#e67e22", width: 2 },
        areaStyle: {
          color: {
            type: "linear",
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: "rgba(230, 126, 34, 0.4)" },
              { offset: 1, color: "rgba(230, 126, 34, 0.05)" },
            ],
          },
        },
        itemStyle: { color: "#e67e22" },
        markPoint: {
          data: [
            { type: "max", name: "峰值", itemStyle: { color: "#e74c3c" } },
          ],
          symbolSize: 40,
          label: { fontSize: 10 },
        },
      },
    ],
  };
  consumeChart.setOption(option);
};
/**
 * 初始化饮食开销分布饼图
 */
const initExpenseChart = () => {
  if (!expenseChartRef.value) return;
  if (
    expenseChartRef.value.clientWidth === 0 ||
    expenseChartRef.value.clientHeight === 0
  )
    return;
  if (expenseChart) {
    expenseChart.dispose();
    expenseChart = null;
  }
  expenseChart = echarts.init(expenseChartRef.value);
  const data =
    expenseData.value.length > 0
      ? expenseData.value
      : [
          { name: "正餐", value: 1200 },
          { name: "奶茶甜品", value: 350 },
          { name: "夜宵", value: 200 },
          { name: "小吃", value: 150 },
          { name: "外卖", value: 400 },
          { name: "堂食", value: 300 },
        ];
  const colors = [
    "#e67e22",
    "#f39c12",
    "#e74c3c",
    "#27ae60",
    "#3498db",
    "#8e44ad",
  ];
  const option = {
    tooltip: {
      trigger: "item",
      formatter: (params) => {
        return `<div style="font-weight:bold">${params.name}</div>
                <div>¥${params.value}（${params.percent}%）</div>`;
      },
    },
    legend: {
      orient: "horizontal",
      bottom: 5,
      textStyle: { fontSize: 11 },
    },
    series: [
      {
        name: "开销分布",
        type: "pie",
        radius: ["35%", "55%"],
        center: ["50%", "45%"],
        roseType: "area",
        itemStyle: {
          borderRadius: 5,
          borderColor: "#fff",
          borderWidth: 2,
        },
        label: {
          show: true,
          formatter: "{b}\n¥{c}",
          fontSize: 11,
        },
        data: data.map((d, i) => ({
          ...d,
          itemStyle: { color: colors[i % colors.length] },
        })),
      },
    ],
  };
  expenseChart.setOption(option);
};
// ============================================================
// 窗口 resize 处理
// ============================================================
const handleResize = () => {
  tasteChart?.resize();
  radarChart?.resize();
  consumeChart?.resize();
  expenseChart?.resize();
};
// 图表初始化定时器引用（用于组件卸载时清理）
let chartInitTimer = null;

/**
 * 所有图表初始化的入口（延迟执行确保 DOM 渲染完成）
 */
const initAllCharts = () => {
  chartInitTimer = setTimeout(() => {
    initTasteChart();
    initRadarChart();
    initConsumeChart();
    initExpenseChart();
  }, 300);
};
// ============================================================
// 生命周期钩子
// ============================================================
onMounted(async () => {
  await loadProfile();
  await Promise.all([
    loadFavorites(),
    loadReviews(),
    loadSuggestions(),
    loadUserFeedbacks(),
    loadOrders(),
    loadReservations(),
    loadTasteData(),
    loadRadarData(30),
    loadConsumeData(),
    loadExpenseData(),
    loadSummary(),
    loadFilters(),
  ]);
  // 3. 等待 DOM 更新后初始化图表
  await nextTick();
  initAllCharts();
  // 4. 窗口大小变化时自适应
  window.addEventListener("resize", handleResize);
});

// 组件卸载时清理资源，防止内存泄漏
onBeforeUnmount(() => {
  // 清理图表初始化定时器
  if (chartInitTimer) {
    clearTimeout(chartInitTimer);
    chartInitTimer = null;
  }
  // 移除窗口 resize 事件监听
  window.removeEventListener("resize", handleResize);
  // 销毁图表实例
  tasteChart?.dispose();
  radarChart?.dispose();
  consumeChart?.dispose();
  expenseChart?.dispose();
});
</script>

<style>
:root {
  --primary-color: #e67e22;
  --primary-light: #f5d7b8;
  --primary-dark: #d35400;
  --success-color: #27ae60;
  --warning-color: #f39c12;
  --danger-color: #e74c3c;
  --info-color: #3498db;
  --text-primary: #2c3e50;
  --text-secondary: #666;
  --text-muted: #999;
  --bg-primary: #ffffff;
  --bg-secondary: #f8f9fa;
  --bg-card: #ffffff;
  --border-color: #e9ecef;
  --border-light: #f5f5f5;
  --shadow-sm: 0 2px 8px rgba(0, 0, 0, 0.06);
  --shadow-md: 0 4px 16px rgba(0, 0, 0, 0.08);
  --shadow-lg: 0 8px 24px rgba(0, 0, 0, 0.1);
  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 16px;
  --radius-full: 50%;
  --spacing-xs: 4px;
  --spacing-sm: 8px;
  --spacing-md: 16px;
  --spacing-lg: 24px;
  --spacing-xl: 32px;
  --spacing-xxl: 48px;
  --font-xs: 12px;
  --font-sm: 13px;
  --font-md: 14px;
  --font-lg: 16px;
  --font-xl: 18px;
  --font-xxl: 24px;
}
</style>

<style scoped>
.profile-page {
  padding: var(--spacing-xl);
  height: calc(100vh - 60px);
  display: flex;
  gap: var(--spacing-xl);
  overflow: hidden;
  background: linear-gradient(135deg, #faf5f0 0%, #fff9f4 100%);
}

.profile-left {
  width: 340px;
  flex-shrink: 0;
}

.profile-card {
  height: 100%;
  padding: var(--spacing-lg);
  overflow-y: auto;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-md);
  transition: all 0.3s ease;
}

.profile-card:hover {
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.profile-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
  min-width: 0;
  overflow-y: auto;
}

.content-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--spacing-lg);
}

.charts-section {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--spacing-lg);
}

.content-card {
  padding: var(--spacing-lg);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  transition: all 0.3s ease;
}

.content-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-3px);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-lg);
  padding-bottom: var(--spacing-sm);
  border-bottom: 2px solid var(--border-light);
}

.card-header h3 {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-primary);
  font-weight: 600;
  letter-spacing: 0.5px;
}

.card-count {
  background: linear-gradient(135deg, #fff5eb 0%, #ffe8d6 100%);
  color: var(--primary-color);
  font-size: var(--font-xs);
  font-weight: 700;
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: 20px;
  box-shadow: 0 1px 3px rgba(230, 126, 34, 0.2);
}

.card-content {
  max-height: 240px;
  overflow-y: auto;
  padding-right: var(--spacing-sm);
}

.card-content::-webkit-scrollbar {
  width: 4px;
}

.card-content::-webkit-scrollbar-track {
  background: var(--border-light);
  border-radius: 2px;
}

.card-content::-webkit-scrollbar-thumb {
  background: var(--primary-light);
  border-radius: 2px;
}

.empty {
  text-align: center;
  color: var(--text-muted);
  padding: var(--spacing-xxl) 0;
  font-size: var(--font-sm);
  background: var(--bg-secondary);
  border-radius: var(--radius-md);
}

.list-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--spacing-md) var(--spacing-sm);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.list-item:last-child {
  border-bottom: none;
}

.list-item:hover {
  background: var(--bg-secondary);
  padding-left: var(--spacing-md);
}

.item-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.item-info:hover {
  color: var(--primary-color);
}

.item-name {
  font-size: var(--font-sm);
  font-weight: 500;
  color: var(--text-primary);
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.item-desc {
  font-size: var(--font-xs);
  color: var(--text-muted);
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 2px;
}

.item-tag {
  font-size: var(--font-xs);
  color: var(--text-muted);
  margin-right: var(--spacing-sm);
}

.order-item {
  padding: var(--spacing-md);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.order-item:last-child {
  border-bottom: none;
}

.order-item:hover {
  background: var(--bg-secondary);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-xs);
}

.order-restaurant {
  font-size: var(--font-sm);
  font-weight: 600;
  color: var(--text-primary);
}

.order-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-amount {
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--primary-color);
}

.order-time {
  font-size: var(--font-xs);
  color: var(--text-muted);
}

.reservation-item {
  padding: var(--spacing-md);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.reservation-item:last-child {
  border-bottom: none;
}

.reservation-item:hover {
  background: var(--bg-secondary);
}

.reservation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-xs);
}

.reservation-restaurant {
  font-size: var(--font-sm);
  font-weight: 600;
  color: var(--text-primary);
}

.reservation-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.reservation-date {
  font-size: var(--font-sm);
  color: var(--text-secondary);
}

.reservation-people {
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.more-link {
  text-align: center;
  color: var(--primary-color);
  font-size: var(--font-xs);
  font-weight: 500;
  padding: var(--spacing-md) 0;
  cursor: pointer;
  transition: all 0.2s ease;
  letter-spacing: 1px;
}

.more-link:hover {
  text-decoration: none;
  color: var(--primary-dark);
  transform: translateX(4px);
}

.chart-card {
  padding: var(--spacing-lg);
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  transition: all 0.3s ease;
}

.chart-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--spacing-md);
  padding-bottom: var(--spacing-sm);
  border-bottom: 2px solid var(--border-light);
}

.chart-header h3 {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--primary-color);
  font-weight: 600;
  letter-spacing: 0.5px;
}

.chart-desc {
  margin: var(--spacing-xs) 0 0 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}

.time-switch {
  flex-shrink: 0;
}

.time-switch :deep(.el-radio-button__inner) {
  border-radius: 20px !important;
  padding: 4px 12px;
}

.time-switch
  :deep(.el-radio-button__orig-radio:checked + .el-radio-button__inner) {
  background: linear-gradient(
    135deg,
    var(--primary-color) 0%,
    var(--primary-dark) 100%
  );
  border-color: var(--primary-color);
}

.chart-container {
  flex: 1;
  min-height: 200px;
  width: 100%;
}

.chart-container.radar {
  min-height: 200px;
}

.chart-container.expense {
  min-height: 180px;
}

.expense-summary {
  padding: var(--spacing-md) 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  text-align: center;
  border-top: 1px solid var(--border-light);
  margin-top: var(--spacing-sm);
}

.total-expense strong {
  color: var(--primary-color);
  font-size: var(--font-xl);
  font-weight: 700;
}

.avatar-section {
  text-align: center;
  margin-bottom: var(--spacing-xl);
  padding-bottom: var(--spacing-lg);
  border-bottom: 1px solid var(--border-light);
}

.avatar-uploader .el-upload {
  border: 3px dashed var(--border-color);
  border-radius: var(--radius-full);
  cursor: pointer;
  width: 100px;
  height: 100px;
  line-height: 100px;
  text-align: center;
  margin: 0 auto var(--spacing-md);
  overflow: hidden;
  transition: all 0.3s ease;
  background: var(--bg-secondary);
}

.avatar-uploader .el-upload:hover {
  border-color: var(--primary-color);
  transform: scale(1.05);
  box-shadow: 0 8px 24px rgba(230, 126, 34, 0.2);
}

.avatar-uploader .avatar {
  width: 100px;
  height: 100px;
  border-radius: var(--radius-full);
  object-fit: cover;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.avatar-uploader-icon {
  font-size: 32px;
  color: var(--text-muted);
}

.avatar-section h2 {
  margin: 0 0 var(--spacing-xs) 0;
  font-size: var(--font-xl);
  color: var(--text-primary);
  font-weight: 600;
}

.avatar-section p {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.info-form {
  margin-bottom: var(--spacing-lg);
}

.info-form :deep(.el-form-item) {
  margin-bottom: var(--spacing-md);
}

.info-form :deep(.el-form-item__label) {
  color: var(--text-secondary);
  font-weight: 500;
}

.info-form :deep(.el-select__wrapper) {
  border-radius: var(--radius-md);
  border-color: var(--border-color);
}

.info-form :deep(.el-select__wrapper:hover) {
  border-color: var(--primary-color);
}

.info-form :deep(.el-button--primary) {
  width: 100%;
  border-radius: var(--radius-md);
  height: 40px;
  font-weight: 600;
  background: linear-gradient(
    135deg,
    var(--primary-color) 0%,
    var(--primary-dark) 100%
  );
  border: none;
  transition: all 0.3s ease;
}

.info-form :deep(.el-button--primary:hover) {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(230, 126, 34, 0.3);
}
.favorites-section {
  margin-top: var(--spacing-lg);
  padding-top: var(--spacing-lg);
  border-top: 1px solid var(--border-light);
}

.favorites-section h3 {
  margin: 0 0 var(--spacing-md) 0;
  font-size: var(--font-lg);
  color: var(--text-primary);
  font-weight: 600;
}

.favorites-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--spacing-md) var(--spacing-sm);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.favorites-item:last-child {
  border-bottom: none;
}

.favorites-item:hover {
  background: var(--bg-secondary);
}

.favorites-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.favorites-info:hover {
  color: var(--primary-color);
}

.favorites-name {
  font-size: var(--font-sm);
  font-weight: 500;
  color: var(--text-primary);
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.favorites-tag {
  font-size: var(--font-xs);
  color: var(--text-muted);
}

:deep(.el-button--danger.is-plain) {
  border-color: rgba(231, 76, 60, 0.3);
  color: var(--danger-color);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

:deep(.el-button--danger.is-plain:hover) {
  background: rgba(231, 76, 60, 0.1);
  border-color: var(--danger-color);
}

:deep(.el-button--text) {
  color: var(--text-muted);
  transition: all 0.2s ease;
}

:deep(.el-button--text:hover) {
  color: var(--primary-color);
}

@media (max-width: 1400px) {
  .content-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 1200px) {
  .profile-page {
    flex-direction: column;
    height: auto;
    overflow-y: auto;
  }
  .profile-left {
    width: 100%;
  }
  .profile-card {
    height: auto;
  }
  .content-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .charts-section {
    grid-template-columns: 1fr;
  }
  .chart-card {
    height: 350px;
  }
}

@media (max-width: 768px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
  .profile-page {
    padding: var(--spacing-md);
  }
}
.dialog-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--spacing-lg);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.dialog-item:last-child {
  border-bottom: none;
}

.dialog-item:hover {
  background: var(--bg-secondary);
}

.dialog-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.dialog-info:hover .dialog-name {
  color: var(--primary-color);
}

.dialog-name {
  font-size: var(--font-md);
  font-weight: 500;
  color: var(--text-primary);
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.dialog-comment {
  font-size: var(--font-sm);
  color: var(--text-muted);
  margin-top: 8px;
  line-height: 1.5;
  word-break: break-all;
}

.dialog-tag {
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.dialog-reply {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  margin-top: var(--spacing-sm);
  padding: var(--spacing-md);
  background: var(--bg-secondary);
  border-radius: var(--radius-md);
  border-left: 3px solid var(--primary-color);
}

.dialog-order-item {
  padding: var(--spacing-lg);
  border-bottom: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}

.dialog-order-item:last-child {
  border-bottom: none;
}

.dialog-order-item:hover {
  background: var(--bg-secondary);
}

.dialog-order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-xs);
}

.dialog-order-restaurant {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-primary);
}

.dialog-order-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dialog-order-amount {
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--primary-color);
}

.dialog-order-time {
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.dialog-reservation-info {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  margin-top: var(--spacing-xs);
}

:deep(.profile-dialog) {
  border-radius: var(--radius-lg);
  overflow: hidden;
}

:deep(.profile-dialog .el-dialog__header) {
  background: linear-gradient(
    135deg,
    var(--primary-color) 0%,
    var(--primary-dark) 100%
  );
  padding: var(--spacing-lg);
}

:deep(.profile-dialog .el-dialog__title) {
  color: #fff;
  font-weight: 600;
  font-size: var(--font-lg);
}

:deep(.profile-dialog .el-dialog__headerbtn) {
  color: rgba(255, 255, 255, 0.8);
}

:deep(.profile-dialog .el-dialog__headerbtn:hover) {
  color: #fff;
}

:deep(.profile-dialog .el-dialog__body) {
  padding: var(--spacing-lg);
}
</style>
