<template>
  <div class="rank-card">
    <div class="rank-header">
      <h2>{{ title }}</h2>
      <span class="rank-sub">{{ subtitle }}</span>
    </div>
    <div class="rank-list">
      <div
        v-for="(item, idx) in items"
        :key="item.id"
        class="rank-item"
        @click="$emit('click', item)"
      >
        <div class="rank-index" :class="'rank-' + (idx + 1)">{{ idx + 1 }}</div>
        <img v-lazy="getImage(item)" :alt="item.name" class="rank-img" />
        <div class="rank-info">
          <div class="rank-name">{{ item.name }}</div>
          <div class="rank-meta">
            <el-tag size="small" :type="tagType">{{ item.cuisine }}</el-tag>
            <span class="rank-rating">★ {{ item.rating }}</span>
          </div>
          <div class="rank-value">
            {{ label }} <b>{{ item[valueField] }}</b> {{ unit }} · 人均 ¥{{ item.avgPrice }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  items: { type: Array, default: () => [] },
  label: { type: String, default: '' },
  valueField: { type: String, default: '' },
  unit: { type: String, default: '' },
  tagType: { type: String, default: 'warning' },
  getImage: { type: Function, required: true }
})

defineEmits(['click'])
</script>

<style scoped>
.rank-card {
  flex: 1;
  min-width: 340px;
  background: white;
  border-radius: 20px;
  padding: 24px 26px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  transition: all 0.3s ease;
}

.rank-card:hover {
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.rank-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 14px;
  border-bottom: 1px dashed #f1e6d3;
  padding-bottom: 10px;
}

.rank-header h2 {
  margin: 0;
  font-size: 18px;
  color: #2c3e50;
}

.rank-sub {
  font-size: 12px;
  color: #999;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px;
  border-radius: 12px;
  background: #faf7f1;
  cursor: pointer;
  transition: 0.2s;
}

.rank-item:hover {
  background: #fff2dc;
  transform: translateX(3px);
}

.rank-index {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: #bdc3c7;
  color: white;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.rank-index.rank-1 { background: #e74c3c; }
.rank-index.rank-2 { background: #f39c12; }
.rank-index.rank-3 { background: #f1c40f; color: #333; }
.rank-index.rank-4, .rank-index.rank-5 { background: #95a5a6; }

.rank-img {
  width: 56px;
  height: 56px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
  background: #f5f0eb;
}

.rank-info {
  flex: 1;
  min-width: 0;
}

.rank-name {
  font-size: 15px;
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 2px;
  font-size: 12px;
}

.rank-rating {
  color: #e67e22;
  font-weight: 600;
}

.rank-value {
  font-size: 12px;
  color: #666;
}

.rank-value b {
  color: #e67e22;
  font-size: 13px;
}
</style>