<template>
  <div class="chat-box">
    <div class="history-toggle">
      <button @click="showHistory = !showHistory" class="history-btn">
        📜 历史对话 ({{ historyList.length }})
      </button>
      <button @click="newConversation" class="new-chat-btn">➕ 新对话</button>
    </div>
    <div v-if="showHistory" class="history-list">
      <div
        v-for="item in historyList"
        :key="item.id"
        class="history-item"
      >
        <span @click="loadHistory(item.id)" class="history-title">{{ item.title }}</span>
        <div class="history-right">
          <span class="history-time">{{ formatTime(item.id) }}</span>
          <button class="delete-btn" @click.stop="deleteHistory(item.id)" title="删除此对话">✕</button>
        </div>
      </div>
      <div v-if="historyList.length === 0" class="empty-history">暂无历史对话</div>
    </div>

    <div class="messages" ref="messagesContainer">
      <div v-for="(msg, idx) in messages" :key="idx" :class="['message', msg.role]">
        <div class="content" v-html="msg.content"></div>
      </div>
    </div>

    <div class="input-area">
      <select v-model="selectedBot">
        <option value="recommend">美食推荐</option>
        <option value="route">路线规划</option>
        <option value="budget">预算测算</option>
        <option value="avoidPit">避雷测评</option>
      </select>
      <input v-model="userInput" placeholder="输入你的问题..." @keyup.enter="sendMessage" />
      <button @click="sendMessage" :disabled="isLoading">发送</button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, nextTick } from 'vue'

const STORAGE_KEY = 'chatMessages'
const HISTORY_KEY = 'chatHistoryList'

const messages = ref([])
const historyList = ref([])
const showHistory = ref(false)
const currentHistoryId = ref(null)

const loadHistoryList = () => {
  const saved = localStorage.getItem(HISTORY_KEY)
  if (saved) {
    try {
      historyList.value = JSON.parse(saved)
    } catch {
      historyList.value = []
    }
  } else {
    historyList.value = []
  }
}

const saveHistoryList = () => {
  localStorage.setItem(HISTORY_KEY, JSON.stringify(historyList.value))
}

const saveCurrentConversation = () => {
  if (messages.value.length === 0) return
  if (currentHistoryId.value !== null) return
  const title = messages.value[0]?.content?.slice(0, 30) || '新对话'
  const id = Date.now()
  historyList.value.unshift({ id, title, messages: JSON.parse(JSON.stringify(messages.value)) })
  if (historyList.value.length > 20) {
    historyList.value = historyList.value.slice(0, 20)
  }
  saveHistoryList()
}

const loadHistory = (id) => {
  const entry = historyList.value.find(item => item.id === id)
  if (entry) {
    messages.value = JSON.parse(JSON.stringify(entry.messages))
    currentHistoryId.value = id
    showHistory.value = false
    nextTick(() => {
      if (messagesContainer.value) {
        messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
      }
    })
  }
}

// 删除历史记录
const deleteHistory = (id) => {
  if (!confirm('确定要删除这条历史对话吗？')) return
  historyList.value = historyList.value.filter(item => item.id !== id)
  saveHistoryList()
  if (currentHistoryId.value === id) {
    messages.value = []
    currentHistoryId.value = null
    localStorage.removeItem(STORAGE_KEY)
  }
}

const newConversation = () => {
  if (messages.value.length > 0 && currentHistoryId.value === null) {
    saveCurrentConversation()
  }
  messages.value = []
  currentHistoryId.value = null
  showHistory.value = false
  localStorage.removeItem(STORAGE_KEY)
}

const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN', { hour12: false })
}

const loadCurrentMessages = () => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved) {
    try {
      messages.value = JSON.parse(saved)
    } catch {
      messages.value = []
    }
  }
}

watch(messages, (newMessages) => {
  if (newMessages.length > 0) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(newMessages))
  }
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}, { deep: true })

const userInput = ref('')
const selectedBot = ref('recommend')
const isLoading = ref(false)
const messagesContainer = ref(null)

const sendMessage = async () => {
  if (!userInput.value.trim() || isLoading.value) return
  currentHistoryId.value = null
  messages.value.push({ role: 'user', content: userInput.value })
  const userMsg = userInput.value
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
            const currentContent = messages.value[aiMsgIndex].content
            if (parsed.content !== currentContent) {
              messages.value[aiMsgIndex].content += parsed.content
            }
          }
        } catch (e) {}
      }
    }
  } catch (error) {
    console.error('流式请求失败:', error)
    messages.value[aiMsgIndex].content += '（请求失败，请重试）'
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  loadHistoryList()
  loadCurrentMessages()
  nextTick(() => {
    if (messagesContainer.value && messages.value.length > 0) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
})
</script>

<style scoped>
.chat-box {
  display: flex;
  flex-direction: column;
  height: 520px;
  border: 1px solid #ddd;
  border-radius: 12px;
  overflow: hidden;
  background: white;
}
.history-toggle {
  display: flex;
  justify-content: space-between;
  padding: 6px 12px;
  background: #f5f0eb;
  border-bottom: 1px solid #e8ddd2;
  flex-shrink: 0;
}
.history-btn, .new-chat-btn {
  background: transparent;
  border: none;
  color: #e67e22;
  cursor: pointer;
  font-size: 13px;
  padding: 4px 8px;
  border-radius: 4px;
}
.history-btn:hover, .new-chat-btn:hover {
  background: #e8ddd2;
}
.history-list {
  max-height: 150px;
  overflow-y: auto;
  background: white;
  border-bottom: 1px solid #e8ddd2;
  flex-shrink: 0;
}
.history-item {
  padding: 8px 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #f0ebe6;
  font-size: 14px;
  cursor: default;
}
.history-title {
  flex: 1;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.history-title:hover {
  color: #e67e22;
}
.history-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.history-time {
  color: #999;
  font-size: 12px;
}
.delete-btn {
  background: transparent;
  border: none;
  color: #ccc;
  cursor: pointer;
  font-size: 14px;
  padding: 0 4px;
  border-radius: 4px;
}
.delete-btn:hover {
  color: #e74c3c;
  background: #fde8e8;
}
.empty-history {
  padding: 12px;
  text-align: center;
  color: #999;
}
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: #faf6f0;
}
.message {
  margin-bottom: 12px;
  max-width: 80%;
  padding: 10px 14px;
  border-radius: 16px;
  line-height: 1.6;
  word-break: break-word;
}
.message.user {
  background: #e67e22;
  color: white;
  align-self: flex-end;
  margin-left: auto;
}
.message.ai {
  background: white;
  border: 1px solid #e8ddd2;
  color: #333;
}
.message.ai .content {
  white-space: pre-wrap;
  line-height: 1.8;
  word-break: break-word;
}
.input-area {
  display: flex;
  gap: 8px;
  padding: 12px;
  border-top: 1px solid #eee;
  background: white;
  flex-shrink: 0;
}
.input-area select {
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px solid #ddd;
}
.input-area input {
  flex: 1;
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px solid #ddd;
  min-width: 120px;
}
.input-area button {
  padding: 8px 20px;
  background: #e67e22;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.input-area button:disabled {
  background: #ccc;
  cursor: not-allowed;
}
</style>