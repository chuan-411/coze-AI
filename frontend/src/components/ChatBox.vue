<!--
  ================================================================
  聊天组件（ChatBox.vue）
  功能：智能美食助手的核心聊天界面，支持四种智能体模式：
    - 美食推荐（recommend）：提供餐厅推荐
    - 路线规划（route）：规划出行路线
    - 预算测算（budget）：计算用餐预算
    - 避雷测评（avoidPit）：获取避雷餐厅列表
  特性：
    - 基于 Server-Sent Events (SSE) 流式输出
    - 支持上下文对话和历史消息保存
    - 根据不同模式显示对应的快捷筛选面板
    - 位置信息自动获取（附近搜索时）
    - 预设问题推荐
    - 历史消息本地存储（localStorage）
  依赖：Element Plus 组件库
  ================================================================
-->
<template>
  <div class="chat-box">
    <!-- ===== 顶部加载进度条 ===== -->
    <div v-if="isLoading" class="loading-bar">
      <div class="loading-progress"></div>
    </div>

    <div class="chat-content-inner">
      <!-- ==========================================================
             快捷筛选面板（根据不同 botType 显示）
             ========================================================== -->

      <!-- ===== 美食推荐模式 ===== -->
      <div v-if="props.botType === 'recommend'" class="quick-filters">
        <div class="filter-section">
          <span class="filter-label">📍 城市</span>
          <div class="filter-tags">
            <el-tag
              v-for="city in cityOptions"
              :key="city"
              class="filter-tag"
              :class="{ active: selectedCity === city }"
              @click="selectCity(city)"
              >{{ city }}</el-tag
            >
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">🍽️ 菜系</span>
          <div class="filter-tags">
            <el-tag
              v-for="cuisine in cuisineOptions"
              :key="cuisine"
              class="filter-tag"
              :class="{ active: selectedCuisine === cuisine }"
              @click="selectCuisine(cuisine)"
              >{{ cuisine }}</el-tag
            >
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">😋 口味</span>
          <div class="filter-tags">
            <el-tag
              v-for="taste in tasteOptions"
              :key="taste"
              class="filter-tag"
              :class="{ active: selectedTaste === taste }"
              @click="selectTaste(taste)"
              >{{ taste }}</el-tag
            >
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">💰 价格</span>
          <div class="filter-tags">
            <el-tag
              v-for="price in priceOptions"
              :key="price.value"
              class="filter-tag"
              :class="{ active: selectedPrice === price.value }"
              @click="selectPrice(price.value)"
              >{{ price.label }}</el-tag
            >
          </div>
        </div>
        <div class="recommend-btn-wrapper">
          <el-button
            type="primary"
            @click="quickRecommend"
            :disabled="isLoading"
          >
            🎯 开始推荐
          </el-button>
          <el-button @click="resetFilters" v-if="hasSelectedFilters">
            🔄 重置
          </el-button>
        </div>
      </div>
      <!-- ===== 路线规划模式 ===== -->
      <div v-if="props.botType === 'route'" class="quick-filters">
        <div class="filter-section">
          <span class="filter-label">🚀 出发地</span>
          <div class="route-input-wrapper">
            <el-input
              v-model="routeOrigin"
              placeholder="请输入出发地"
              class="route-input"
              clearable
            />
            <div class="route-tags">
              <el-tag
                v-for="city in cityOptions"
                :key="'origin-' + city"
                class="filter-tag"
                @click="routeOrigin = city"
                >{{ city }}</el-tag
              >
            </div>
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">🎯 目的地</span>
          <div class="route-input-wrapper">
            <el-input
              v-model="routeDestination"
              placeholder="请输入目的地"
              class="route-input"
              clearable
            />
            <div class="route-tags">
              <el-tag
                v-for="city in cityOptions"
                :key="'dest-' + city"
                class="filter-tag"
                @click="routeDestination = city"
                >{{ city }}</el-tag
              >
            </div>
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">🚗 出行方式</span>
          <div class="filter-tags">
            <el-tag
              v-for="mode in transportOptions"
              :key="mode.value"
              class="filter-tag"
              :class="{ active: selectedTransport === mode.value }"
              @click="selectTransport(mode.value)"
              >{{ mode.label }}</el-tag
            >
          </div>
        </div>
        <div class="recommend-btn-wrapper">
          <el-button type="primary" @click="quickRoute" :disabled="isLoading">
            🗺️ 生成路线
          </el-button>
          <el-button @click="resetRoute" v-if="hasRouteInput">
            🔄 重置
          </el-button>
        </div>
      </div>
      <!-- ===== 预算测算模式 ===== -->
      <div v-if="props.botType === 'budget'" class="quick-filters">
        <div class="filter-section">
          <span class="filter-label">🍽️ 餐厅名</span>
          <div class="route-input-wrapper">
            <el-input
              v-model="budgetRestaurant"
              placeholder="请输入餐厅名称"
              class="route-input"
              clearable
            />
            <div class="route-tags">
              <el-tag
                v-for="restaurant in restaurantOptions"
                :key="restaurant"
                class="filter-tag"
                @click="budgetRestaurant = restaurant"
                >{{ restaurant }}</el-tag
              >
            </div>
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">👥 用餐人数</span>
          <div class="filter-tags">
            <el-tag
              v-for="num in peopleOptions"
              :key="num.value"
              class="filter-tag"
              :class="{ active: selectedPeople === num.value }"
              @click="selectPeople(num.value)"
              >{{ num.label }}</el-tag
            >
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">🎉 用餐用途</span>
          <div class="filter-tags">
            <el-tag
              v-for="purpose in purposeOptions"
              :key="purpose.value"
              class="filter-tag"
              :class="{ active: selectedPurpose === purpose.value }"
              @click="selectPurpose(purpose.value)"
              >{{ purpose.label }}</el-tag
            >
          </div>
        </div>
        <div class="recommend-btn-wrapper">
          <el-button type="primary" @click="quickBudget" :disabled="isLoading">
            💰 计算预算
          </el-button>
          <el-button @click="resetBudget" v-if="hasBudgetInput">
            🔄 重置
          </el-button>
        </div>
      </div>
      <!-- ===== 避雷测评模式 ===== -->
      <div v-if="props.botType === 'avoidPit'" class="quick-filters">
        <div class="filter-section">
          <span class="filter-label">📍 选择地区</span>
          <div class="filter-tags">
            <el-tag
              v-for="city in cityOptions"
              :key="city"
              class="filter-tag"
              :class="{ active: selectedAvoidCity === city }"
              @click="selectAvoidCity(city)"
              >{{ city }}</el-tag
            >
          </div>
        </div>
        <div class="filter-section">
          <span class="filter-label">⚠️ 避雷类型</span>
          <div class="filter-tags">
            <el-tag
              v-for="type in avoidTypes"
              :key="type.value"
              class="filter-tag"
              :class="{ active: selectedAvoidType === type.value }"
              @click="selectAvoidType(type.value)"
              >{{ type.label }}</el-tag
            >
          </div>
        </div>
        <div class="recommend-btn-wrapper">
          <el-button
            type="primary"
            @click="quickAvoidPit"
            :disabled="isLoading"
          >
            ⚠️ 查看避雷
          </el-button>
          <el-button @click="resetAvoidPit" v-if="hasAvoidInput">
            🔄 重置
          </el-button>
        </div>
      </div>
      <!-- ===== 消息列表 ===== -->
      <div class="messages" ref="messagesContainer">
        <!-- 欢迎界面（无消息时） -->
        <div v-if="messages.length === 0" class="welcome">
          <p>👋 你好！我是你的智能美食助手</p>
          <p class="hint">
            {{ currentBotLabel }}模式 · 试试下面的问题，或者直接输入你的疑问
          </p>
          <div class="preset-questions">
            <el-tag
              v-for="q in presetQuestions"
              :key="q"
              class="preset-tag"
              @click="askPresetQuestion(q)"
              >{{ q }}</el-tag
            >
          </div>
        </div>
        <!-- 消息列表 -->
        <div v-for="msg in messages" :key="msg.id" :class="['message', msg.role]">
          <div class="bubble" v-html="formatContent(msg.content)"></div>
        </div>
        <!-- 加载中状态 -->
        <div v-if="isLoading" class="message ai">
          <div class="bubble typing">正在思考...</div>
        </div>
      </div>
    </div>
    <!-- ===== 输入区 ===== -->
    <div class="input-area">
      <el-input
        v-model="userInput"
        placeholder="输入你的问题，按 Enter 发送"
        clearable
        @keyup.enter="sendMessage"
        :disabled="isLoading"
      />
      <el-button
        type="primary"
        :loading="isLoading"
        @click="sendMessage"
        :disabled="!userInput.trim() || isLoading"
      >
        发送
      </el-button>
    </div>
  </div>
