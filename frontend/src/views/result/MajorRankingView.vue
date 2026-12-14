<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Major ranking</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · all classes of the selected major, ranked together</p>
      </div>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-select v-model="majorId" placeholder="Select a major" style="width: 240px" @change="load">
          <el-option v-for="item in majors" :key="item.id" :label="`${item.name} (${item.classCount})`" :value="item.id" />
        </el-select>
        <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
        <span class="muted" v-if="rows.length">{{ rows.length }} student(s) ranked</span>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="Select a major to see the ranking">
        <el-table-column prop="rank" label="Rank" width="80" align="center" />
        <el-table-column prop="studentNo" label="Student no." width="140" />
        <el-table-column prop="studentName" label="Name" min-width="160" />
        <el-table-column prop="className" label="Class" width="120" />
        <el-table-column label="Base" width="100" align="right">
          <template #default="{ row }">{{ formatPoints(row.baseScore) }}</template>
        </el-table-column>
        <el-table-column label="Bonus" width="100" align="right">
          <template #default="{ row }"><span class="plus">+{{ formatPoints(row.bonusPoints) }}</span></template>
        </el-table-column>
        <el-table-column label="Deduction" width="110" align="right">
          <template #default="{ row }"><span class="minus">-{{ formatPoints(row.deductionPoints) }}</span></template>
        </el-table-column>
        <el-table-column label="Total" width="110" align="right">
          <template #default="{ row }"><strong>{{ formatPoints(row.totalScore) }}</strong></template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { metaApi, rankingApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatPoints } from '@/utils/format'

const app = useAppStore()

const majors = ref([])
const majorId = ref(null)
const rows = ref([])
const loading = ref(false)

async function loadMajors() {
  majors.value = await metaApi.majors()
  if (!majorId.value && majors.value.length) majorId.value = majors.value[0].id
}

async function load() {
  if (!majorId.value) return
  loading.value = true
  try {
    rows.value = await rankingApi.majorRanking(majorId.value, app.semester)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadMajors()
  await load()
})

watch(() => app.semester, load)
</script>

<style scoped>
.plus {
  color: #2e9e6b;
}

.minus {
  color: #d9534f;
}
</style>
