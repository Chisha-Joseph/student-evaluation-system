<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">My evaluation result</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · total = base score + approved bonus − deductions</p>
      </div>
      <el-button type="primary" :loading="exporting" @click="exportReport">
        <el-icon><Download /></el-icon> Export Excel report
      </el-button>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="score-card">
          <div class="label">Base score</div>
          <div class="value">{{ formatPoints(data?.baseScore) }}</div>
          <div class="hint">Entered by your advisor</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="score-card">
          <div class="label">Bonus points</div>
          <div class="value plus">+{{ formatPoints(data?.bonusPoints) }}</div>
          <div class="hint">{{ data?.bonusItems?.length || 0 }} approved item(s)</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="score-card">
          <div class="label">Deduction points</div>
          <div class="value minus">-{{ formatPoints(data?.deductionPoints) }}</div>
          <div class="hint">{{ data?.deductionItems?.length || 0 }} record(s)</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="score-card total">
          <div class="label">Total score</div>
          <div class="value">{{ formatPoints(data?.totalScore) }}</div>
          <div class="hint">Class rank {{ data?.classRank || '—' }} / {{ data?.classSize || '—' }}</div>
        </el-card>
      </el-col>
    </el-row>

    <div class="card-block" style="margin-top: 16px">
      <h3 class="section-title">Student information</h3>
      <div class="detail-grid">
        <div class="label">Student number</div>
        <div>{{ data?.studentNo || '—' }}</div>
        <div class="label">Name</div>
        <div>{{ data?.studentName || '—' }}</div>
        <div class="label">Class</div>
        <div>{{ data?.className || '—' }}</div>
        <div class="label">Major</div>
        <div>{{ data?.majorName || '—' }}</div>
        <div class="label">Class rank</div>
        <div>{{ data?.classRank || '—' }} of {{ data?.classSize || '—' }}</div>
        <div class="label">Major rank</div>
        <div>{{ data?.majorRank || '—' }} of {{ data?.majorSize || '—' }}</div>
      </div>
    </div>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :md="12" :xs="24">
        <div class="card-block">
          <h3 class="section-title">Bonus items counted</h3>
          <el-table :data="data?.bonusItems || []" size="small" empty-text="No approved bonus items">
            <el-table-column prop="categoryName" label="Category" min-width="150" />
            <el-table-column prop="title" label="Item" min-width="200" show-overflow-tooltip />
            <el-table-column label="Points" width="80" align="right">
              <template #default="{ row }">{{ formatPoints(row.points) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :md="12" :xs="24">
        <div class="card-block">
          <h3 class="section-title">Deduction items</h3>
          <el-table :data="data?.deductionItems || []" size="small" empty-text="No deductions recorded">
            <el-table-column prop="categoryName" label="Type" min-width="150" />
            <el-table-column prop="reason" label="Reason" min-width="200" show-overflow-tooltip />
            <el-table-column label="Points" width="80" align="right">
              <template #default="{ row }">-{{ formatPoints(row.points) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { rankingApi, scoreApi, downloadBlob } from '@/api'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { formatPoints } from '@/utils/format'

const app = useAppStore()
const auth = useAuthStore()

const data = ref(null)
const loading = ref(false)
const exporting = ref(false)

async function load() {
  loading.value = true
  try {
    data.value = await scoreApi.me(app.semester)
  } finally {
    loading.value = false
  }
}

async function exportReport() {
  exporting.value = true
  try {
    const blob = await rankingApi.exportStudent(auth.user.id, app.semester)
    downloadBlob(blob, `evaluation-report-${auth.user.realName}-${app.semester}.xlsx`)
    ElMessage.success('Report downloaded')
  } finally {
    exporting.value = false
  }
}

onMounted(load)
watch(() => app.semester, load)
</script>

<style scoped>
.score-card {
  border: 1px solid #e8edf5;
  margin-bottom: 16px;
}

.score-card .label {
  font-size: 12px;
  color: #8492a6;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.score-card .value {
  font-size: 28px;
  font-weight: 600;
  margin: 8px 0 4px;
  color: #1f2d3d;
}

.score-card .plus {
  color: #2e9e6b;
}

.score-card .minus {
  color: #d9534f;
}

.score-card.total .value {
  color: #2f6fed;
}

.score-card .hint {
  font-size: 12px;
  color: #a3adba;
}
</style>
