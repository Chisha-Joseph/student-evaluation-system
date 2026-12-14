<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Class ranking</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · ties share the same rank</p>
      </div>
      <el-button type="primary" :disabled="!classId" :loading="exporting" @click="exportSheet">
        <el-icon><Download /></el-icon> Export class sheet
      </el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-select v-model="classId" placeholder="Select a class" style="width: 240px" @change="load">
          <el-option v-for="item in classes" :key="item.id"
                     :label="`${item.name} · ${item.majorName} (${item.studentCount})`" :value="item.id" />
        </el-select>
        <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
        <span class="muted" v-if="rows.length">average total {{ average }} · highest {{ rows[0]?.totalScore }}</span>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="Select a class to see the ranking">
        <el-table-column prop="rank" label="Rank" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.rank <= 3" :type="row.rank === 1 ? 'danger' : row.rank === 2 ? 'warning' : 'success'"
                    size="small" effect="light">{{ row.rank }}</el-tag>
            <span v-else>{{ row.rank }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="Student no." width="140" />
        <el-table-column prop="studentName" label="Name" min-width="160" />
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
        <el-table-column label="" width="110" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">Breakdown</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="drawerVisible" title="Score breakdown" size="460px">
      <div v-if="detail">
        <div class="detail-grid">
          <div class="label">Student</div>
          <div>{{ detail.studentName }} ({{ detail.studentNo }})</div>
          <div class="label">Class</div>
          <div>{{ detail.className }}</div>
          <div class="label">Base score</div>
          <div>{{ formatPoints(detail.baseScore) }}</div>
          <div class="label">Bonus</div>
          <div class="plus">+{{ formatPoints(detail.bonusPoints) }}</div>
          <div class="label">Deduction</div>
          <div class="minus">-{{ formatPoints(detail.deductionPoints) }}</div>
          <div class="label">Total</div>
          <div><strong>{{ formatPoints(detail.totalScore) }}</strong></div>
          <div class="label">Class rank</div>
          <div>{{ detail.classRank }} / {{ detail.classSize }}</div>
          <div class="label">Major rank</div>
          <div>{{ detail.majorRank }} / {{ detail.majorSize }}</div>
        </div>

        <el-divider>Bonus items</el-divider>
        <el-table :data="detail.bonusItems" size="small" empty-text="None">
          <el-table-column prop="categoryName" label="Category" min-width="130" />
          <el-table-column prop="title" label="Item" min-width="160" show-overflow-tooltip />
          <el-table-column prop="points" label="Points" width="70" align="right" />
        </el-table>

        <el-divider>Deductions</el-divider>
        <el-table :data="detail.deductionItems" size="small" empty-text="None">
          <el-table-column prop="reason" label="Reason" min-width="200" show-overflow-tooltip />
          <el-table-column prop="points" label="Points" width="70" align="right" />
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { metaApi, rankingApi, scoreApi, downloadBlob } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatPoints } from '@/utils/format'

const app = useAppStore()

const classes = ref([])
const classId = ref(null)
const rows = ref([])
const loading = ref(false)
const exporting = ref(false)
const drawerVisible = ref(false)
const detail = ref(null)

const average = computed(() => {
  if (!rows.value.length) return '0'
  const sum = rows.value.reduce((acc, row) => acc + Number(row.totalScore || 0), 0)
  return (sum / rows.value.length).toFixed(2)
})

async function loadClasses() {
  classes.value = await metaApi.myClasses()
  if (!classId.value && classes.value.length) classId.value = classes.value[0].id
}

async function load() {
  if (!classId.value) return
  loading.value = true
  try {
    rows.value = await rankingApi.classRanking(classId.value, app.semester)
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detail.value = await scoreApi.student(row.studentId, app.semester)
  drawerVisible.value = true
}

async function exportSheet() {
  exporting.value = true
  try {
    const blob = await rankingApi.exportClass(classId.value, app.semester)
    const group = classes.value.find((item) => item.id === classId.value)
    downloadBlob(blob, `ranking-${group?.name || classId.value}-${app.semester}.xlsx`)
    ElMessage.success('Excel sheet downloaded')
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  await loadClasses()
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
