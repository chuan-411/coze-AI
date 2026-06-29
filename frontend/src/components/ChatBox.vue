<template>
  <div class="chat-box">
    <div class="messages" ref="messagesContainer" v-loading="isLoading" element-loading-text="AI 思考中...">
      <!-- 欢迎页 -->
      <div v-if="messages.length === 0" class="welcome">
        <p>👋 你好！我是你的智能美食助手</p>
        <p class="hint">{{ currentBotLabel }}模式 · 试试下面的问题，或者直接输入你的疑问</p>
        <div class="preset-questions">
          <el-tag
            v-for="q in presetQuestions"
            :key="q"
            class="preset-tag"
            @click="askPresetQuestion(q)"
          >{{ q }}</el-tag>
        </div>
      </div>
      <!-- 聊天消息 -->
      <div v-else>
        <div v-for="(msg, idx) in messages" :key="idx" :class="['message', msg.role]">
          <div class="bubble" v-html="formatContent(msg.content)"></div>
        </div>
        <div v-if="isLoading && messages.length > 0 && !messages[messages.length-1].content" class="message ai">
          <div class="bubble typing">正在思考...</div>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="input-area">
      <el-input
        v-model="userInput"
        placeholder="输入你的问题，按 Enter 发送"
        clearable
        @keyup.enter="sendMessage"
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
import { ref, watch, onMounted, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  initialMessage: {
    type: String,
    default: ''
  },
  botType: {
    type: String,
    default: 'recommend'
  }
})

const emit = defineEmits(['sent', 'show-home'])

// ===== 智能体名称映射 =====
const botLabels = {
  recommend: '美食推荐',
  route: '路线规划',
  budget: '预算测算',
  avoidPit: '避雷测评'
}
const currentBotLabel = computed(() => botLabels[props.botType] || '美食推荐')

// ===== 存储 key =====
const getStorageKey = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      return `chatMessages_${user.id}`
    } catch {}
  }
  return 'chatMessages_guest'
}
const getPresetsKey = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      return `chat_presets_${user.id}`
    } catch {}
  }
  return 'chat_presets_guest'
}

const messages = ref([])
const presetQuestions = ref([
  '推荐一家特色餐厅',
  '附近有什么好吃的？',
  '适合美食推荐的餐厅推荐'
])

const userInput = ref('')
const selectedBot = ref(props.botType)
const isLoading = ref(false)
const messagesContainer = ref(null)
let initialMessageSent = false