</template>

<script setup>
/**
 * ChatBox 组件脚本
 * 核心功能：消息的发送与接收、流式输出、历史存储、筛选面板交互、定位集成
 */
import {
  ref,
  watch,
  onMounted,
  nextTick,
  computed,
  onBeforeUnmount,
} from "vue";
import { ElMessage } from "element-plus";
// ============================================================
// Props 定义
// ============================================================
const props = defineProps({
  initialMessage: { type: String, default: "" }, // 初始消息（从外部传入）
  botType: { type: String, default: "recommend" }, // 智能体类型：recommend/route/budget/avoidPit
});
// ============================================================
// 状态变量
// ============================================================

// 当前智能体标签
const botLabels = {
  recommend: "美食推荐",
  route: "路线规划",
  budget: "预算测算",
  avoidPit: "避雷测评",
};
const currentBotLabel = computed(() => botLabels[props.botType] || "美食推荐");
// 本地存储键名（基于用户ID，实现多用户隔离）
const getStorageKey = () => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      return `chatMessages_${user.id}`;
    } catch {}
  }
  return "chatMessages_guest";
};
const getPresetsKey = () => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      return `chat_presets_${user.id}`;
    } catch {}
  }
  return 'chat_presets_guest'
}
// 生成消息唯一ID
const generateMessageId = () => {
  return Date.now().toString(36) + Math.random().toString(36).substr(2)
}

// 消息列表
const messages = ref([]);
// 预设问题（动态更新）
const presetQuestions = ref([
  "推荐一家特色餐厅",
  "附近有什么好吃的？",
  "适合美食推荐的餐厅推荐",
]);
// 输入框
const userInput = ref("");
// 当前选中的智能体类型
const selectedBot = ref(props.botType);
// 加载状态（控制按钮和进度条）
const isLoading = ref(false);
// 消息容器 DOM 引用
const messagesContainer = ref(null);
// 标记是否已发送初始消息
let initialMessageSent = false;
// 是否正在流式输出（防止并发）
let isStreaming = false;

// ============================================================
// 快捷筛选选项（所有模式共享/专用）
// ============================================================

// 城市选项（共用）
const cityOptions = ref([
  "北京",
  "上海",
  "广州",
  "成都",
  "杭州",
  "西安",
  "长沙",
  "深圳",
]);
// 菜系选项（推荐模式）
const cuisineOptions = ref([
  "川菜",
  "粤菜",
  "北京菜",
  "火锅",
  "日料",
  "浙菜",
  "湘菜",
  "西北菜",
  "西餐",
]);
// 口味选项（推荐模式）
const tasteOptions = ref([
  "麻辣",
  "清淡",
  "酸甜",
  "鲜香",
  "咸香",
  "酱香",
  "香辣",
  "原汁原味",
]);
// 价格区间（推荐模式）
const priceOptions = ref([
  { label: "¥ 50以下", value: "low", min: null, max: 50 },
  { label: "¥ 50-100", value: "mid-low", min: 50, max: 100 },
  { label: "¥ 100-200", value: "mid", min: 100, max: 200 },
  { label: "¥ 200以上", value: "high", min: 200, max: null },
]);
// 推荐模式筛选状态
const selectedCity = ref("");
const selectedCuisine = ref("");
const selectedTaste = ref("");
const selectedPrice = ref("");
const hasSelectedFilters = computed(() => {
  return (
    selectedCity.value ||
    selectedCuisine.value ||
    selectedTaste.value ||
    selectedPrice.value
  );
});

