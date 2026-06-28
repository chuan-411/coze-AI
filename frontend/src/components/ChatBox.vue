<template>
  <div class="chat-box">
    <div class="messages" ref="messagesContainer" v-loading="isLoading" element-loading-text="AI 思考中...">
      <div v-if="messages.length === 0" class="welcome">
        <button class="back-home-btn" @click="$emit('show-home')">🏠 返回首页</button>
        <p>👋 你好！我是你的智能美食助手</p>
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
        <div v-for="(msg, idx) in messages" :key="idx" :class="['message', msg.role]">
          <div class="bubble" v-html="formatContent(msg.content)"></div>
        </div>
        <div v-if="isLoading && messages.length > 0 && !messages[messages.length-1].content" class="message ai">
          <div class="bubble typing">正在思考...</div>
        </div>
      </div>
    </div>

    <div class="preset-bar" v-if="presetQuestions.length > 0">
      <span class="preset-label">💡 你可以继续问我：</span>
      <el-tag
        v-for="q in presetQuestions"
        :key="q"
        class="preset-tag"
        @click="askPresetQuestion(q)"
      >{{ q }}</el-tag>
    </div>

    <div class="input-area">
      <el-select v-model="selectedBot" size="default" style="width: 130px; flex-shrink: 0;">
        <el-option label="美食推荐" value="recommend" />
        <el-option label="路线规划" value="route" />
        <el-option label="预算测算" value="budget" />
        <el-option label="避雷测评" value="avoidPit" />
      </el-select>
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
import { ref, watch, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  initialMessage: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['sent', 'show-home'])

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

const getHistoryKey = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      return `chatHistoryList_${user.id}`
    } catch {}
  }
  return 'chatHistoryList_guest'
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
const historyList = ref([])
const showHistory = ref(false)
const currentHistoryId = ref(null)
const presetQuestions = ref([
  '推荐一家北京的特色餐厅',
  '国内有哪些值得打卡的美食？',
  '适合周末和朋友聚餐的餐厅类型？'
])

const userInput = ref('')
const selectedBot = ref('recommend')
const isLoading = ref(false)
const messagesContainer = ref(null)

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

const loadHistoryList = () => {
  const saved = localStorage.getItem(getHistoryKey())
  if (saved) {
    try { historyList.value = JSON.parse(saved) } catch { historyList.value = [] }
  } else {
    historyList.value = []
  }
}

const saveHistoryList = () => {
  localStorage.setItem(getHistoryKey(), JSON.stringify(historyList.value))
}

const saveCurrentConversation = () => {
  if (messages.value.length === 0) return
  if (currentHistoryId.value !== null) return
  const title = messages.value[0]?.content?.slice(0, 30) || '新对话'
  const id = Date.now()
  historyList.value.unshift({ id, title, messages: JSON.parse(JSON.stringify(messages.value)) })
  if (historyList.value.length > 20) historyList.value = historyList.value.slice(0, 20)
  saveHistoryList()
}

const loadHistory = (row) => {
  const entry = historyList.value.find(item => item.id === row.id)
  if (entry) {
    messages.value = JSON.parse(JSON.stringify(entry.messages))
    currentHistoryId.value = row.id
    showHistory.value = false
    nextTick(scrollToBottom)
  }
}

const deleteHistory = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除这条历史对话吗？', '提示', { type: 'warning' })
    historyList.value = historyList.value.filter(item => item.id !== id)
    saveHistoryList()
    if (currentHistoryId.value === id) {
      messages.value = []
      currentHistoryId.value = null
      localStorage.removeItem(getStorageKey())
    }
  } catch {}
}

const newConversation = () => {
  if (messages.value.length > 0 && currentHistoryId.value === null) {
    saveCurrentConversation()
  }
  messages.value = []
  currentHistoryId.value = null
  showHistory.value = false
  presetQuestions.value = []
  localStorage.removeItem(getStorageKey())
  localStorage.removeItem(getPresetsKey())
  ElMessage.success('已开启新对话')
}

const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN', { hour12: false })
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

    // 1. 先尝试按序号拆分（如 "1. xxx 2. yyy"）
    const numbered = questionsText.match(/\d+[.、]\s*[^\n]+/g)
    if (numbered && numbered.length > 0) {
      questions = numbered.map(q => q.replace(/^\d+[.、]\s*/, '').replace(/[，。？！]$/, '').trim())
    }

    // 2. 如果没按序号拆分，尝试按中文顿号 "、" 拆分
    if (questions.length === 0 && questionsText.includes('、')) {
      const parts = questionsText.split(/[、，,，\n]+/)
      questions = parts
        .map(s => s.trim())
        .filter(s => s.length > 3)
    }

    // 3. 如果按顿号拆分失败，尝试按问号拆分
    if (questions.length === 0) {
      const parts = questionsText.split(/[？?]+/)
      questions = parts
        .map(s => s.trim())
        .filter(s => s.length > 3)
    }

    // 4. 如果按问号拆分失败，尝试按换行拆分
    if (questions.length === 0) {
      const parts = questionsText.split('\n')
      questions = parts
        .map(s => s.trim())
        .filter(s => s.length > 3)
    }

    // 5. 最后手段：按中文逗号或英文逗号拆分
    if (questions.length === 0) {
      const parts = questionsText.split(/[，,]+/)
      questions = parts
        .map(s => s.trim())
        .filter(s => s.length > 3)
    }

    // 清理每个问题末尾的多余标点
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
  currentHistoryId.value = null
  let userMsg = userInput.value

  try {
    const pos = await getUserPosition()
    if (pos) {
      const addr = await getAddressFromCoords(pos.latitude, pos.longitude)
      if (addr) {
        // ✅ 只显示城市名，不显示经纬度
        userMsg = `我的位置在：${addr}。${userMsg}`
      } else {
        // 降级方案：如果无法获取地址，显示经纬度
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
  }
}

watch(() => props.initialMessage, (newVal) => {
  if (newVal && newVal.trim()) {
    userInput.value = newVal
    sendMessage()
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
.back-home-btn {
  background: rgba(230, 126, 34, 0.1);
  color: #e67e22;
  border: 1px solid #e67e22;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 13px;
  cursor: pointer;
  margin-bottom: 16px;
  transition: all 0.2s;
}
.back-home-btn:hover {
  background: #e67e22;
  color: white;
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

.preset-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-top: 1px solid #f0ebe6;
  background: #faf8f6;
}
.preset-label {
  font-size: 13px;
  color: #888;
  margin-right: 4px;
  line-height: 28px;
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