<template>
  <div class="chat-page">
    <div class="chat-header">
      <h1>🤖 AI 智能美食助手</h1>
      <p>选择智能体，开始你的美食探索之旅</p>
    </div>
    <ChatBox />
  </div>
</template>

<script setup>
import ChatBox from '../components/ChatBox.vue'
</script>

<style scoped>
.chat-page {
  padding: 24px 32px;
  background: #f8f4ef;
  min-height: 100vh;
}
.chat-header {
  text-align: center;
  margin-bottom: 24px;
}
.chat-header h1 {
  font-size: 32px;
  color: #e67e22;
}
.chat-header p {
  color: #888;
  font-size: 16px;
}
</style>