// 路线规划模式
const transportOptions = ref([
  { label: "🚗 自驾", value: "driving" },
  { label: "🚌 公共交通", value: "transit" },
  { label: "🚶 步行", value: "walking" },
  { label: "🚲 骑行", value: "cycling" },
]);
const routeOrigin = ref("");
const routeDestination = ref("");
const selectedTransport = ref("");
const hasRouteInput = computed(() => {
  return routeOrigin.value || routeDestination.value || selectedTransport.value;
});

// 预算测算模式
const restaurantOptions = ref([
  "海底捞火锅",
  "全聚德烤鸭",
  "四季民福烤鸭店",
  "粤味轩",
  "老四川火锅",
  "川味观",
  "樱之味日料",
  "杭帮菜馆",
  "湘味人家",
  "潮汕牛肉火锅",
]);
const peopleOptions = ref([
  { label: "👤 1人", value: 1 },
  { label: "👥 2人", value: 2 },
  { label: "👨‍👩‍👧 3-4人", value: 4 },
  { label: "👨‍👩‍👧‍👦 5-6人", value: 6 },
  { label: "👨‍👩‍👧‍👦‍👦 7-10人", value: 10 },
  { label: "👥 10人以上", value: 15 },
]);
const purposeOptions = ref([
  { label: "🍱 日常用餐", value: "daily" },
  { label: "🎂 生日聚会", value: "birthday" },
  { label: "💼 商务宴请", value: "business" },
  { label: "❤️ 情侣约会", value: "date" },
  { label: "👨‍👩‍👧 家庭聚餐", value: "family" },
  { label: "🎉 朋友聚会", value: "friends" },
]);
const budgetRestaurant = ref("");
const selectedPeople = ref("");
const selectedPurpose = ref("");
const hasBudgetInput = computed(() => {
  return budgetRestaurant.value || selectedPeople || selectedPurpose.value;
});

// 避雷测评模式
const avoidTypes = ref([
  { label: "💸 价格虚高", value: "price" },
  { label: "🍝 菜品难吃", value: "food" },
  { label: "😠 服务差", value: "service" },
  { label: "🐭 卫生差", value: "hygiene" },
  { label: "⏰ 排队久", value: "queue" },
  { label: "🎭 名不符实", value: "fake" },
]);
const selectedAvoidCity = ref("");
const selectedAvoidType = ref("");
const hasAvoidInput = computed(() => {
  return selectedAvoidCity.value || selectedAvoidType.value;
});
// ============================================================
// 推荐模式筛选交互函数
// ============================================================
const selectCity = (city) => {
  selectedCity.value = selectedCity.value === city ? "" : city;
};

const selectCuisine = (cuisine) => {
  selectedCuisine.value = selectedCuisine.value === cuisine ? "" : cuisine;
};

const selectTaste = (taste) => {
  selectedTaste.value = selectedTaste.value === taste ? "" : taste;
};

const selectPrice = (price) => {
  selectedPrice.value = selectedPrice.value === price ? "" : price;
};

