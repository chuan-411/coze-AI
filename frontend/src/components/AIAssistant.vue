<template>
  <div>
    <!-- 悬浮触发按钮 -->
    <el-button
      v-if="isLoggedIn"
      class="ai-toggle-btn"
      type="primary"
      circle
      @click="toggleChat"
    >
      <el-icon><ChatDotRound /></el-icon>
    </el-button>

    <!-- 对话窗口 -->
    <el-drawer
      v-model="drawerVisible"
      title="🤖 智能助手"
      :size="420"
      destroy-on-close
    >
      <div class="chat-container">
        <!-- 消息列表 -->
        <div class="message-list" ref="messageContainer">
          <div v-if="messages.length === 0" class="welcome">
            <p>👋 你好！我是你的智能助手</p>
            <p class="hint">试试下面的问题，或者直接输入你的疑问</p>
            <div class="preset-questions">
              <el-tag
                v-for="q in presetQuestions"
                :key="q"
                class="preset-tag"
                @click="askPresetQuestion(q)"
              >{{ q }}</el-tag>
            </div>
          </div>
          <div v-else>
            <div v-for="(msg, index) in messages" :key="index" :class="['message', msg.role]">
              <div class="bubble">{{ msg.content }}</div>
            </div>
            <div v-if="isLoading" class="message assistant">
              <div class="bubble typing">正在思考...</div>
            </div>
          </div>
        </div>

        <!-- 输入区域 -->
        <div class="input-area">
          <el-input
            v-model="userInput"
            placeholder="输入你的问题..."
            @keyup.enter="sendMessage"
            clearable
          />
          <el-button type="primary" @click="sendMessage" :loading="isLoading">
            发送
          </el-button>
        </div>

        <!-- 动态预设问题 -->
        <div class="preset-bar" v-if="dynamicPresets.length && messages.length > 0">
          <span class="preset-label">💡 你可以继续问我：</span>
          <el-tag
            v-for="q in dynamicPresets"
            :key="q"
            class="preset-tag"
            @click="askPresetQuestion(q)"
          >{{ q }}</el-tag>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, nextTick, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound } from '@element-plus/icons-vue'

const drawerVisible = ref(false)
const messages = ref([])
const userInput = ref('')
const isLoading = ref(false)
const messageContainer = ref(null)

// ===== 判断是否登录 =====
const isLoggedIn = computed(() => !!localStorage.getItem('token'))

// ===== 预设问题（开场白） =====
const presetQuestions = [
  '推荐一家北京的特色餐厅',
  '国内有哪些值得打卡的美食？',
  '适合周末和朋友聚餐的餐厅类型？'
]

// ===== 动态预设问题 =====
const dynamicPresets = ref([])

// ===== 环境变量 =====
const BOT_ID = import.meta.env.VITE_BOT_ID
const API_KEY = import.meta.env.VITE_API_KEY
const API_URL = 'https://api.coze.cn/v3/chat'
const AMAP_JS_API_KEY = 'd25efe01f7c467538b9c8efd59c4f601'

console.log('🔍 BOT_ID:', BOT_ID)
console.log('🔍 API_KEY:', API_KEY ? '已配置（长度：' + API_KEY.length + '）' : '未配置')

// ===== 存储 key（按用户隔离） =====
const getMessagesKey = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      if (user && user.id) return `ai_messages_${user.id}`
    } catch {}
  }
  return 'ai_messages_guest'
}

const getPresetsKey = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      if (user && user.id) return `ai_presets_${user.id}`
    } catch {}
  }
  return 'ai_presets_guest'
}

// ===== 切换抽屉 =====
const toggleChat = () => {
  drawerVisible.value = !drawerVisible.value
}

// ===== 滚动到底部 =====
const scrollToBottom = () => {
  nextTick(() => {
    if (messageContainer.value) {
      messageContainer.value.scrollTop = messageContainer.value.scrollHeight
    }
  })
}

