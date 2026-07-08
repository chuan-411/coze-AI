<!--
  ================================================================
  AI 智能助手页面（豆包式布局）
  功能：
    1. 左侧边栏：历史对话列表 + 快捷功能切换（美食推荐/路线规划/预算测算/避雷测评）
    2. 右侧主区域：展示首页（词云、快速开始、推荐卡片）或聊天界面（ChatBox）
    3. 词云点击触发 AI 推荐弹窗
    4. 推荐卡片（盲盒式翻转效果）展示随机餐厅推荐
    5. 快速开始按钮一键发起对话
    6. 历史对话的保存与加载（localStorage）
    7. 与后端 AI 接口交互（词云、推荐、关键词推荐）
  依赖：
    - Vue 3 组合式 API
    - Element Plus（部分组件）
    - Axios 请求库
    - 路由（Vue Router）
    - 子组件 ChatBox（负责具体聊天逻辑）
  ================================================================
-->
<template>
  <!-- 整个页面采用 flex 布局，左侧边栏 + 右侧主内容 -->
  <div class="ai-page chat-page">
    <!-- ==========================================================
       左侧菜单栏
       - 标题 + 新对话按钮
       - 历史对话列表（支持点击加载）
       - 快捷功能网格（四个智能体切换）
       - 底部清空记录按钮
       ========================================================== -->
    <div class="chat-sidebar">
      <div class="sidebar-header">
        <h3>美食助手</h3>
      </div>
      <!-- 开启新对话按钮 -->
      <div class="new-chat-btn" @click="newChat">
        <span class="new-chat-icon">➕</span>
        <span class="new-chat-text">开启新对话</span>
      </div>
      <!-- 历史对话列表 -->
      <div class="sidebar-section">
        <div class="section-title">历史对话</div>
        <div class="history-list">
          <div
            v-for="(history, idx) in chatHistory"
            :key="idx"
            class="history-item"
            :class="{ active: idx === activeHistory }"
            @click="selectHistory(idx)"
          >
            <span class="history-icon">💬</span>
            <span class="history-text">{{ history.title || "历史对话" }}</span>
          </div>
          <div v-if="chatHistory.length === 0" class="empty-history">
            暂无历史记录
          </div>
        </div>
      </div>
      <!-- 快捷功能（智能体切换） -->
      <div class="sidebar-section">
        <div class="section-title">快捷功能</div>
        <div class="function-list">
          <div
            v-for="func in functions"
            :key="func.value"
            class="function-item"
            :class="{ active: selectedBot === func.value }"
            @click="selectBot(func.value)"
          >
            <span class="func-icon">{{ func.icon }}</span>
            <span class="func-text">{{ func.label }}</span>
            <span v-if="selectedBot === func.value" class="func-check">✅</span>
          </div>
        </div>
      </div>
      <!-- 底部清空 -->
      <div class="sidebar-footer">
        <div class="clear-btn" @click="clearHistory">🗑️ 清空记录</div>
      </div>
    </div>

    <!-- ==========================================================
         右侧主区域
         - 顶部标题栏（当前智能体名称 + 返回首页按钮）
         - 内容区（首页 / 聊天框）
         ========================================================== -->
    <div class="chat-main">
      <div class="chat-header">
        <div class="header-left">
          <span class="chat-avatar">🤖</span>
          <div class="chat-info">
            <h2>{{ currentBotLabel }}</h2>
            <span class="chat-status">在线</span>
          </div>
        </div>
        <div class="header-right">
          <button class="back-home-btn" @click="showHome = true">
            🏠 返回
          </button>
        </div>
      </div>

      <!-- 聊天内容区域（滚动容器） -->
      <div class="chat-content">
        <!-- 首页视图（词云 + 快速开始 + 推荐卡片） -->
        <div v-if="showHome" class="chat-home">
          <!-- 美食词云区 -->
          <div class="word-cloud-section">
            <div class="section-header">
              <h2>🎯 今日灵感 · 美食词云</h2>
            </div>
            <div class="word-cloud-bowl">
              <div class="bowl-shape">
                <span
                  v-for="(word, idx) in wordCloud"
                  :key="idx"
                  class="word-item"
                  :style="getWordStyle(idx)"
                  @click="handleWordClick(word.text)"
                  >{{ word.text }}</span
                >
              </div>
              <div class="bowl-base"></div>
            </div>
          </div>

          <!-- 快速开始按钮（前3个） -->
          <div class="quick-start-section">
            <div class="quick-start-grid">
              <button
                v-for="(suggestion, idx) in quickStarts.slice(0, 3)"
                :key="idx"
                class="quick-start-btn"
                @click="sendQuickStart(suggestion)"
              >
                {{ suggestion }}
              </button>
            </div>
          </div>

          <!-- 为您推荐（盲盒卡片） -->
          <div class="recommend-section">
            <div class="section-header">
              <h2>❤️ 为您推荐</h2>
              <div class="section-right">
                <span class="section-tip">点击卡片翻转查看惊喜推荐</span>
                <button class="refresh-btn" @click="refreshRecommendations">
                  不满意？刷新一下试试 🔄
                </button>
              </div>
            </div>
            <div class="blind-box-grid">
              <div
                v-for="item in recommendations.slice(0, 4)"
                :key="item.id"
                class="blind-box"
                :class="{ flipped: flippedCards.includes(item.id) }"
                @click="toggleCard(item.id)"
              >
                <div class="card-inner">
                  <!-- 卡片背面（未翻转时显示） -->
                  <div class="card-face card-back">
                    <div class="back-icon">🎁</div>
                    <div class="back-text">点击开启</div>
                    <div class="match-tag" :class="item.matchType">
                      {{
                        item.matchType === "hot" ? "🔥 高度匹配" : "💧 新品尝试"
                      }}
                    </div>
                  </div>
                  <!-- 卡片正面（翻转后显示） -->
                  <div class="card-face card-front">
                    <div class="card-image-wrap">
                      <img
                        :src="getImage(item)"
                        :alt="item.dishName"
                        class="card-image"
                      />
                      <span class="match-bar" :class="item.matchType"></span>
                    </div>
                    <div class="card-content">
                      <div class="card-header">
                        <span class="card-cuisine">{{ item.cuisine }}</span>
                        <span class="card-rating">★ {{ item.rating }}</span>
                      </div>
                      <h3 class="card-title">{{ item.dishName }}</h3>
                      <p class="card-restaurant">{{ item.restaurantName }}</p>
                      <div class="card-price">¥{{ item.dishPrice }}/人</div>
                      <button
                        class="view-detail-btn"
                        @click.stop="goDetail(item.id)"
                      >
                        查看详情
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 聊天组件（当 showHome 为 false 时显示） -->
        <ChatBox
          v-else
          ref="chatBoxRef"
          :bot-type="selectedBot"
          :initial-message="initialMessage"
        />
      </div>
    </div>
  </div>

  <!-- ==========================================================
       词云点击后的推荐弹窗（Modal）
       点击词云 → 请求 AI 推荐 → 展示推荐的餐厅信息
       ========================================================== -->
  <transition name="modal">
    <div
      v-if="recommendModal"
      class="modal-overlay"
      @click="recommendModal = false"
    >
      <div class="modal-content" @click.stop>
        <button class="modal-close" @click="recommendModal = false">✕</button>
        <div v-if="recommendLoading" class="modal-loading">
          <span class="loading-icon">⏳</span>
          <span>AI 正在为您寻找美味...</span>
        </div>
        <div v-else-if="recommendData" class="recommend-detail">
          <img
            :src="getImage(recommendData.restaurant)"
            :alt="recommendData.restaurant.name"
            class="recommend-img"
          />
          <div class="recommend-info">
            <div class="recommend-header">
              <span class="recommend-tag">✨ AI 推荐</span>
              <span class="recommend-rating"
                >★ {{ recommendData.restaurant.rating }}</span
              >
            </div>
            <h3 class="recommend-restaurant">
              {{ recommendData.restaurant.name }}
            </h3>
            <div class="recommend-tags">
              <el-tag size="small" type="warning">{{
                recommendData.restaurant.cuisine
              }}</el-tag>
              <el-tag size="small" type="info">{{
                recommendData.restaurant.city
              }}</el-tag>
            </div>
            <div class="recommend-dish">
              <h4>🍽️ 推荐菜品</h4>
              <div class="dish-name">{{ recommendData.dishName }}</div>
              <div class="dish-price">¥{{ recommendData.dishPrice }}</div>
            </div>
            <p class="recommend-reason">{{ recommendData.reason }}</p>
            <button
              class="go-detail-btn"
              @click="goDetail(recommendData.restaurant.id)"
            >
              查看餐厅详情
            </button>
          </div>
        </div>
      </div>
    </div>
  </transition>
