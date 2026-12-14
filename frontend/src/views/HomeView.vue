<script setup>
import { computed, onMounted, ref } from 'vue'
import request from '@/api/request'

const backend = ref('checking...')

const statusType = computed(() => (backend.value === 'UP' ? 'success' : 'info'))

onMounted(async () => {
  try {
    const data = await request.get('/health')
    backend.value = data.status
  } catch {
    backend.value = 'unreachable'
  }
})
</script>

<template>
  <div class="home">
    <el-card class="home__card">
      <template #header>
        <span>Student Comprehensive Evaluation &amp; Conduct Credit Management System</span>
      </template>
      <p>Project scaffold is running.</p>
      <p>
        Backend status:
        <el-tag :type="statusType">{{ backend }}</el-tag>
      </p>
      <p class="home__hint">Vue 3 + Element Plus · Spring Boot 3.5 · MySQL 8.4</p>
    </el-card>
  </div>
</template>

<style scoped>
.home {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f5f7fa;
}

.home__card {
  width: 560px;
}

.home__hint {
  color: #909399;
  font-size: 13px;
}
</style>