// ===== 提取预设问题（只提取真正的疑问句） =====
const extractPresets = (reply) => {
  const match = reply.match(/你可以继续问我[：:]\s*([\s\S]*?)$/)
  if (match) {
    let questionsText = match[1].trim()

    // 1. 先尝试按序号拆分（如 "1. xxx" "2. yyy"）
    const numbered = questionsText.match(/\d+[.、]\s*[^\n]+/g)
    if (numbered && numbered.length > 0) {
      // 提取每个序号后的内容
      let rawQuestions = numbered.map(q => q.replace(/^\d+[.、]\s*/, '').trim())

      // 过滤：只保留疑问句
      const questionWords = ['吗', '呢', '怎么', '什么', '多少', '几', '哪', '何', '谁', '？', '?']
      const questions = rawQuestions
        .map(q => q.replace(/[，。！!、\s]+$/, '').trim())
        .filter(q => {
          if (q.length < 3) return false
          return questionWords.some(word => q.endsWith(word) || q.includes('？') || q.includes('?'))
        })

      if (questions.length > 0) {
        dynamicPresets.value = questions.slice(0, 3).map(q => q.replace(/[，。！!、\s]+$/, '').trim())
        localStorage.setItem(getPresetsKey(), JSON.stringify(dynamicPresets.value))
        return true
      }
    }

    // 2. 如果没有序号，按问号、顿号、逗号、换行拆分（降级方案）
    let parts = questionsText.split(/[？?、，,，\n]+/).filter(s => s.trim().length > 0)
    const questionWords = ['吗', '呢', '怎么', '什么', '多少', '几', '哪', '何', '谁', '？', '?']
    const questions = parts
      .map(q => q.replace(/[，。！!、\s]+$/, '').trim())
      .filter(q => {
        if (q.length < 3) return false
        return questionWords.some(word => q.endsWith(word) || q.includes('？') || q.includes('?'))
      })

    if (questions.length > 0) {
      dynamicPresets.value = questions.slice(0, 3).map(q => q.replace(/[，。！!、\s]+$/, '').trim())
      localStorage.setItem(getPresetsKey(), JSON.stringify(dynamicPresets.value))
      return true
    }
  }
  return false
}

// ===== 清理回复内容（只保留推荐部分） =====
const cleanReply = (reply) => {
  const index = reply.search(/你可以继续问我[：:]/)
  if (index !== -1) {
    return reply.substring(0, index).trim()
  }
  return reply.replace(/\s*\{[^{}]*\}$/, '').trim()
}

// ===== 过滤掉所有开头的 JSON（包括插件日志、错误信息、结束标记等） =====
const filterJsonPrefix = (text) => {
  let cleaned = text
  let maxIterations = 30

  while (maxIterations-- > 0) {
    const trimmed = cleaned.trimStart()
    if (!trimmed.startsWith('{')) break

    // 检测是否为需要过滤的 JSON（包含常见元数据字段）
    const first200 = trimmed.substring(0, 200)
    const isMetadata = first200.includes('"name"') ||
                       first200.includes('"plugin_id"') ||
                       first200.includes('"arguments"') ||
                       first200.includes('"status"') ||
                       first200.includes('"info"') ||
                       first200.includes('"infocode"') ||
                       first200.includes('"code"') ||
                       first200.includes('"msg"') ||
                       first200.includes('"reason"') ||
                       first200.includes('"msg_type"') ||          // ✅ 新增
                       first200.includes('"finish_reason"') ||    // ✅ 新增
                       first200.includes('"from_module"') ||      // ✅ 新增
                       first200.includes('"from_unit"')           // ✅ 新增

    if (isMetadata) {
      // 找到匹配的 }，去掉整个JSON
      let depth = 0
      let endIndex = -1
      for (let i = 0; i < trimmed.length; i++) {
        if (trimmed[i] === '{') depth++
        else if (trimmed[i] === '}') {
          depth--
          if (depth === 0) {
            endIndex = i
            break
          }
        }
      }
      if (endIndex !== -1) {
        cleaned = trimmed.substring(endIndex + 1).trimStart()
        continue
      }
    }
    break
  }
  return cleaned.trimStart()
}

// ===== 获取用户地理位置 =====
const getUserPosition = () => {
  return new Promise((resolve) => {
    if (!navigator.geolocation) {
      console.warn('⚠️ 浏览器不支持定位')
      resolve(null)
      return
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        const { latitude, longitude } = position.coords
        console.log(`📍 已获取位置: ${latitude}, ${longitude}`)
        resolve({ latitude, longitude })
      },
      (error) => {
        console.warn('⚠️ 定位失败:', error.message)
        resolve(null)
      },
      {
        timeout: 15000,
        enableHighAccuracy: false,
        maximumAge: 120000
      }
    )
  })
}