</template>

<script setup>
/**
 * 该脚本使用 Vue 3 组合式 API（<script setup>）
 * 主要功能：
 *   - 智能体切换（四种模式）
 *   - 词云、推荐卡片、快速开始的数据加载与交互
 *   - 历史对话的存储与加载（localStorage）
 *   - 弹窗展示 AI 推荐结果
 *   - 与子组件 ChatBox 的通信
 */
import { ref, onMounted, computed, nextTick } from "vue";
import { ElMessage } from "element-plus";
import axios from "axios";
import ChatBox from "../components/ChatBox.vue";
import { useRouter } from "vue-router";

const router = useRouter();
const chatBoxRef = ref(null); // 引用 ChatBox 子组件

// ============================================================
// 智能体配置
// ============================================================
const functions = ref([
  { icon: "🍽️", label: "美食推荐", value: "recommend" },
  { icon: "🗺️", label: "路线规划", value: "route" },
  { icon: "💰", label: "预算测算", value: "budget" },
  { icon: "⚠️", label: "避雷测评", value: "avoidPit" },
]);

// 当前选中的智能体（空字符串表示未选中）
const selectedBot = ref("recommend");
// 根据选中值计算当前智能体的显示名称
const currentBotLabel = computed(() => {
  const map = {
    recommend: "美食推荐",
    route: "路线规划",
    budget: "预算测算",
    avoidPit: "避雷测评",
  };
  return map[selectedBot.value] || "美食助手";
});

