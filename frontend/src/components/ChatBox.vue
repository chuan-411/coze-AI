<template>
  <div class="chat-box">
    <!-- 顶部工具栏 -->
    <div class="chat-toolbar">
      <el-button-group>
        <el-button
          size="small"
          :type="showHistory ? 'primary' : 'default'"
          @click="showHistory = !showHistory"
        >
          📜 历史对话 ({{ historyList.length }})
        </el-button>
        <el-button size="small" type="success" @click="newConversation">
          ➕ 新对话
        </el-button>
      </el-button-group>
    </div>

    <!-- 历史列表 -->
    <el-collapse-transition>
      <div v-show="showHistory" class="history-list">
        <el-table :data="historyList" style="width: 100%" size="small" @row-click="loadHistory">
          <el-table-column prop="title" label="标题" min-width="140" show-overflow-tooltip />
          <el-table-column prop="id" label="时间" width="150">
            <template #default="{ row }">
              {{ formatTime(row.id) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="60" align="center">
            <template #default="{ row }">
              <el-button
                type="danger"
                size="small"
                text
                @click.stop="deleteHistory(row.id)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="historyList.length === 0" class="empty-history">暂无历史对话</div>
      </div>
    </el-collapse-transition>

    <!-- 消息区域 -->
    <div class="messages" ref="messagesContainer" v-loading="isLoading" element-loading-text="AI 思考中...">
      <div v-for="(msg, idx) in messages" :key="idx" class="message-wrapper">
        <div :class="['message', msg.role]">
          <div class="content" v-html="msg.content"></div>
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
import { ElMessage, ElMessageBox } from 'element-plus'

const STORAGE_KEY = 'chatMessages'
const HISTORY_KEY = 'chatHistoryList'

const messages = ref([])
const historyList = ref([])
const showHistory = ref(false)
const currentHistoryId = ref(null)

const loadHistoryList = () => {
  const saved = localStorage.getItem(HISTORY_KEY)
  if (saved) {
    try { historyList.value = JSON.parse(saved) } catch { historyList.value = [] }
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
      localStorage.removeItem(STORAGE_KEY)
    }
    ElMessage.success('已删除')
  } catch { /* 取消 */ }
}

const newConversation = () => {
  if (messages.value.length > 0 && currentHistoryId.value === null) {
    saveCurrentConversation()
  }
  messages.value = []
  currentHistoryId.value = null
  showHistory.value = false
  localStorage.removeItem(STORAGE_KEY)
  ElMessage.success('已开启新对话')
}

const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN', { hour12: false })
}

const loadCurrentMessages = () => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved) {
    try { messages.value = JSON.parse(saved) } catch { messages.value = [] }
  }
}

watch(messages, (newMessages) => {
  if (newMessages.length > 0) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(newMessages))
  }
  nextTick(scrollToBottom)
}, { deep: true })

const userInput = ref('')
const selectedBot = ref('recommend')
const isLoading = ref(false)
const messagesContainer = ref(null)

const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

const sendMessage = async () => {
  if (!userInput.value.trim() || isLoading.value) return
  currentHistoryId.value = null
  const userMsg = userInput.value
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
    ElMessage.error('请求失败，请检查网络')
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  loadHistoryList()
  loadCurrentMessages()
  nextTick(scrollToBottom)
})
</script>

<style scoped>
.chat-box {
  display: flex;
  flex-direction: column;
  height: 600px;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
  overflow: hidden;
}
.chat-toolbar {
  padding: 10px 16px;
  background: #fafafa;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}
.history-list {
  max-height: 200px;
  overflow-y: auto;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}
.history-list .empty-history {
  padding: 16px;
  text-align: center;
  color: #999;
}
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  background: #f8f9fa;
}
.message-wrapper {
  display: flex;
  margin-bottom: 14px;
}
.message {
  max-width: 80%;
  padding: 10px 16px;
  border-radius: 16px;
  line-height: 1.7;
  word-break: break-word;
  box-shadow: 0 1px 2px rgba(0,0,0,0.04);
}
.message.user {
  background: #e67e22;
  color: #fff;
  margin-left: auto;
  border-bottom-right-radius: 4px;
}
.message.ai {
  background: #fff;
  border: 1px solid #e8ddd2;
  color: #333;
  border-bottom-left-radius: 4px;
}
.message.ai .content {
  white-space: pre-wrap;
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