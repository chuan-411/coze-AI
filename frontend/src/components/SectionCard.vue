<template>
  <div class="section-card" :class="extraClass">
    <div class="section-header" v-if="showHeader">
      <h2>{{ title }}</h2>
      <span class="section-tip">{{ subtitle }}</span>
      <slot name="header-right"></slot>
    </div>
    <slot></slot>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  showHeader: { type: Boolean, default: true },
  extraClass: { type: String, default: '' }
})
</script>

<style scoped>
.section-card {
  background: white;
  border-radius: 20px;
  padding: 24px 28px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  transition: all 0.3s ease;
}

.section-card:hover {
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  transform: translateY(-2px);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
  flex-wrap: wrap;
  gap: 10px;
}

.section-header h2 {
  margin: 0;
  font-size: 20px;
  color: #2c3e50;
}

.section-tip {
  color: #888;
  font-size: 13px;
}
</style>