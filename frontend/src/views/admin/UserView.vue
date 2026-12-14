<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Accounts</h2>
        <p class="page-subtitle">Students, class representatives, advisors and administrators</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon> New account
      </el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-input v-model="filters.keyword" placeholder="Search username or name" clearable style="width: 220px"
                  @keyup.enter="load" @clear="load" />
        <el-select v-model="filters.role" placeholder="All roles" clearable style="width: 180px" @change="load">
          <el-option v-for="role in ROLES" :key="role.value" :label="role.label" :value="role.value" />
        </el-select>
        <el-select v-model="filters.classId" placeholder="All classes" clearable style="width: 180px" @change="load">
          <el-option v-for="item in classes" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button @click="load">Search</el-button>
        <span class="muted">{{ rows.length }} account(s)</span>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="No account found">
        <el-table-column prop="username" label="Username" width="130" />
        <el-table-column prop="realName" label="Name" min-width="150" />
        <el-table-column label="Role" width="160">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="roleTagType(row.role)">{{ roleLabel(row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="Student no." width="130">
          <template #default="{ row }">{{ row.studentNo || '—' }}</template>
        </el-table-column>
        <el-table-column prop="majorName" label="Major" min-width="150">
          <template #default="{ row }">{{ row.majorName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="Class" width="110">
          <template #default="{ row }">{{ row.className || '—' }}</template>
        </el-table-column>
        <el-table-column label="Status" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? 'Active' : 'Disabled' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="" width="160" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
            <el-button link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? 'Edit account' : 'New account'" width="540px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="130px">
        <el-form-item label="Username" prop="username">
          <el-input v-model="form.username" :disabled="!!editing" maxlength="40" placeholder="e.g. stu008" />
        </el-form-item>
        <el-form-item :label="editing ? 'New password' : 'Password'" prop="password">
          <el-input v-model="form.password" type="password" show-password maxlength="60"
                    :placeholder="editing ? 'Leave blank to keep the current password' : 'At least 6 characters'" />
        </el-form-item>
        <el-form-item label="Name" prop="realName">
          <el-input v-model="form.realName" maxlength="60" placeholder="Full name" />
        </el-form-item>
        <el-form-item label="Role" prop="role">
          <el-select v-model="form.role" style="width: 100%">
            <el-option v-for="role in ROLES" :key="role.value" :label="role.label" :value="role.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="Student no.">
          <el-input v-model="form.studentNo" maxlength="20" placeholder="Only for students and representatives" />
        </el-form-item>
        <el-form-item label="Major">
          <el-select v-model="form.majorId" clearable style="width: 100%">
            <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Class">
          <el-select v-model="form.classId" clearable style="width: 100%">
            <el-option v-for="item in classes" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Email">
          <el-input v-model="form.email" maxlength="120" placeholder="optional" />
        </el-form-item>
        <el-form-item label="Enabled">
          <el-switch v-model="form.enabled" />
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

const ROLES = [
  { value: 'STUDENT', label: 'Student' },
  { value: 'REP', label: 'Class representative' },
  { value: 'ADVISOR', label: 'Advisor' },
  { value: 'ADMIN', label: 'Administrator' },
]

const rows = ref([])
const classes = ref([])
const majors = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(null)
const formRef = ref()

const filters = reactive({ keyword: '', role: '', classId: null })
const form = reactive({
  username: '', password: '', realName: '', role: 'STUDENT',
  studentNo: '', majorId: null, classId: null, email: '', enabled: true,
})

const rules = {
  username: [{ required: true, message: 'Enter a username', trigger: 'blur' }],
  realName: [{ required: true, message: 'Enter the name', trigger: 'blur' }],
  role: [{ required: true, message: 'Select a role', trigger: 'change' }],
}

function roleLabel(role) {
  return ROLES.find((item) => item.value === role)?.label || role
}

function roleTagType(role) {
  return { ADMIN: 'danger', ADVISOR: 'warning', REP: 'primary', STUDENT: 'success' }[role] || 'info'
}

async function load() {
  loading.value = true
  try {
    rows.value = await adminApi.users({
      keyword: filters.keyword || undefined,
      role: filters.role || undefined,
      classId: filters.classId || undefined,
    })
  } finally {
    loading.value = false
  }
}

async function loadRefs() {
  const [classList, majorList] = await Promise.all([metaApi.classes(), metaApi.majors()])
  classes.value = classList
  majors.value = majorList
}

function openCreate() {
  editing.value = null
  Object.assign(form, {
    username: '', password: '', realName: '', role: 'STUDENT',
    studentNo: '', majorId: null, classId: null, email: '', enabled: true,
  })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  Object.assign(form, {
    username: row.username,
    password: '',
    realName: row.realName,
    role: row.role,
    studentNo: row.studentNo || '',
    majorId: row.majorId,
    classId: row.classId,
    email: row.email || '',
    enabled: row.enabled,
  })
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password ? form.password : null,
      realName: form.realName.trim(),
      role: form.role,
      studentNo: form.studentNo ? form.studentNo.trim() : null,
      majorId: form.majorId,
      classId: form.classId,
      email: form.email ? form.email.trim() : null,
      enabled: form.enabled,
    }
    if (editing.value) {
      await adminApi.updateUser(editing.value.id, payload)
      ElMessage.success('Account updated')
    } else {
      await adminApi.createUser(payload)
      ElMessage.success('Account created')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`Delete account "${row.username}"?`, 'Confirm deletion', { type: 'warning' })
  await adminApi.deleteUser(row.id)
  ElMessage.success('Account deleted')
  await load()
}

onMounted(async () => {
  await Promise.all([load(), loadRefs()])
})
</script>