// ===== 逆地理编码（经纬度 → 可读地址） =====
const getAddressFromCoords = async (latitude, longitude) => {
  try {
    const url = `https://restapi.amap.com/v3/geocode/regeo?location=${longitude},${latitude}&key=${AMAP_JS_API_KEY}&output=json`
    const response = await fetch(url)
    const data = await response.json()
    if (data.status === '1' && data.regeocode) {
      const addressComponent = data.regeocode.addressComponent
      const city = addressComponent.city || addressComponent.province || ''
      const district = addressComponent.district || ''
      let shortAddress = city
      if (district && !city.includes(district)) {
        shortAddress = `${city}${district}`
      }
      return {
        full: data.regeocode.formatted_address,
        short: shortAddress || data.regeocode.formatted_address,
        city: city,
        district: district
      }
    }
    return null
  } catch (error) {
    console.warn('⚠️ 逆地理编码失败:', error)
    return null
  }
}

// ===== 获取稳定的用户ID =====
const getStableUserId = () => {
  try {
    const userStr = localStorage.getItem('user')
    if (userStr) {
      const user = JSON.parse(userStr)
      if (user && user.id) {
        return `user_${user.id}`
      }
    }
    let anonymousId = localStorage.getItem('anonymousUserId')
    if (!anonymousId) {
      anonymousId = 'anon_' + Date.now() + '_' + Math.random().toString(36).substring(2, 6)
      localStorage.setItem('anonymousUserId', anonymousId)
    }
    return anonymousId
  } catch (e) {
    return 'user_' + Date.now()
  }
}

// ===== 发送消息 =====
const sendMessage = async () => {
  if (!userInput.value.trim() || isLoading.value) return

  if (!BOT_ID || !API_KEY) {
    ElMessage.error('请配置 Coze 凭证（BOT_ID 和 API_KEY）')
    return
  }

  const question = userInput.value
  // 用户界面上只显示原始问题（不含位置信息）
  messages.value.push({ role: 'user', content: question })
  userInput.value = ''
  isLoading.value = true
  scrollToBottom()

  try {
    // 1. 获取位置
    const position = await getUserPosition()
    let userMessage = question

    if (position) {
      const addressInfo = await getAddressFromCoords(position.latitude, position.longitude)
      if (addressInfo) {
        // 用户消息只包含位置名称，不包含经纬度
        userMessage = `我的位置在：${addressInfo.short}。${question}`
        console.log(`📍 已获取地址: ${addressInfo.short}`)
      } else {
        userMessage = `我的位置在：${position.latitude},${position.longitude}。${question}`
      }
    }

    // 2. 构建消息（实际发送给 Coze 的包含位置信息）
    const messagesToSend = [
      {
        role: 'user',
        content: userMessage,
        content_type: 'text'
      }
    ]

    console.log('📤 发送请求到 Coze:', userMessage.substring(0, 120) + '...')

    // 3. 获取稳定的用户ID
    const userId = getStableUserId()
    console.log('👤 用户ID:', userId)

    // 4. 发送请求
    const response = await fetch(API_URL, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${API_KEY}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        bot_id: BOT_ID,
        user_id: userId,
        stream: true,
        additional_messages: messagesToSend
      })
    })

    // 5. 处理流式响应
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullReply = ''

    const aiMsgIndex = messages.value.length
    messages.value.push({ role: 'assistant', content: '' })
    scrollToBottom()

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (!line.trim() || line.startsWith(':')) continue

        let dataStr = line.trim()
        if (dataStr.startsWith('data:')) {
          dataStr = dataStr.slice(5).trim()
        }

        if (dataStr === '[DONE]') continue

        try {
          const parsed = JSON.parse(dataStr)
          let contentChunk = ''

          if (parsed.message?.content) {
            contentChunk = typeof parsed.message.content === 'string'
              ? parsed.message.content
              : parsed.message.content.text || ''
          } else if (parsed.content) {
            contentChunk = typeof parsed.content === 'string'
              ? parsed.content
              : parsed.content.text || ''
          } else if (parsed.choices?.length > 0) {
            const delta = parsed.choices[0].delta
            if (delta?.content) contentChunk = delta.content
          }

          if (contentChunk) {
            fullReply += contentChunk
            messages.value[aiMsgIndex].content = fullReply
            scrollToBottom()
          }
        } catch (e) {
          console.debug('跳过非 JSON 数据')
        }
      }
    }

    // 6. 清理过滤
    // 先过滤开头的 JSON
    const filteredReply = filterJsonPrefix(fullReply)
    // 提取预设问题（从过滤后的内容提取）
    extractPresets(filteredReply)

    // 从过滤后的内容截取
    const cleanContent = cleanReply(filteredReply)

    if (cleanContent && cleanContent.length > 5) {
      messages.value[aiMsgIndex].content = cleanContent
    } else {
      // 如果截取失败，从原始内容尝试
      const fallbackClean = cleanReply(fullReply)
      messages.value[aiMsgIndex].content = (fallbackClean && fallbackClean.length > 5) ? fallbackClean : '抱歉，我暂时无法回答这个问题。'
    }

  } catch (error) {
    console.error('❌ API 调用失败:', error)
    ElMessage.error('网络错误，请检查连接')
    const lastMsg = messages.value[messages.value.length - 1]
    if (lastMsg?.role === 'assistant' && !lastMsg.content) {
      lastMsg.content = '❌ 网络连接失败，请检查你的网络后重试。'
    }
  } finally {
    isLoading.value = false
    scrollToBottom()
  }
}