const formatContent = (content) => {
  if (!content) return ''
  return content.replace(/\n/g, '<br>')
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

const loadCurrentMessages = () => {
  const saved = localStorage.getItem(getStorageKey())
  if (saved) {
    try { messages.value = JSON.parse(saved) } catch { messages.value = [] }
  }
}

watch(messages, (newMessages) => {
  if (newMessages.length > 0) {
    localStorage.setItem(getStorageKey(), JSON.stringify(newMessages))
  }
  nextTick(scrollToBottom)
}, { deep: true })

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

const getAddressFromCoords = async (lat, lng) => {
  try {
    const key = 'd25efe01f7c467538b9c8efd59c4f601'
    const url = `https://restapi.amap.com/v3/geocode/regeo?location=${lng},${lat}&key=${key}&output=json`
    const res = await fetch(url)
    const data = await res.json()
    if (data.status === '1' && data.regeocode) {
      const addr = data.regeocode.addressComponent
      const city = addr.city || addr.province || ''
      const district = addr.district || ''
      return city + district
    }
    return null
  } catch { return null }
}

const extractPresets = (reply) => {
  const match = reply.match(/你可以继续问我[：:]\s*([\s\S]*?)$/)
  if (match) {
    const questionsText = match[1].trim()
    let questions = []

    const numbered = questionsText.match(/\d+[.、]\s*[^\n]+/g)
    if (numbered && numbered.length > 0) {
      questions = numbered.map(q => q.replace(/^\d+[.、]\s*/, '').replace(/[，。？！]$/, '').trim())
    }

    if (questions.length === 0 && questionsText.includes('、')) {
      const parts = questionsText.split(/[、，,，\n]+/)
      questions = parts.map(s => s.trim()).filter(s => s.length > 3)
    }

    if (questions.length === 0) {
      const parts = questionsText.split(/[？?]+/)
      questions = parts.map(s => s.trim()).filter(s => s.length > 3)
    }

    if (questions.length === 0) {
      const parts = questionsText.split('\n')
      questions = parts.map(s => s.trim()).filter(s => s.length > 3)
    }

    if (questions.length === 0) {
      const parts = questionsText.split(/[，,]+/)
      questions = parts.map(s => s.trim()).filter(s => s.length > 3)
    }

    questions = questions.map(q => q.replace(/[，。、！!]+$/, '').trim())

    if (questions.length > 0) {
      presetQuestions.value = questions.slice(0, 3)
      localStorage.setItem(getPresetsKey(), JSON.stringify(presetQuestions.value))
      return true
    }
  }
  return false
}

const cleanReply = (reply) => {
  const index = reply.search(/你可以继续问我[：:]/)
  if (index !== -1) return reply.substring(0, index).trim()
  return reply.trim()
}

function askPresetQuestion(question) {
  userInput.value = question
  sendMessage()
}

async function sendMessage() {
  if (!userInput.value.trim() || isLoading.value) return
  let userMsg = userInput.value

  try {
    const pos = await getUserPosition()
    if (pos) {
      const addr = await getAddressFromCoords(pos.latitude, pos.longitude)
      if (addr) {
        userMsg = `我的位置在：${addr}。${userMsg}`
      } else {
        userMsg = `我的位置在：${pos.latitude},${pos.longitude}。${userMsg}`
      }
    }
  } catch {}

  messages.value.push({ role: 'user', content: userMsg })
  userInput.value = ''
  isLoading.value = true

  const aiMsgIndex = messages.value.length
  messages.value.push({ role: 'ai', content: '' })

  try {
    const response = await fetch(`/api/ai/chat/stream?botType=${selectedBot.value}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(userMsg)
    })

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullReply = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (!line.trim()) continue
        let data = line.trim()
        while (data.startsWith('data:')) data = data.slice(5).trim()
        if (data === '[DONE]') continue

        try {
          const parsed = JSON.parse(data)
          if (parsed.type === 'answer' && parsed.content) {
            const currentContent = messages.value[aiMsgIndex].content
            if (parsed.content !== currentContent) {
              fullReply += parsed.content
              messages.value[aiMsgIndex].content = fullReply
            }
          }
        } catch (e) { }
      }
    }

    const finalReply = messages.value[aiMsgIndex].content
    extractPresets(finalReply)
    const cleanContent = cleanReply(finalReply)
    if (cleanContent && cleanContent.length > 0) {
      messages.value[aiMsgIndex].content = cleanContent
    }

  } catch (error) {
    console.error('请求失败:', error)
    messages.value[aiMsgIndex].content = '（请求失败，请重试）'
    ElMessage.error('请求失败，请检查网络')
  } finally {
    isLoading.value = false
    // 重置标志位，允许下次 initialMessage 触发
    initialMessageSent = false
  }
}

// ===== 清空消息（外部调用） =====
const clearMessages = () => {
  messages.value = []
  presetQuestions.value = [
    '推荐一家特色餐厅',
    '附近有什么好吃的？',
    '适合美食推荐的餐厅推荐'
  ]
  initialMessageSent = false
  localStorage.removeItem(getStorageKey())
  localStorage.removeItem(getPresetsKey())
}

// ===== 加载历史消息（外部调用） =====
const loadHistoryMessages = (historyMessages) => {
  if (!historyMessages || historyMessages.length === 0) return
  messages.value = JSON.parse(JSON.stringify(historyMessages))
  initialMessageSent = true
  nextTick(scrollToBottom)
}

// ===== 暴露方法给父组件 =====
defineExpose({
  clearMessages,
  loadHistoryMessages,
  messages
})

// ===== 监听 initialMessage 变化，自动发送 =====
watch(() => props.initialMessage, (newVal) => {
  if (newVal && newVal.trim() && !initialMessageSent) {
    initialMessageSent = true
    userInput.value = newVal
    nextTick(() => {
      sendMessage()
    })
  }
}, { immediate: true })

watch(() => props.botType, (newVal) => {
  if (newVal) {
    selectedBot.value = newVal
    const botNames = {
      recommend: '美食推荐',
      route: '路线规划',
      budget: '预算测算',
      avoidPit: '避雷测评'
    }
    presetQuestions.value = [
      `推荐一家特色餐厅`,
      `附近有什么好吃的？`,
      `适合${botNames[newVal] || ''}的餐厅推荐`
    ]
  }
}, { immediate: true })

onMounted(() => {
  loadCurrentMessages()
  scrollToBottom()
})
</script>

<style scoped>
.chat-box {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  background: #fff;
  overflow: hidden;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  background: #f8f9fa;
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
  box-shadow: 0 1px 2px rgba(0,0,0,0.04);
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
.typing {
  color: #999;
  font-style: italic;
}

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