// ============================================================
// 状态数据
// ============================================================

const wordCloud = ref([]); // 词云数据
const recommendations = ref([]); // 推荐卡片列表
const quickStarts = ref([]); // 快速开始建议
const showHome = ref(true); // 是否显示首页（true:首页, false:聊天）
const initialMessage = ref(""); // 传递给 ChatBox 的初始消息
const recommendModal = ref(false); // 推荐弹窗显隐
const recommendLoading = ref(false); // 弹窗加载状态
const recommendData = ref(null); // 弹窗数据
const flippedCards = ref([]); // 已翻转的卡片ID列表

// 历史对话（存储每条对话的标题和消息数组）
const chatHistory = ref([]);
const activeHistory = ref(-1); // 当前选中的历史索引（-1表示无）

// ============================================================
// 历史对话的存储与加载
// ============================================================
const saveChatHistory = () => {
  localStorage.setItem("chatHistoryList", JSON.stringify(chatHistory.value));
};

const loadChatHistory = () => {
  const saved = localStorage.getItem("chatHistoryList");
  if (saved) {
    try {
      chatHistory.value = JSON.parse(saved);
    } catch {
      chatHistory.value = [];
    }
  }
};
// ============================================================
// 图片处理函数
// ============================================================
const getImage = (item) => {
  if (!item || !item.imageUrl) {
    return `https://picsum.photos/seed/${item?.id || Math.floor(Math.random() * 1000)}/500/320`;
  }
  let url = String(item.imageUrl).trim();
  // 若有多张图片，取第一张
  if (url.includes(",")) {
    url = url.split(",")[0].trim();
  }
  if (url.startsWith("http://") || url.startsWith("https://")) {
    return url;
  }
  if (url.startsWith("/")) {
    return url;
  }
  // 降级占位图
  return `https://picsum.photos/seed/${item.id || Math.floor(Math.random() * 1000)}/500/320`;
};
// ============================================================
// 词云样式计算（动态布局）
// ============================================================
const getWordStyle = (idx) => {
  const words = wordCloud.value;
  if (!words.length) return {};
  const word = words[idx];
  const total = words.length;

  const row = Math.floor(idx / 5);
  const rows = Math.ceil(total / 5);
  const progress = row / rows;
  // 根据行数调整宽度因子（营造碗状效果）
  let widthFactor;
  if (progress < 0.3) {
    widthFactor = 1 - progress * 0.25;
  } else if (progress < 0.7) {
    widthFactor = 0.925 - (progress - 0.3) * 0.7;
  } else {
    widthFactor = 0.645 - (progress - 0.7) * 1.3;
  }
  widthFactor = Math.max(0.2, widthFactor);

  const posInRow = idx % 5;
  const itemsInRow = Math.min(5, total - row * 5);
  const offset = (5 - itemsInRow) / 2;

  const left =
    ((offset + posInRow + 0.5) / 5) * 100 * widthFactor +
    (1 - widthFactor) * 50;
  const top = progress * 75 + 8;

  const colors = [
    "#e67e22",
    "#d35400",
    "#f39c12",
    "#f1c40f",
    "#e74c3c",
    "#27ae60",
    "#2980b9",
    "#8e44ad",
  ];
  const color = colors[idx % colors.length];
  const weight = 14 + (idx % 4) * 4;

  return {
    left: left + "%",
    top: top + "%",
    fontSize: weight + "px",
    color: color,
    transform: `translateX(-50%) rotate(${((idx % 3) - 1) * 6}deg)`,
  };
};
// ============================================================
// 数据加载函数
// ============================================================
const loadWordCloud = async () => {
  try {
    const res = await axios.get("/api/ai/word-cloud");
    wordCloud.value = res.data.data || [];
  } catch (e) {
    console.error("加载词云失败:", e);
    wordCloud.value = [];
  }
};

