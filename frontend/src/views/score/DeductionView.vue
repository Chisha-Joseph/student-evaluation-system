<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Deduction records</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · recorded by the advisor, subtracted from the total score</p>
      </div>
      <el-button type="primary" :disabled="!classId" @click="openCreate">
        <el-icon><Plus /></el-icon> Record deduction
      </el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-select v-model="classId" placeholder="Select a class" style="width: 220px" @change="load">
          <el-option v-for="item in classes" :key="item.id" :label="`${item.name} · ${item.majorName}`" :value="item.id" />
        </el-select>
        <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="No deduction recorded for this semester">
        <el-table-column prop="studentNo" label="Student no." width="140" />
        <el-table-column prop="studentName" label="Name" min-width="150" />
        <el-table-column prop="categoryName" label="Type" min-width="150">
          <template #default="{ row }">{{ row.categoryName || 'Disciplinary' }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="Reason" min-width="260" show-overflow-tooltip />
        <el-table-column label="Points" width="100" align="right">
          <template #default="{ row }">-{{ formatPoints(row.points) }}</template>
        </el-table-column>
        <el-table-column prop="recordedByName" label="Recorded by" width="150" />
        <el-table-column label="" width="90" align="center">
          <template #default="{ row }">
            <el-button link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" title="Record a deduction" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="Student" prop="studentId">
          <el-select v-model="form.studentId" filterable placeholder="Select a student" style="width: 100%">
            <el-option v-for="student in students" :key="student.studentId"
                       :label="`${student.studentNo} · ${student.studentName}`" :value="student.studentId" />
          </el-select>
        </el-form-item>
        <el-form-item label="Type" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="Disciplinary (default)" clearable style="width: 100%">
            <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Points" prop="points">
          <el-input-number v-model="form.points" :min="0.5" :max="50" :step="0.5" />
        </el-form-item>
        <el-form-item label="Reason" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="300" show-word-limit
                    placeholder="e.g. Absent from morning exercise three times" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { metaApi, scoreApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatPoints } from '@/utils/format'

const app = useAppStore()

const classes = ref([])
const classId = ref(null)
const rows = ref([])
const students = ref([])
const categories = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const formRef = ref()

const form = reactive({ studentId: null, categoryId: null, points: 2, reason: '' })
const rules = {
  studentId: [{ required: true, message: 'Select a student', trigger: 'change' }],
  points: [{ required: true, message: 'Enter the points', trigger: 'change' }],
  reason: [{ required: true, message: 'Explain the reason', trigger: 'blur' }],
}

async function loadClasses() {
  classes.value = await metaApi.myClasses()
  if (!classId.value && classes.value.length) classId.value = classes.value[0].id
}

async function load() {
  if (!classId.value) return
  loading.value = true
  try {
    rows.value = await scoreApi.deductions(classId.value, app.semester)
    students.value = await scoreApi.classStudents(classId.value, app.semester)
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  form.studentId = null
  form.categoryId = null
  form.points = 2
  form.reason = ''
  categories.value = (await metaApi.categories()).filter((item) => item.type === 'DEDUCTION')
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await scoreApi.addDeduction({
      studentId: form.studentId,
      semester: app.semester,
      categoryId: form.categoryId,
      points: form.points,
      reason: form.reason.trim(),
    })
    ElMessage.success('Deduction recorded')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(
    `Delete the ${formatPoints(row.points)}-point deduction of ${row.studentName}?`,
    'Confirm deletion',
    { type: 'warning' },
  )
  await scoreApi.deleteDeduction(row.id)
  ElMessage.success('Deduction deleted')
  await load()
}

onMounted(async () => {
  await loadClasses()
  await load()
})

watch(() => app.semester, load)
</script>
