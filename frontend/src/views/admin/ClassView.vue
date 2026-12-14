<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Classes</h2>
        <p class="page-subtitle">A class owns its advisor and class representative — the basis of data isolation</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon> New class
      </el-button>
    </div>

    <div class="card-block">
      <el-table v-loading="loading" :data="rows" empty-text="No class configured">
        <el-table-column prop="name" label="Class" width="130" />
        <el-table-column prop="grade" label="Grade" width="100" />
        <el-table-column prop="majorName" label="Major" min-width="170" />
        <el-table-column prop="advisorName" label="Advisor" min-width="130">
          <template #default="{ row }">{{ row.advisorName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="representativeName" label="Class representative" min-width="150">
          <template #default="{ row }">{{ row.representativeName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="studentCount" label="Students" width="100" align="right" />
        <el-table-column label="" width="160" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
            <el-button link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? 'Edit class' : 'New class'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="150px">
        <el-form-item label="Class name" prop="name">
          <el-input v-model="form.name" maxlength="40" placeholder="e.g. CS2101" />
        </el-form-item>
        <el-form-item label="Grade" prop="grade">
          <el-input v-model="form.grade" maxlength="20" placeholder="e.g. 2021" />
        </el-form-item>
        <el-form-item label="Major" prop="majorId">
          <el-select v-model="form.majorId" placeholder="Select a major" style="width: 100%">
            <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Advisor" prop="advisorId">
          <el-select v-model="form.advisorId" placeholder="Select an advisor" clearable style="width: 100%">
            <el-option v-for="item in advisors" :key="item.id" :label="`${item.realName} (${item.username})`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Representative" prop="representativeId">
          <el-select v-model="form.representativeId" placeholder="Select a class representative" clearable style="width: 100%">
            <el-option v-for="item in representatives" :key="item.id" :label="`${item.realName} (${item.username})`" :value="item.id" />
          </el-select>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, metaApi } from '@/api'

const rows = ref([])
const majors = ref([])
const advisors = ref([])
const representatives = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(null)
const formRef = ref()

const form = reactive({ name: '', grade: '', majorId: null, advisorId: null, representativeId: null })
const rules = {
  name: [{ required: true, message: 'Enter the class name', trigger: 'blur' }],
  grade: [{ required: true, message: 'Enter the grade', trigger: 'blur' }],
  majorId: [{ required: true, message: 'Select a major', trigger: 'change' }],
}

async function load() {
  loading.value = true
  try {
    rows.value = await adminApi.classes()
  } finally {
    loading.value = false
  }
}

async function loadRefs() {
  const [majorList, advisorList, repList] = await Promise.all([
    metaApi.majors(),
    metaApi.advisors(),
    metaApi.representatives(),
  ])
  majors.value = majorList
  advisors.value = advisorList
  representatives.value = repList
}

function openCreate() {
  editing.value = null
  form.name = ''
  form.grade = ''
  form.majorId = null
  form.advisorId = null
  form.representativeId = null
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  form.name = row.name
  form.grade = row.grade
  form.majorId = row.majorId
  form.advisorId = row.advisorId
  form.representativeId = row.representativeId
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      grade: form.grade.trim(),
      majorId: form.majorId,
      advisorId: form.advisorId,
      representativeId: form.representativeId,
    }
    if (editing.value) {
      await adminApi.updateClass(editing.value.id, payload)
      ElMessage.success('Class updated')
    } else {
      await adminApi.createClass(payload)
      ElMessage.success('Class created')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`Delete class "${row.name}"? Classes with students cannot be deleted.`,
    'Confirm deletion', { type: 'warning' })
  await adminApi.deleteClass(row.id)
  ElMessage.success('Class deleted')
  await load()
}

onMounted(async () => {
  await Promise.all([load(), loadRefs()])
})
</script>
