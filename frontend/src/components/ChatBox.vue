<template>
  <div class="chat-box">
    <!-- 消息区域 -->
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

    <!-- 输入区域 -->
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
import { ElMessage } from 'element-plus'

const props = defineProps({
  initialMessage: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['sent', 'show-home'])

const STORAGE_KEY = 'chatMessages'

const messages = ref([])
const userInput = ref('')
const selectedBot = ref('recommend')
const isLoading = ref(false)
const messagesContainer = ref(null)

const presetQuestions = [
  '推荐一家北京的特色餐厅',
  '国内有哪些值得打卡的美食？',
  '适合周末和朋友聚餐的餐厅类型？'
]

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

const loadMessages = () => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved) {
    try { messages.value = JSON.parse(saved) } catch { messages.value = [] }
  }
}

const saveMessages = () => {
  if (messages.value.length > 0) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(messages.value))
  }
}

watch(messages, () => {
  saveMessages()
  scrollToBottom()
}, { deep: true })

watch(() => props.initialMessage, (newVal) => {
  if (newVal && newVal.trim()) {
    userInput.value = newVal
    sendMessage()
  }
}, { immediate: true })

function askPresetQuestion(question) {
  userInput.value = question
  sendMessage()
}

async function sendMessage() {
  if (!userInput.value.trim() || isLoading.value) return

  const userMsg = userInput.value.trim()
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
            messages.value[aiMsgIndex].content += parsed.content
          }
        } catch (e) { }
      }
    }

    emit('sent')
  } catch (error) {
    console.error('请求失败:', error)
    messages.value[aiMsgIndex].content = '（请求失败，请重试）'
    ElMessage.error('请求失败，请检查网络')
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  loadMessages()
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