const loadRecommendations = async () => {
  try {
    const res = await axios.get("/api/ai/recommendations");
    recommendations.value = res.data.data || [];
  } catch (e) {
    console.error("加载推荐失败:", e);
    recommendations.value = [];
  }
};

const loadQuickStarts = async () => {
  try {
    const res = await axios.get("/api/ai/quick-starts");
    quickStarts.value = res.data.data || [];
  } catch (e) {
    console.error("加载快速开始失败:", e);
  }
};
// ============================================================
// 词云点击 -> AI 推荐弹窗
// ============================================================
const handleWordClick = async (keyword) => {
  recommendLoading.value = true;
  recommendModal.value = true;
  recommendData.value = null;
  try {
    const res = await axios.post("/api/ai/recommend-by-keyword", { keyword });
    const data = res.data.data;
    recommendData.value = data;
  } catch (e) {
    console.error("AI 推荐失败:", e);
    ElMessage.error("推荐失败，请重试");
    recommendModal.value = false;
  } finally {
    recommendLoading.value = false;
  }
};
// ============================================================
// 盲盒卡片交互
// ============================================================
const toggleCard = (id) => {
  const idx = flippedCards.value.indexOf(id);
  if (idx > -1) {
    flippedCards.value.splice(idx, 1);
  } else {
    flippedCards.value.push(id);
  }
};
const refreshRecommendations = async () => {
  flippedCards.value = [];
  await loadRecommendations();
  ElMessage.success("已为您重新推荐");
};
// ============================================================
// 跳转餐厅详情
// ============================================================
const goDetail = (id) => {
  router.push(`/restaurant/${id}`);
};

// ============================================================
// 快速开始：切换到推荐模式并发送消息
// ============================================================
const sendQuickStart = (suggestion) => {
  // 先切换到美食推荐模式
  selectedBot.value = "recommend";
  initialMessage.value = suggestion;
  showHome.value = false;
};
// ============================================================
// 智能体切换
// ============================================================
const selectBot = (value) => {
  if (selectedBot.value === value) {
    selectedBot.value = "recommend";
    ElMessage.info("已切换回「美食推荐」模式");
  } else {
    selectedBot.value = value;

    const botNames = {
      recommend: "美食推荐",
      route: "路线规划",
      budget: "预算测算",
      avoidPit: "避雷测评",
    };
    ElMessage.success(`已切换到「${botNames[value]}」模式`);
  }

  showHome.value = false;
  initialMessage.value = "";
};
// ============================================================
// 历史对话操作
// ============================================================
const selectHistory = (idx) => {
  const history = chatHistory.value[idx];
  if (!history || !history.messages || history.messages.length === 0) {
    ElMessage.warning("该历史记录为空");
    return;
  }

  activeHistory.value = idx;
  // 调用子组件方法加载历史消息
  if (chatBoxRef.value && chatBoxRef.value.loadHistoryMessages) {
    chatBoxRef.value.loadHistoryMessages(history.messages);
  }

  showHome.value = false;
  initialMessage.value = "";
};

