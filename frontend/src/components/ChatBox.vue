<template>
  <div class="chat-box">
    <div v-if="isLoading" class="loading-bar">
      <div class="loading-progress"></div>
      <span class="loading-text">AI 思考中...</span>
    </div>

    <div class="messages" ref="messagesContainer">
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
      <div v-else>
        <div v-for="(msg, idx) in messages" :key="idx" :class="['message', msg.role]">
          <div class="bubble" v-html="formatContent(msg.content)"></div>
        </div>
        <div v-if="isLoading" class="message ai">
          <div class="bubble typing">正在思考...</div>
        </div>
      </div>
    </div>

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
import { ref, watch, onMounted, nextTick, computed, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  initialMessage: { type: String, default: '' },
  botType: { type: String, default: 'recommend' }
})

const botLabels = {
  recommend: '美食推荐',
  route: '路线规划',
  budget: '预算测算',
  avoidPit: '避雷测评'
}
const currentBotLabel = computed(() => botLabels[props.botType] || '美食推荐')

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
let isStreaming = false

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
  if (!isLoading.value) {
    nextTick(scrollToBottom)
  }
}, { deep: true })

// ===== 定位相关 =====
const getUserPosition = () => {
  return new Promise((resolve) => {
    if (!navigator.geolocation) {
      resolve(null)
      return
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        resolve({ latitude: position.coords.latitude, longitude: position.coords.longitude })
      },
      () => resolve(null),
      { timeout: 15000, enableHighAccuracy: false, maximumAge: 120000 }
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

const needLocation = (text) => {
  if (!text) return false
  const keywords = ['附近', '周边', '当前位置', '附近有什么', '离我', '在这里', '我附近', '旁边的', '周围的']
  return keywords.some(kw => text.includes(kw))
}

// ===== 预设问题处理 =====
const extractPresets = (reply) => {
  const match = reply.match(/你可以继续问我[：:]\s*([\s\S]*?)$/)
  if (match) {
    const questionsText = match[1].trim()
    let questions = []
    const numbered = questionsText.match(/\d+[.、]\s*[^\n]+/g)
    if (numbered) questions = numbered.map(q => q.replace(/^\d+[.、]\s*/, '').replace(/[，。？！]$/, '').trim())
    if (questions.length === 0) {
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

// ===== 核心发送消息（流式，逐字显示） =====
async function sendMessage() {
  if (!userInput.value.trim() || isLoading.value) return
  if (isStreaming) {
    ElMessage.warning('正在处理上一个问题，请稍候...')
    return
  }

  let userMsg = userInput.value

  if (needLocation(userMsg)) {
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
    } catch (e) { /* ignore */ }
  }

  messages.value.push({ role: 'user', content: userMsg })
  userInput.value = ''
  isLoading.value = true
  isStreaming = true

  const aiMsgIndex = messages.value.length
  messages.value.push({ role: 'ai', content: '' })

  try {
    const response = await fetch(`/api/ai/chat/stream?botType=${selectedBot.value}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(userMsg)
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }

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
        const trimmedLine = line.trim()
        if (!trimmedLine) continue

        let data = trimmedLine
        if (data.startsWith('data:')) {
          data = data.slice(5).trim()
        }
        if (data === '[DONE]' || data === 'event:') continue

        try {
          const parsed = JSON.parse(data)

          // ✅ 关键修复：只使用 content 字段，忽略 reasoning_content
          if (parsed.type === 'answer') {
            // content 可能是字符串，也可能是空
            const text = parsed.content || ''
            if (text && typeof text === 'string') {
              fullReply += text
              messages.value[aiMsgIndex].content = fullReply
              localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
            }
          }
        } catch (e) {
          // 忽略非 JSON 行
          console.debug('跳过非 JSON 行:', data)
        }
      }
    }

    // 流结束
    const finalReply = messages.value[aiMsgIndex].content
    if (finalReply) {
      extractPresets(finalReply)
      const cleanContent = cleanReply(finalReply)
      if (cleanContent && cleanContent.length > 0) {
        messages.value[aiMsgIndex].content = cleanContent
        localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
      }
    } else {
      // 如果最终内容为空，给出默认提示
      messages.value[aiMsgIndex].content = '（AI 未返回有效内容，请重试）'
      localStorage.setItem(getStorageKey(), JSON.stringify(messages.value))
    }

  } catch (error) {
    console.error('请求失败:', error)
    if (!error.message?.includes('aborted')) {
      messages.value[aiMsgIndex].content = '（请求失败，请重试）'
      ElMessage.error('请求失败，请检查网络')
    }
  } finally {
    isLoading.value = false
    isStreaming = false
    initialMessageSent = false
    nextTick(scrollToBottom)
  }
}

// ===== 组件卸载时，不取消请求 =====
onBeforeUnmount(() => {
  // 什么都不做，让请求继续
})

// ===== 清空消息 =====
const clearMessages = () => {
  messages.value = []
  presetQuestions.value = ['推荐一家特色餐厅', '附近有什么好吃的？', '适合美食推荐的餐厅推荐']
  initialMessageSent = false
  localStorage.removeItem(getStorageKey())
  localStorage.removeItem(getPresetsKey())
  window.__pendingStream = null
}

// ===== 加载历史消息 =====
const loadHistoryMessages = (historyMessages) => {
  if (!historyMessages || historyMessages.length === 0) return
  messages.value = JSON.parse(JSON.stringify(historyMessages))
  initialMessageSent = true
  nextTick(scrollToBottom)
}

defineExpose({
  clearMessages,
  loadHistoryMessages,
  messages
})

// ===== 监听 initialMessage =====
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
    const botNames = { recommend: '美食推荐', route: '路线规划', budget: '预算测算', avoidPit: '避雷测评' }
    presetQuestions.value = [`推荐一家特色餐厅`, `附近有什么好吃的？`, `适合${botNames[newVal] || ''}的餐厅推荐`]
  }
}, { immediate: true })

onMounted(() => {
  loadCurrentMessages()
  if (window.__pendingStream) {
    window.__pendingStream = null
  }
  scrollToBottom()
})
</script>

<style scoped>
/* 样式不变（略）—— 保持原样即可 */
.chat-box {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  background: #fff;
  overflow: hidden;
  position: relative;
}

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
  0% { left: -100%; width: 30%; }
  50% { left: 30%; width: 40%; }
  100% { left: 100%; width: 30%; }
}
.loading-text {
  position: relative;
  font-size: 12px;
  color: #e67e22;
  background: #fff;
  padding: 0 10px;
  border-radius: 0 0 8px 8px;
  box-shadow: 0 1px 4px rgba(0,0,0,0.05);
}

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
.welcome p { margin: 8px 0; }
.hint { font-size: 13px; color: #999; }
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
.message.user { justify-content: flex-end; }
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
.input-area .el-input { flex: 1; }
</style>