// ===== 点击预设问题 =====
const askPresetQuestion = (question) => {
  userInput.value = question
  sendMessage()
}

// ===== 监听消息变化并持久化 =====
watch(messages, (newMessages) => {
  if (newMessages.length > 0) {
    localStorage.setItem(getMessagesKey(), JSON.stringify(newMessages))
  } else {
    localStorage.removeItem(getMessagesKey())
  }
}, { deep: true })

// ===== 组件挂载时恢复消息和预设问题 =====
onMounted(() => {
  // 恢复消息
  const saved = localStorage.getItem(getMessagesKey())
  if (saved) {
    try {
      const parsed = JSON.parse(saved)
      if (parsed.length > 0) {
        messages.value = parsed
        nextTick(scrollToBottom)
      }
    } catch (e) {
      console.warn('恢复消息失败:', e)
    }
  }

  // 恢复预设问题
  const savedPresets = localStorage.getItem(getPresetsKey())
  if (savedPresets) {
    try {
      const parsed = JSON.parse(savedPresets)
      if (parsed.length > 0) {
        dynamicPresets.value = parsed
      }
    } catch (e) {
      console.warn('恢复预设问题失败:', e)
    }
  }
})
</script>

<style scoped>
.ai-toggle-btn {
  position: fixed;
  bottom: 30px;
  right: 30px;
  z-index: 1000;
  width: 56px;
  height: 56px;
  font-size: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  background: #e67e22;
  color: #fff;
  border: none;
}
.ai-toggle-btn:hover {
  background: #d35400;
}

.chat-container {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  margin-bottom: 12px;
  min-height: 200px;
}

.welcome {
  text-align: center;
  color: #666;
  padding: 20px 0;
}
.welcome p {
  margin: 6px 0;
}
.hint {
  font-size: 13px;
  color: #999;
}

.preset-questions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 12px;
}

.preset-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 8px 0;
  border-top: 1px solid #eee;
  margin-top: 8px;
}
.preset-label {
  font-size: 13px;
  color: #888;
  margin-right: 4px;
  line-height: 28px;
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

.message {
  display: flex;
  margin-bottom: 12px;
}
.message.user {
  justify-content: flex-end;
}
.message .bubble {
  max-width: 80%;
  padding: 12px 16px;
  border-radius: 16px;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  background: #fff;
  color: #333;
  border: 1px solid #e4e7ed;
  border-bottom-left-radius: 4px;
}
.message.user .bubble {
  background: #e67e22;
  color: #fff;
  border: none;
  border-bottom-right-radius: 4px;
}
.message.assistant .bubble {
  background: #fff;
  color: #333;
  border: 1px solid #e4e7ed;
  border-bottom-left-radius: 4px;
}
.typing {
  color: #999;
  font-style: italic;
}

.input-area {
  display: flex;
  gap: 10px;
}
.input-area .el-input {
  flex: 1;
}
</style>