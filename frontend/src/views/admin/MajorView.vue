<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Majors</h2>
        <p class="page-subtitle">Organisation unit above classes; a major can only be deleted when it has no classes</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon> New major
      </el-button>
    </div>

    <div class="card-block">
      <el-table v-loading="loading" :data="rows" empty-text="No major configured">
        <el-table-column prop="code" label="Code" width="140" />
        <el-table-column prop="name" label="Name" min-width="220" />
        <el-table-column prop="classCount" label="Classes" width="110" align="right" />
        <el-table-column label="" width="160" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
            <el-button link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? 'Edit major' : 'New major'" width="420px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="Code" prop="code">
          <el-input v-model="form.code" maxlength="20" placeholder="e.g. CS" />
        </el-form-item>
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" maxlength="80" placeholder="e.g. Computer Science" />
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
import { adminApi } from '@/api'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(null)
const formRef = ref()

const form = reactive({ code: '', name: '' })
const rules = {
  code: [{ required: true, message: 'Enter a code', trigger: 'blur' }],
  name: [{ required: true, message: 'Enter a name', trigger: 'blur' }],
}

async function load() {
  loading.value = true
  try {
    rows.value = await adminApi.majors()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  form.code = ''
  form.name = ''
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  form.code = row.code
  form.name = row.name
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editing.value) {
      await adminApi.updateMajor(editing.value.id, { ...form })
      ElMessage.success('Major updated')
    } else {
      await adminApi.createMajor({ ...form })
      ElMessage.success('Major created')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`Delete major "${row.name}"?`, 'Confirm deletion', { type: 'warning' })
  await adminApi.deleteMajor(row.id)
  ElMessage.success('Major deleted')
  await load()
}

onMounted(load)
</script>
