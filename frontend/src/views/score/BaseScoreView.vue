<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Base scores</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · base score plus approved bonus minus deductions = total</p>
      </div>
      <el-button type="primary" :disabled="!rows.length" :loading="saving" @click="saveAll">
        Save all changes
      </el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-select v-model="classId" placeholder="Select a class" style="width: 220px" @change="load">
          <el-option v-for="item in classes" :key="item.id" :label="`${item.name} · ${item.majorName}`" :value="item.id" />
        </el-select>
        <span class="muted" v-if="classId">{{ rows.length }} student(s) · click a cell to edit</span>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="Select a class to load its students">
        <el-table-column prop="studentNo" label="Student no." width="140" />
        <el-table-column prop="studentName" label="Name" min-width="160" />
        <el-table-column label="Base score" width="180">
          <template #default="{ row }">
            <el-input-number v-model="row.baseScore" :min="0" :max="100" :step="0.5" size="small" controls-position="right" />
          </template>
        </el-table-column>
        <el-table-column label="Bonus" width="100" align="right">
          <template #default="{ row }">+{{ formatPoints(row.bonusPoints) }}</template>
        </el-table-column>
        <el-table-column label="Deduction" width="110" align="right">
          <template #default="{ row }">-{{ formatPoints(row.deductionPoints) }}</template>
        </el-table-column>
        <el-table-column label="Preview total" width="130" align="right">
          <template #default="{ row }">
            <strong>{{ formatPoints(previewTotal(row)) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="" width="70" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.dirty" type="warning" size="small">edited</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-alert type="info" :closable="false" show-icon style="margin-top: 16px"
              title="A base score is stored once per student and semester; saving again overwrites the previous value." />
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { metaApi, scoreApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatPoints } from '@/utils/format'

const app = useAppStore()

const classes = ref([])
const classId = ref(null)
const rows = ref([])
const loading = ref(false)
const saving = ref(false)

async function loadClasses() {
  classes.value = await metaApi.myClasses()
  if (!classId.value && classes.value.length) {
    classId.value = classes.value[0].id
  }
}

async function load() {
  if (!classId.value) return
  loading.value = true
  try {
    const data = await scoreApi.classStudents(classId.value, app.semester)
    rows.value = data.map((row) => ({
      ...row,
      baseScore: Number(row.baseScore ?? 0),
      remark: '',
      dirty: false,
    }))
  } finally {
    loading.value = false
  }
}

function previewTotal(row) {
  return Number(row.baseScore || 0) + Number(row.bonusPoints || 0) - Number(row.deductionPoints || 0)
}

async function saveAll() {
  if (!rows.value.length) return
  saving.value = true
  try {
    await scoreApi.saveBase(
      rows.value.map((row) => ({
        studentId: row.studentId,
        semester: app.semester,
        academicScore: row.baseScore,
        remark: null,
      })),
    )
    ElMessage.success('Base scores saved')
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadClasses()
  await load()
})

watch(() => app.semester, load)
</script>