const clearHistory = () => {
  chatHistory.value = [];
  activeHistory.value = -1;
  localStorage.removeItem("chatHistoryList");
  ElMessage.success("历史记录已清空");
};

// ============================================================
// 开启新对话
// ============================================================
const newChat = () => {
  // 如果当前聊天框有消息，先保存为历史记录
  if (
    chatBoxRef.value &&
    chatBoxRef.value.messages &&
    chatBoxRef.value.messages.length > 0
  ) {
    const messages = chatBoxRef.value.messages;
    const title = messages[0]?.content?.slice(0, 30) || "新对话";
    const id = Date.now();
    chatHistory.value.unshift({
      id,
      title,
      messages: JSON.parse(JSON.stringify(messages)),
    });
    if (chatHistory.value.length > 20)
      chatHistory.value = chatHistory.value.slice(0, 20);
    saveChatHistory();
  }

  // 取消所有智能体选中状态
  selectedBot.value = "";

  // 清空聊天框
  if (chatBoxRef.value && chatBoxRef.value.clearMessages) {
    chatBoxRef.value.clearMessages();
  }

  showHome.value = false;
  activeHistory.value = -1;
  initialMessage.value = "";
  ElMessage.success("已开启新对话");
};
// ============================================================
// 生命周期：挂载时加载数据
// ============================================================
onMounted(() => {
  loadChatHistory();
  loadWordCloud();
  loadRecommendations();
  loadQuickStarts();
});
</script>

<style scoped>
/* ============================================================
   样式（scoped）
   采用豆包式布局，左右两栏，清新圆角风格。
   ============================================================ */
