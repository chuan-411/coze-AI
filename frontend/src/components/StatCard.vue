<template>
  <div class="stat-card">
    <div class="stat-num">{{ number }}</div>
    <div class="stat-label">{{ label }}</div>
  </div>
</template>

<script setup>
defineProps({
  number: { type: [Number, String], default: 0 },
  label: { type: String, default: '' }
})
</script>

<style scoped>
.stat-card {
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(8px);
  padding: 16px 24px;
  border-radius: 14px;
  text-align: center;
  min-width: 100px;
}

.stat-card .stat-num {
  font-size: 32px;
  font-weight: 700;
}

.stat-card .stat-label {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 4px;
}
</style>