const resetFilters = () => {
  selectedCity.value = "";
  selectedCuisine.value = "";
  selectedTaste.value = "";
  selectedPrice.value = "";
};
// ============================================================
// 通用智能体调用函数（流式）
// ============================================================
const callCozeAgent = async (botType, userMessage) => {
  if (isLoading.value) return;
  if (isStreaming) {
    ElMessage.warning("正在处理上一个问题，请稍候...");
    return;
  }

  messages.value.push({ id: generateMessageId(), role: 'user', content: userMessage })
  isLoading.value = true
  isStreaming = true
  const aiMsgIndex = messages.value.length
  messages.value.push({ id: generateMessageId(), role: 'ai', content: '' })

  try {
    const token = localStorage.getItem('token')
    const headers = { 'Content-Type': 'text/plain;charset=UTF-8' }
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }
    
    const response = await fetch(`/api/ai/chat/stream?botType=${botType}`, {
      method: 'POST',
      headers: headers,
      body: userMessage
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let fullReply = ''

    while (true) {
      const { done, value } = await reader.read();
      if (done) {
        console.log("[ChatBox] 流式响应读取完成");
        break;
      }

      const chunk = decoder.decode(value, { stream: true });
      buffer += chunk;
      const lines = buffer.split("\n");
      buffer = lines.pop() || "";

      for (const line of lines) {
        const trimmedLine = line.trim();
        if (!trimmedLine) continue;

        let content = trimmedLine
        if (content.startsWith('data:')) {
          content = content.slice(5).trim()
        }
        
        if (content.startsWith('event:') || content === '[DONE]' || content.length === 0) {
          continue
        }
        
        fullReply += content
        messages.value[aiMsgIndex].content = fullReply
        localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
      }
    }

    let finalContent = fullReply
    if (!finalContent || finalContent.trim() === '') {
      finalContent = messages.value[aiMsgIndex].content
    }

    console.log('[ChatBox DEBUG] fullReply length:', finalContent ? finalContent.length : 0)

    if (finalContent && finalContent.trim() !== '') {
      extractPresets(finalContent)
      const cleanContent = cleanReply(finalContent)
      messages.value[aiMsgIndex].content = cleanContent || finalContent
      localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
    } else {
      messages.value[aiMsgIndex].content = '（AI 未返回有效内容，请重试）'
      localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
    }
  } catch (error) {
    console.error("请求失败:", error);
    if (!error.message?.includes("aborted")) {
      messages.value[aiMsgIndex].content = "（请求失败，请重试）";
      ElMessage.error("请求失败，请检查网络");
    }
  } finally {
    isLoading.value = false;
    isStreaming = false;
    nextTick(scrollToBottom);
  }
};

// ============================================================
// 快速推荐（调用 Coze 智能体）
// ============================================================
const quickRecommend = async () => {
  const conditions = [];
  if (selectedCity.value) conditions.push(`城市：${selectedCity.value}`);
  if (selectedCuisine.value) conditions.push(`菜系：${selectedCuisine.value}`);
  if (selectedTaste.value) conditions.push(`口味：${selectedTaste.value}`);
  if (selectedPrice.value) {
    const price = priceOptions.value.find((p) => p.value === selectedPrice.value);
    if (price) conditions.push(`价格：${price.label}`);
  }

  const userMessage = conditions.length > 0
    ? `根据以下条件为我推荐餐厅：${conditions.join("，")}`
    : `推荐一些特色餐厅`;

  await callCozeAgent('recommend', userMessage);
};

const getFilterSummary = () => {
  const parts = [];
  if (selectedCity.value) parts.push(`城市：${selectedCity.value}`);
  if (selectedCuisine.value) parts.push(`菜系：${selectedCuisine.value}`);
  if (selectedTaste.value) parts.push(`口味：${selectedTaste.value}`);
  if (selectedPrice.value) {
    const price = priceOptions.value.find(
      (p) => p.value === selectedPrice.value,
    );
    if (price) parts.push(`价格：${price.label}`);
  }
  return `推荐条件：${parts.join("，")}`;
};
// ============================================================
// 路线规划快捷交互
// ============================================================
const selectTransport = (mode) => {
  selectedTransport.value = selectedTransport.value === mode ? "" : mode;
};

const resetRoute = () => {
  routeOrigin.value = "";
  routeDestination.value = "";
  selectedTransport.value = "";
};

const quickRoute = async () => {
  if (!routeOrigin.value.trim() || !routeDestination.value.trim()) {
    ElMessage.warning("请输入出发地和目的地");
    return;
  }

  const transportLabel = getTransportLabel(selectedTransport.value);
  const userMessage = transportLabel
    ? `帮我规划从 ${routeOrigin.value} 到 ${routeDestination.value} 的路线，出行方式：${transportLabel}`
    : `帮我规划从 ${routeOrigin.value} 到 ${routeDestination.value} 的路线`;

  await callCozeAgent('route', userMessage);
};

const getRouteSummary = () => {
  const transportLabel = getTransportLabel(selectedTransport.value);
  return `路线规划：${routeOrigin.value} → ${routeDestination.value} ${transportLabel ? "，" + transportLabel : ""}`;
};

const getTransportLabel = (mode) => {
  const transport = transportOptions.value.find((t) => t.value === mode);
  return transport ? transport.label : "";
};
// ============================================================
// 预算测算快捷交互
// ============================================================
const selectPeople = (num) => {
  selectedPeople.value = selectedPeople.value === num ? "" : num;
};
const selectPurpose = (purpose) => {
  selectedPurpose.value = selectedPurpose.value === purpose ? "" : purpose;
};

const resetBudget = () => {
  budgetRestaurant.value = "";
  selectedPeople.value = "";
  selectedPurpose.value = "";
};

const quickBudget = async () => {
  if (!budgetRestaurant.value.trim()) {
    ElMessage.warning("请输入餐厅名称");
    return;
  }

  let userMessage = `帮我计算在 ${budgetRestaurant.value} 用餐的预算`;
  
  if (selectedPeople.value) {
    userMessage += `，用餐人数：${selectedPeople.value}人`;
  }
  
  if (selectedPurpose.value) {
    const purpose = purposeOptions.value.find(
      (p) => p.value === selectedPurpose.value,
    );
    userMessage += `，用餐用途：${purpose ? purpose.label : selectedPurpose.value}`;
  }

  await callCozeAgent('budget', userMessage);
};

const getBudgetSummary = () => {
  const parts = [`餐厅：${budgetRestaurant.value}`];
  if (selectedPeople.value) parts.push(`人数：${selectedPeople.value}人`);
  if (selectedPurpose.value) {
    const purpose = purposeOptions.value.find(
      (p) => p.value === selectedPurpose.value,
    );
    parts.push(`用途：${purpose ? purpose.label : selectedPurpose.value}`);
  }
  return `预算测算：${parts.join("，")}`;
};

// ============================================================
// 避雷测评快捷交互
// ============================================================

const selectAvoidCity = (city) => {
  selectedAvoidCity.value = selectedAvoidCity.value === city ? "" : city;
};

const selectAvoidType = (type) => {
  selectedAvoidType.value = selectedAvoidType.value === type ? "" : type;
};

const resetAvoidPit = () => {
  selectedAvoidCity.value = "";
  selectedAvoidType.value = "";
};

const quickAvoidPit = async () => {
  if (!selectedAvoidCity.value) {
    ElMessage.warning("请选择地区");
    return;
  }

  let userMessage = `${selectedAvoidCity.value}有哪些需要避雷的餐厅？`;
  
  if (selectedAvoidType.value) {
    const type = avoidTypes.value.find(
      (t) => t.value === selectedAvoidType.value,
    );
    userMessage += ` 避雷类型：${type ? type.label : selectedAvoidType.value}`;
  }

  await callCozeAgent('avoidPit', userMessage);
};

const getAvoidSummary = () => {
  const type = avoidTypes.value.find(
    (t) => t.value === selectedAvoidType.value,
  );
  return `避雷测评：${selectedAvoidCity.value} ${type ? "，" + type.label : ""}`;
};
// ============================================================
// 工具函数
// ============================================================

// 格式化消息内容（支持完整的 Markdown 格式解析和多级标题）
const formatContent = (content) => {
  if (!content) return "";
  let result = content;

  // 第一步：处理一级标题（主要分类）
  result = result.replace(/^(#{1,2})\s*(推荐方案|路线规划|预算测算|避雷测评|美食推荐|出行建议|方案概览|路线详情|费用明细|避坑指南|推荐理由)$/gm, '\n<h1 class="msg-h1">📌 $2</h1>\n');

  // 第二步：处理二级标题（子分类，如方案1、路线1）
  result = result.replace(/^(#{2,3})\s*(方案[一二三四]|备选方案|推荐方案\d+|路线\d+|路线方案\d+|步骤\d+)$/gm, '\n<h2 class="msg-h2">🎯 $2</h2>\n');

  // 第三步：处理三级标题（细节分类）
  result = result.replace(/^(#{3,4})\s*(优先推荐|耗时最短|费用最低|推荐指数|详细路线|乘车步骤|步行指引|注意事项|省钱小贴士)$/gm, '\n<h3 class="msg-h3">✨ $2</h3>\n');

  // 第四步：处理中文小标题（不带#的情况）
  result = result.replace(/([^。，；！\n])(推荐方案|推荐路线|路线方案|备选方案|出行建议|方案[一二三四]|步骤\d+|优先推荐|耗时最短|费用最低)[：:]/g, '$1\n<h2 class="msg-h2">🎯 $2：</h2>');

  // 第五步：智能分段 - 在关键标签前添加换行
  result = result.replace(/【/g, "\n【");
  result = result.replace(/([^\n]) (\d+[.、])/g, "$1\n$2");
  
  // 在关键标签前添加换行，但确保标签和内容在同一行
  const sectionTags = ["地址：", "人均消费：", "人均：", "推荐理由：", "推荐：", "特色：", "评分：", "位置：", "菜系：", "距离：", "时间：", "费用：", "用时：", "总耗时：", "总距离：", "预计时间：", "预计费用：", "推荐指数：", "注意事项："];
  sectionTags.forEach(tag => {
    result = result.replace(new RegExp(`([^\n])(${tag})`, "g"), "$1\n$2");
  });

  // 第六步：处理加粗和斜体
  result = result.replace(/\*\*(.+?)\*\*/g, '<strong class="msg-bold">$1</strong>');
  result = result.replace(/\*(.+?)\*/g, '<em class="msg-italic">$1</em>');

  // 第七步：处理无序列表
  result = result.replace(/^\s*[-*+]\s+(.+)$/gm, '\n<li class="msg-list-item">$1</li>');

  // 第八步：处理有序列表（数字开头）
  result = result.replace(/^\s*\d+[.、]\s+(.+)$/gm, '\n<li class="msg-ordered-item">$1</li>');

  // 第九步：将连续的 li 标签包裹在 ul/ol 中
  result = result.replace(/(<li class="msg-list-item">[\s\S]*?<\/li>)+/g, '<ul class="msg-list">$&</ul>');
  result = result.replace(/(<li class="msg-ordered-item">[\s\S]*?<\/li>)+/g, '<ol class="msg-ordered-list">$&</ol>');

  // 第十步：处理分隔线
  result = result.replace(/^[-*_]{3,}$/gm, '\n<hr class="msg-hr">\n');

  // 第十一步：处理行内代码
  result = result.replace(/`([^`]+)`/g, '<code class="msg-code">$1</code>');

  // 第十二步：处理餐厅信息卡片（【店名】格式，带详细信息）
  result = result.replace(/【(.+?)】\s*(.*?)(?=【|$)/g, '<div class="msg-restaurant-card"><div class="msg-restaurant-name">【$1】</div><div class="msg-restaurant-info">$2</div></div>');

  // 第十三步：处理关键标签的特殊样式，确保标签和内容在同一行
  const keyLabels = ["地址：", "人均消费：", "人均：", "推荐理由：", "推荐：", "特色：", "评分：", "位置：", "菜系：", "距离：", "时间：", "费用：", "用时：", "总耗时：", "总距离：", "预计时间：", "预计费用：", "推荐指数：", "注意事项："];
  keyLabels.forEach(label => {
    const escapedLabel = label.replace(/[：]/g, '：');
    result = result.replace(new RegExp(`(${escapedLabel})`, "g"), '<span class="msg-key-label">$1</span>');
  });

  // 第十四步：处理方案卡片（路线方案、预算方案等）
  result = result.replace(/(方案[一二三四]\s*[：:].*?)(?=方案[一二三四]|$)/gs, '<div class="msg-plan-card">$1</div>');

  // 第十五步：HTML 转义，防止 XSS 攻击（放在样式处理之后）
  result = result
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");

  // 恢复 HTML 标签
  const htmlTags = ['<h1', '</h1>', '<h2', '</h2>', '<h3', '</h3>', '<strong', '</strong>', '<em', '</em>', '<li', '</li>', '<ul', '</ul>', '<ol', '</ol>', '<hr', '<code', '</code>', '<span', '</span>', '<p', '</p>', '<br', '<div', '</div>'];
  htmlTags.forEach(tag => {
    result = result.replace(new RegExp(tag.replace(/</g, '&lt;').replace(/>/g, '&gt;'), 'g'), tag);
  });

  // 第十六步：处理段落（使用双重换行作为段落分隔符）
  result = result.replace(/\n\n+/g, '</p><p class="msg-paragraph">');
  result = '<p class="msg-paragraph">' + result + '</p>';
  
  // 清理空段落和多余的标签包裹
  result = result.replace(/<p class="msg-paragraph">\s*<\/p>/g, '');
  result = result.replace(/<p class="msg-paragraph">\s*(<h[1-3]\s|<\/h[1-3]>|<ul\s|<\/ul>|<ol\s|<\/ol>|<hr\s|<div\s)/g, '$1');
  result = result.replace(/(<\/h[1-3]>|<\/ul>|<\/ol>|<hr\s\/?>|<\/div>)\s*<\/p>/g, '$1');

  // 第十七步：处理单行换行（仅保留有意义的换行）
  result = result.replace(/\n/g, '<br class="msg-br">');

  // 清理多余的连续 br 标签
  result = result.replace(/(<br class="msg-br">)+/g, '<br class="msg-br">');

  return result;
};
// 滚动到消息列表底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight;
    }
  });
};

// 加载当前用户的消息历史
const loadCurrentMessages = () => {
  const saved = localStorage.getItem(getStorageKey());
  if (saved) {
    try {
      messages.value = JSON.parse(saved);
    } catch {
      messages.value = [];
    }
  }
};

// 监听消息变化，自动保存到 localStorage
watch(
  messages,
  (newMessages) => {
    if (newMessages.length > 0) {
      localStorage.setItem(getStorageKey(), JSON.stringify(newMessages));
    }
    if (!isLoading.value) {
      nextTick(scrollToBottom);
    }
  },
  { deep: true },
);

// ============================================================
// 定位相关（高德地图逆地理编码）
// ============================================================
const getUserPosition = () => {
  return new Promise((resolve) => {
    if (!navigator.geolocation) {
      resolve(null);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        resolve({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
        });
      },
      () => resolve(null),
      { timeout: 15000, enableHighAccuracy: false, maximumAge: 120000 },
    );
  });
};

const getAddressFromCoords = async (lat, lng) => {
  try {
    const key = "d25efe01f7c467538b9c8efd59c4f601"; // 高德地图 Web API Key
    const url = `https://restapi.amap.com/v3/geocode/regeo?location=${lng},${lat}&key=${key}&output=json`;
    const res = await fetch(url);
    const data = await res.json();
    if (data.status === "1" && data.regeocode) {
      const addr = data.regeocode.addressComponent;
      const city = addr.city || addr.province || "";
      const district = addr.district || "";
      return city + district;
    }
    return null;
  } catch {
    return null;
  }
};
// 判断用户消息是否需要获取位置（包含附近、周边等关键词）
const needLocation = (text) => {
  if (!text) return false;
  const keywords = [
    "附近",
    "周边",
    "当前位置",
    "附近有什么",
    "离我",
    "在这里",
    "我附近",
    "旁边的",
    "周围的",
  ];
  return keywords.some((kw) => text.includes(kw));
};

// ============================================================
// 预设问题提取与处理
// ============================================================
const extractPresets = (reply) => {
  const match = reply.match(/你可以继续问我[：:]\s*([\s\S]*?)$/);
  if (match) {
    const questionsText = match[1].trim();
    let questions = [];
    const numbered = questionsText.match(/\d+[.、]\s*[^\n]+/g);
    if (numbered)
      questions = numbered.map((q) =>
        q
          .replace(/^\d+[.、]\s*/, "")
          .replace(/[，。？！]$/, "")
          .trim(),
      );
    if (questions.length === 0) {
      const parts = questionsText.split(/[、，,，\n]+/);
      questions = parts.map((s) => s.trim()).filter((s) => s.length > 3);
    }
    if (questions.length === 0) {
      const parts = questionsText.split(/[？?]+/);
      questions = parts.map((s) => s.trim()).filter((s) => s.length > 3);
    }
    if (questions.length === 0) {
      const parts = questionsText.split("\n");
      questions = parts.map((s) => s.trim()).filter((s) => s.length > 3);
    }
    if (questions.length === 0) {
      const parts = questionsText.split(/[，,]+/);
      questions = parts.map((s) => s.trim()).filter((s) => s.length > 3);
    }
    questions = questions.map((q) => q.replace(/[，。、！!]+$/, "").trim());
    if (questions.length > 0) {
      presetQuestions.value = questions.slice(0, 3);
      localStorage.setItem(
        getPresetsKey(),
        JSON.stringify(presetQuestions.value),
      );
      return true;
    }
  }
  return false;
};

const cleanReply = (reply) => {
  const index = reply.search(/你可以继续问我[：:]/);
  if (index !== -1) return reply.substring(0, index).trim();
  return reply.trim();
};

function askPresetQuestion(question) {
  userInput.value = question;
  sendMessage();
}

// ============================================================
// 核心发送消息（流式 SSE）
// ============================================================
/**
 * 发送消息到后端并处理流式响应（Server-Sent Events）
 * <p>
 * 核心流程：
 * 1. 校验输入和状态（避免重复发送）
 * 2. 如果消息包含位置关键词，获取浏览器定位并附加到消息中
 * 3. 将用户消息添加到消息列表
 * 4. 构建请求头（包含 Authorization Token，后端需验证登录态）
 * 5. 通过 fetch API 调用后端流式接口
 * 6. 逐块读取响应，实时更新 UI
 * <p>
 * 注意事项：
 * - 使用 fetch API 而非 axios，因为需要手动处理 SSE 流
 * - 必须手动添加 Authorization 头（axios 会自动添加，但 fetch 不会）
 * - Token 从 localStorage 获取，后端通过 JWT 验证用户身份
 */
async function sendMessage() {
  // 1. 校验：空消息或正在加载时不发送
  if (!userInput.value.trim() || isLoading.value) return;
  // 2. 校验：上一个流式请求未完成时不发送
  if (isStreaming) {
    ElMessage.warning("正在处理上一个问题，请稍候...");
    return;
  }

  let userMsg = userInput.value;

  // 3. 位置处理：如果消息包含位置关键词（如"附近"、"周边"等），尝试获取浏览器定位
  if (needLocation(userMsg)) {
    try {
      const pos = await getUserPosition();
      if (pos) {
        const addr = await getAddressFromCoords(pos.latitude, pos.longitude);
        if (addr) {
          userMsg = `我的位置在：${addr}。${userMsg}`;
        } else {
          userMsg = `我的位置在：${pos.latitude},${pos.longitude}。${userMsg}`;
        }
      }
    } catch (e) {
      /* ignore */
    }
  }
  // 添加用户消息
  messages.value.push({ id: generateMessageId(), role: 'user', content: userMsg })
  userInput.value = ''
  isLoading.value = true
  isStreaming = true
  // 在消息列表末尾添加一个占位 AI 消息（内容逐步填充）
  const aiMsgIndex = messages.value.length
  messages.value.push({ id: generateMessageId(), role: 'ai', content: '' })

  try {
    const token = localStorage.getItem('token')
    const headers = { 'Content-Type': 'text/plain;charset=UTF-8' }
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }
    
    const response = await fetch(`/api/ai/chat/stream?botType=${selectedBot.value}`, {
      method: 'POST',
      headers: headers,
      body: userMsg
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let fullReply = ''

    while (true) {
      const { done, value } = await reader.read();
      if (done) {
        console.log("[ChatBox] 流式响应读取完成");
        break;
      }

      const chunk = decoder.decode(value, { stream: true });
      console.log("[ChatBox] 收到数据块:", chunk);
      buffer += chunk;
      const lines = buffer.split("\n");
      buffer = lines.pop() || "";

      for (const line of lines) {
        const trimmedLine = line.trim();
        if (!trimmedLine) continue;

        // 提取 data: 前缀后的内容（Spring WebFlux 自动添加）
        let content = trimmedLine
        if (content.startsWith('data:')) {
          content = content.slice(5).trim()
        }
        
        // 跳过事件标记和结束标记
        if (content.startsWith('event:') || content === '[DONE]' || content.length === 0) {
          continue
        }
        
        // 直接追加纯文本内容（后端已过滤内部消息并提取有效内容）
        fullReply += content
        messages.value[aiMsgIndex].content = fullReply
        localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
        console.debug('追加内容，当前长度:', fullReply.length)
      }
    }

    // 流结束，使用 fullReply 作为最终内容（后端已过滤内部消息并提取有效内容）
    let finalContent = fullReply
    if (!finalContent || finalContent.trim() === '') {
      finalContent = messages.value[aiMsgIndex].content
    }

    // ============================================================
    // DEBUG: 打印完整响应内容
    // ============================================================
    console.log('[ChatBox DEBUG] fullReply length:', finalContent ? finalContent.length : 0)
    console.log('[ChatBox DEBUG] fullReply content:', finalContent ? finalContent.substring(0, 500) + (finalContent.length > 500 ? '...' : '') : 'empty')

    if (finalContent && finalContent.trim() !== '') {
      extractPresets(finalContent)
      const cleanContent = cleanReply(finalContent)
      messages.value[aiMsgIndex].content = cleanContent || finalContent
      localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
    } else {
    messages.value[aiMsgIndex].content = '（AI 未返回有效内容，请重试）'
    localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
    }
  } catch (error) {
    console.error("请求失败:", error);
    if (!error.message?.includes("aborted")) {
      messages.value[aiMsgIndex].content = "（请求失败，请重试）";
      ElMessage.error("请求失败，请检查网络");
    }
  } finally {
    isLoading.value = false;
    isStreaming = false;
    initialMessageSent = false;
    nextTick(scrollToBottom);
  }
}

// ============================================================
// 暴露给父组件的方法
// ============================================================
const clearMessages = () => {
  messages.value = [];
  presetQuestions.value = [
    "推荐一家特色餐厅",
    "附近有什么好吃的？",
    "适合美食推荐的餐厅推荐",
  ];
  initialMessageSent = false;
  localStorage.removeItem(getStorageKey());
  localStorage.removeItem(getPresetsKey());
  window.__pendingStream = null;
};

// ===== 加载历史消息 =====
const loadHistoryMessages = (historyMessages) => {
  if (!historyMessages || historyMessages.length === 0) return;
  messages.value = JSON.parse(JSON.stringify(historyMessages));
  initialMessageSent = true;
  nextTick(scrollToBottom);
};

defineExpose({
  clearMessages,
  loadHistoryMessages,
  messages,
});
// ============================================================
// 监听初始消息（从父组件传入）
// ============================================================
watch(
  () => props.initialMessage,
  (newVal) => {
    if (newVal && newVal.trim() && !initialMessageSent) {
      initialMessageSent = true;
      userInput.value = newVal;
      nextTick(() => {
        sendMessage();
      });
    }
  },
  { immediate: true },
);
// ============================================================
// 监听 botType 变化，更新预设问题
// ============================================================
watch(
  () => props.botType,
  (newVal) => {
    const effectiveType = newVal || "recommend";
    selectedBot.value = effectiveType;
    const botNames = {
      recommend: "美食推荐",
      route: "路线规划",
      budget: "预算测算",
      avoidPit: "避雷测评",
    };
    presetQuestions.value = [
      `推荐一家特色餐厅`,
      `附近有什么好吃的？`,
      `适合${botNames[effectiveType] || ""}的餐厅推荐`,
    ];
  },
  { immediate: true },
);
// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  loadCurrentMessages();
  if (window.__pendingStream) {
    window.__pendingStream = null;
  }
  scrollToBottom();
});
// ===== 组件卸载时，不取消请求 =====
onBeforeUnmount(() => {
  // 什么都不做，让请求继续
});
</script>

<style scoped>
/* ============================================================
   ChatBox 样式（scoped）
   ============================================================ */
.chat-box {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  background: #fff;
  overflow: hidden;
  position: relative;
}

.chat-content-inner {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}
/* 加载进度条 */
.loading-bar {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: #f0f0f0;
  z-index: 10;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}
.loading-progress {
  position: absolute;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, #f39c12, #e67e22);
  animation: loading 1.8s infinite ease-in-out;
}
@keyframes loading {
  0% {
    left: -100%;
    width: 30%;
  }
  50% {
    left: 30%;
    width: 40%;
  }
  100% {
    left: 100%;
    width: 30%;
  }
}
.loading-text {
  position: relative;
  font-size: 12px;
  color: #e67e22;
  background: #fff;
  padding: 0 10px;
  border-radius: 0 0 8px 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}
/* 消息列表 */
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  background: #f8f9fa;
  padding-top: 24px;
}
.welcome {
  text-align: center;
  color: #666;
  padding: 30px 0;
}
.welcome p {
  margin: 8px 0;
}
.hint {
  font-size: 13px;
  color: #999;
}
/* 快捷筛选面板 */
.quick-filters {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  margin: 20px 20px 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  text-align: left;
}

.filter-section {
  margin-bottom: 12px;
}

.filter-section:last-of-type {
  margin-bottom: 16px;
}

.filter-label {
  font-size: 13px;
  font-weight: 500;
  color: #666;
  display: block;
  margin-bottom: 8px;
}

.filter-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.filter-tag {
  cursor: pointer;
  transition: all 0.2s;
  background: #f5f5f5;
  border-color: #e0e0e0;
  color: #666;
  font-size: 12px;
  padding: 4px 10px;
}

.filter-tag:hover {
  background: #fff3e0;
  border-color: #e67e22;
  color: #e67e22;
}

.filter-tag.active {
  background: #e67e22;
  border-color: #e67e22;
  color: #fff;
}

.recommend-btn-wrapper {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 8px;
  padding-top: 12px;
  border-top: 1px dashed #e8e8e8;
}

.route-input-wrapper {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.route-input {
  width: 100%;
}

.route-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
/* 预设问题标签 */
.preset-questions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 16px;
}
.preset-tag {
  cursor: pointer;
  transition: all 0.2s;
  background: #fff;
  border-color: #e67e22;
  color: #e67e22;
}
.preset-tag:hover {
  background: #e67e22;
  color: #fff;
}
/* 消息气泡 */
.message {
  display: flex;
  margin-bottom: 14px;
}
.message.user {
  justify-content: flex-end;
}
.bubble {
  max-width: 80%;
  padding: 10px 16px;
  border-radius: 16px;
  line-height: 1.7;
  word-break: break-word;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}
.message.user .bubble {
  background: #e67e22;
  color: #fff;
  border-bottom-right-radius: 4px;
}
.message.ai .bubble {
  background: #fff;
  border: 1px solid #e8ddd2;
  color: #333;
  border-bottom-left-radius: 4px;
}

/* 消息格式化样式 - 多级标题 */
.message.ai .bubble .msg-h1 {
  font-size: 17px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #e67e22 0%, #d35400 100%);
  margin: 16px 0 12px;
  padding: 10px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(230, 126, 34, 0.3);
  display: flex;
  align-items: center;
  gap: 8px;
}
.message.ai .bubble .msg-h2 {
  font-size: 15px;
  font-weight: 600;
  color: #e67e22;
  margin: 14px 0 8px;
  padding: 8px 12px;
  background: #fff8f0;
  border-left: 4px solid #e67e22;
  border-radius: 0 6px 6px 0;
  display: flex;
  align-items: center;
  gap: 6px;
}
.message.ai .bubble .msg-h3 {
  font-size: 14px;
  font-weight: 600;
  color: #f39c12;
  margin: 10px 0 6px;
  padding: 6px 10px;
  background: #fef9e7;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.message.ai .bubble .msg-bold {
  font-weight: 600;
  color: #d35400;
}
.message.ai .bubble .msg-italic {
  font-style: italic;
  color: #7f8c8d;
}

/* 列表样式 */
.message.ai .bubble .msg-list,
.message.ai .bubble .msg-ordered-list {
  margin: 10px 0;
  padding-left: 28px;
}
.message.ai .bubble .msg-list {
  list-style-type: disc;
}
.message.ai .bubble .msg-ordered-list {
  list-style-type: decimal;
}
.message.ai .bubble .msg-list-item,
.message.ai .bubble .msg-ordered-item {
  margin: 6px 0;
  line-height: 1.8;
  padding: 4px 0;
}
.message.ai .bubble .msg-list-item::marker,
.message.ai .bubble .msg-ordered-item::marker {
  color: #e67e22;
  font-weight: 600;
}

/* 分隔线 */
.message.ai .bubble .msg-hr {
  border: none;
  border-top: 1px dashed #e8ddd2;
  margin: 16px 0;
}

/* 行内代码 */
.message.ai .bubble .msg-code {
  background: #f5f5f5;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', monospace;
  font-size: 13px;
  color: #c0392b;
}

/* 关键标签 */
.message.ai .bubble .msg-key-label {
  font-weight: 600;
  color: #2980b9;
  min-width: 65px;
  display: inline-block;
}

/* 餐厅信息卡片 */
.message.ai .bubble .msg-restaurant-card {
  background: linear-gradient(135deg, #fff9f5 0%, #fff5f0 100%);
  border: 1px solid #ffe4cc;
  border-radius: 10px;
  padding: 12px 14px;
  margin: 12px 0;
}
.message.ai .bubble .msg-restaurant-card .msg-restaurant-name {
  font-weight: 700;
  color: #d35400;
  font-size: 15px;
  margin-bottom: 8px;
}
.message.ai .bubble .msg-restaurant-card .msg-restaurant-info {
  font-size: 13px;
  color: #555;
  line-height: 1.8;
}

/* 方案卡片 */
.message.ai .bubble .msg-plan-card {
  background: #fff;
  border: 1px solid #e8ddd2;
  border-radius: 10px;
  padding: 14px 16px;
  margin: 12px 0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

/* 段落和换行 */
.message.ai .bubble .msg-paragraph {
  margin: 8px 0;
  line-height: 1.8;
  color: #444;
}
.message.ai .bubble .msg-br {
  display: block;
  height: 10px;
}
.typing {
  color: #999;
  font-style: italic;
}
/* 输入区 */
.input-area {
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  border-top: 1px solid #ebeef5;
  background: #fff;
  flex-shrink: 0;
}
.input-area .el-input {
  flex: 1;
}
</style>