.ai-page {
  height: 100%;
  display: flex;
}
.chat-page {
  display: flex;
  background: #f5f5f5;
}
/* ---------- 左侧边栏 ---------- */
.chat-sidebar {
  width: 280px;
  background: white;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #f0f0f0;
  flex-shrink: 0;
}
.sidebar-header {
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
}
.sidebar-header h3 {
  margin: 0;
  font-size: 17px;
  color: #2c3e50;
}
.new-chat-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin: 12px 16px;
  padding: 12px;
  background: linear-gradient(135deg, #f39c12, #e67e22);
  color: white;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s;
}
.new-chat-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(230, 126, 34, 0.4);
}
.new-chat-icon {
  font-size: 18px;
}
.new-chat-text {
  font-size: 14px;
  font-weight: 600;
}
.sidebar-section {
  padding: 12px 16px;
}
.section-title {
  font-size: 12px;
  color: #999;
  margin-bottom: 10px;
  padding-left: 6px;
}
.history-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.history-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}
.history-item:hover {
  background: rgba(230, 126, 34, 0.08);
}
.history-item.active {
  background: rgba(230, 126, 34, 0.15);
}
.history-icon {
  font-size: 16px;
}
.history-text {
  font-size: 14px;
  color: #555;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.empty-history {
  padding: 20px;
  text-align: center;
  font-size: 13px;
  color: #bbb;
}
.function-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}
.function-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 14px 8px;
  background: #fff8f0;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
}
.function-item:hover {
  background: rgba(230, 126, 34, 0.2);
  transform: translateY(-2px);
}
.function-item.active {
  background: rgba(230, 126, 34, 0.2);
  border: 2px solid #e67e22;
}
.func-check {
  font-size: 12px;
  color: #27ae60;
}
.func-icon {
  font-size: 22px;
}
.func-text {
  font-size: 12px;
  color: #666;
  font-weight: 500;
}
.sidebar-footer {
  padding: 16px;
  border-top: 1px solid #f0f0f0;
  margin-top: auto;
}
.clear-btn {
  display: block;
  text-align: center;
  padding: 10px;
  font-size: 13px;
  color: #999;
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.2s;
}
.clear-btn:hover {
  background: #f5f5f5;
  color: #e74c3c;
}
/* ---------- 右侧主区域 ---------- */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  min-width: 0;
  height: calc(100vh - 60px); /* 视口高度减去顶部导航高度（若有） */
}
.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff8f0;
  flex-shrink: 0;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.chat-avatar {
  font-size: 36px;
}
.chat-info h2 {
  margin: 0 0 4px 0;
  font-size: 17px;
  color: #2c3e50;
}
.chat-status {
  font-size: 13px;
  color: #27ae60;
}
.header-right {
  display: flex;
  gap: 8px;
}
.back-home-btn {
  background: rgba(230, 126, 34, 0.1);
  color: #e67e22;
  border: 1px solid #e67e22;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.back-home-btn:hover {
  background: #e67e22;
  color: white;
}
.chat-content {
  flex: 1;
  overflow: hidden;
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
/* ---------- 首页（chat-home）样式 ---------- */
.chat-home {
  height: 100%;
  overflow-y: auto;
  background: linear-gradient(180deg, #fff8f0 0%, #fff5e6 100%);
  padding: 20px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.section-header h2 {
  margin: 0;
  font-size: 18px;
  color: #d35400;
}
.section-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.section-tip {
  font-size: 12px;
  color: #999;
}
.refresh-btn {
  background: rgba(230, 126, 34, 0.1);
  color: #e67e22;
  border: 1px solid #e67e22;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.refresh-btn:hover {
  background: #e67e22;
  color: white;
}
/* 词云区域 */
.word-cloud-section {
  padding: 10px 0 15px;
}
.word-cloud-bowl {
  position: relative;
  max-width: 500px;
  margin: 0 auto;
  height: 220px;
}
.bowl-shape {
  position: relative;
  width: 100%;
  height: 200px;
  background: radial-gradient(
    ellipse at 50% 85%,
    rgba(243, 156, 18, 0.15) 0%,
    transparent 70%
  );
  border-radius: 50% 50% 40% 40% / 45% 45% 55% 55%;
  overflow: hidden;
  box-shadow: inset 0 0 40px rgba(243, 156, 18, 0.1);
}
.word-item {
  position: absolute;
  cursor: pointer;
  font-weight: 700;
  padding: 4px 12px;
  border-radius: 8px;
  transition: all 0.25s ease;
  user-select: none;
  white-space: nowrap;
  z-index: 1;
}
.word-item:hover {
  transform: translateX(-50%) scale(1.2) !important;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 4px 12px rgba(243, 156, 18, 0.25);
  z-index: 10;
}
.bowl-base {
  position: absolute;
  bottom: 5px;
  left: 50%;
  transform: translateX(-50%);
  width: 80px;
  height: 12px;
  background: linear-gradient(
    135deg,
    rgba(243, 156, 18, 0.25),
    rgba(211, 84, 0, 0.25)
  );
  border-radius: 0 0 20px 20px;
}
/* 快速开始 */
.quick-start-section {
  padding: 10px 0;
}
.quick-start-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  max-width: 700px;
  margin: 0 auto;
}
.quick-start-btn {
  background: white;
  border: 1px solid #f0d8b8;
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  color: #5d4037;
  cursor: pointer;
  transition: all 0.25s;
  text-align: center;
  box-shadow: 0 2px 8px rgba(243, 156, 18, 0.08);
}
.quick-start-btn:hover {
  border-color: #e67e22;
  color: #e67e22;
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(243, 156, 18, 0.2);
}
/* 盲盒卡片 */
.recommend-section {
  padding: 10px 0 20px;
}
.blind-box-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.blind-box {
  perspective: 1000px;
  cursor: pointer;
  height: 260px;
}
.card-inner {
  position: relative;
  width: 100%;
  height: 100%;
  transition: transform 0.6s;
  transform-style: preserve-3d;
}
.blind-box.flipped .card-inner {
  transform: rotateY(180deg);
}
.card-face {
  position: absolute;
  width: 100%;
  height: 100%;
  -webkit-backface-visibility: hidden;
  backface-visibility: hidden;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}
.card-back {
  background: linear-gradient(135deg, #f39c12 0%, #e67e22 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: white;
}
.back-icon {
  font-size: 44px;
  margin-bottom: 8px;
}
.back-text {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}
.match-tag {
  padding: 5px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  background: rgba(255, 255, 255, 0.2);
}
.match-tag.hot {
  background: rgba(231, 76, 60, 0.9);
}
.match-tag.new {
  background: rgba(52, 152, 219, 0.9);
}
.card-front {
  background: white;
  transform: rotateY(180deg);
  display: flex;
  flex-direction: column;
}
.card-image-wrap {
  position: relative;
  height: 100px;
  overflow: hidden;
  flex-shrink: 0;
}
.card-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.match-bar {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 5px;
  height: 30px;
  border-radius: 3px;
}
.match-bar.hot {
  background: linear-gradient(180deg, #e74c3c, #c0392b);
}
.match-bar.new {
  background: linear-gradient(180deg, #3498db, #2980b9);
}
.card-content {
  flex: 1;
  padding: 10px;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}
.card-cuisine {
  font-size: 11px;
  color: #e67e22;
  font-weight: 600;
}
.card-rating {
  font-size: 12px;
  color: #f39c12;
  font-weight: 600;
}
.card-title {
  margin: 0 0 3px 0;
  font-size: 13px;
  color: #2c3e50;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-restaurant {
  margin: 0 0 5px 0;
  font-size: 11px;
  color: #888;
}
.card-price {
  font-size: 15px;
  font-weight: 700;
  color: #e67e22;
  margin-bottom: 6px;
}
.view-detail-btn {
  width: 100%;
  background: rgba(230, 126, 34, 0.1);
  color: #e67e22;
  border: 1px solid #e67e22;
  padding: 7px 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: 0.2s;
  margin-top: auto;
  flex-shrink: 0;
  white-space: nowrap;
}
.view-detail-btn:hover {
  background: #e67e22;
  color: white;
}
/* ---------- 推荐弹窗 (Modal) ---------- */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}
.modal-content {
  background: white;
  border-radius: 16px;
  width: 90%;
  max-width: 520px;
  max-height: 80vh;
  overflow-y: auto;
  position: relative;
  box-shadow: 0 10px 40px rgba(243, 156, 18, 0.2);
}
.modal-close {
  position: absolute;
  top: 12px;
  right: 12px;
  background: rgba(0, 0, 0, 0.05);
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  font-size: 16px;
  cursor: pointer;
  z-index: 10;
}
.modal-loading {
  padding: 40px;
  text-align: center;
  color: #e67e22;
}
.loading-icon {
  display: inline-block;
  font-size: 32px;
  margin-bottom: 12px;
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
.recommend-detail {
  display: flex;
}
.recommend-img {
  width: 200px;
  height: 200px;
  object-fit: cover;
  border-radius: 16px 0 0 16px;
}
.recommend-info {
  flex: 1;
  padding: 20px;
}
.recommend-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  padding-right: 40px;
}
.recommend-tag {
  background: linear-gradient(135deg, #f39c12, #e67e22);
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}
.recommend-rating {
  color: #f39c12;
  font-weight: 600;
}
.recommend-restaurant {
  margin: 0 0 8px 0;
  font-size: 22px;
  color: #2c3e50;
}
.recommend-tags {
  display: flex;
  gap: 6px;
  margin-bottom: 12px;
}
.recommend-dish {
  background: #fff8f0;
  padding: 12px;
  border-radius: 10px;
  margin-bottom: 10px;
}
.recommend-dish h4 {
  margin: 0 0 6px 0;
  font-size: 14px;
  color: #666;
}
.dish-name {
  font-size: 17px;
  font-weight: 700;
  color: #2c3e50;
}
.dish-price {
  font-size: 22px;
  font-weight: 700;
  color: #e67e22;
}
.recommend-reason {
  margin: 0 0 16px 0;
  color: #666;
  font-size: 14px;
  line-height: 1.6;
}
.go-detail-btn {
  width: 100%;
  background: linear-gradient(135deg, #f39c12, #e67e22);
  color: white;
  border: none;
  padding: 12px;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: 0.2s;
}
.go-detail-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(230, 126, 34, 0.3);
}
/* 弹窗过渡动画 */
.modal-enter-active,
.modal-leave-active {
  transition: opacity 0.3s;
}
.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}
/* ---------- 响应式 ---------- */
@media (max-width: 900px) {
  .blind-box-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .chat-sidebar {
    width: 200px;
  }
}
@media (max-width: 600px) {
  .chat-sidebar {
    width: 160px;
  }
  .quick-start-grid {
    grid-template-columns: 1fr;
  }
  .blind-box-grid {
    grid-template-columns: 1fr;
  }
  .recommend-detail {
    flex-direction: column;
  }
  .recommend-img {
    width: 100%;
    height: 160px;
    border-radius: 16px 16px 0 0;
  }
}
</style>
