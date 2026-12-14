<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Scoring categories</h2>
        <p class="page-subtitle">Bonus categories add points, deduction categories subtract them</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon> New category
      </el-button>
    </div>

    <div class="card-block">
      <el-table v-loading="loading" :data="rows" empty-text="No category configured">
        <el-table-column prop="name" label="Name" min-width="200" />
        <el-table-column label="Type" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 'BONUS' ? 'success' : 'danger'" effect="plain">
              {{ row.type === 'BONUS' ? 'Bonus' : 'Deduction' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Default points" width="140" align="right">
          <template #default="{ row }">{{ formatPoints(row.defaultPoints) }}</template>
        </el-table-column>
        <el-table-column label="Weight (%)" width="120" align="right">
          <template #default="{ row }">{{ formatPoints(row.weight) }}</template>
        </el-table-column>
        <el-table-column prop="description" label="Description" min-width="240" show-overflow-tooltip />
        <el-table-column label="Active" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.active ? 'success' : 'info'">{{ row.active ? 'Yes' : 'No' }}</el-tag>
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

    <el-dialog v-model="dialogVisible" :title="editing ? 'Edit category' : 'New category'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="140px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" maxlength="80" placeholder="e.g. Competition Awards" />
        </el-form-item>
        <el-form-item label="Type" prop="type">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="Bonus" value="BONUS" />
            <el-option label="Deduction" value="DEDUCTION" />
          </el-select>
        </el-form-item>
        <el-form-item label="Default points" prop="defaultPoints">
          <el-input-number v-model="form.defaultPoints" :min="0" :max="50" :step="0.5" />
        </el-form-item>
        <el-form-item label="Weight (%)">
          <el-input-number v-model="form.weight" :min="0" :max="100" :step="1" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="Active">
          <el-switch v-model="form.active" />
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
import { formatPoints } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(null)
const formRef = ref()

const form = reactive({ name: '', type: 'BONUS', defaultPoints: 2, weight: 20, description: '', active: true })
const rules = {
  name: [{ required: true, message: 'Enter a name', trigger: 'blur' }],
  type: [{ required: true, message: 'Select a type', trigger: 'change' }],
}

async function load() {
  loading.value = true
  try {
    rows.value = await adminApi.categories()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  Object.assign(form, { name: '', type: 'BONUS', defaultPoints: 2, weight: 20, description: '', active: true })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  Object.assign(form, {
    name: row.name,
    type: row.type,
    defaultPoints: Number(row.defaultPoints),
    weight: Number(row.weight),
    description: row.description || '',
    active: row.active,
  })
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      type: form.type,
      defaultPoints: form.defaultPoints,
      weight: form.weight,
      description: form.description,
      active: form.active,
    }
    if (editing.value) {
      await adminApi.updateCategory(editing.value.id, payload)
      ElMessage.success('Category updated')
    } else {
      await adminApi.createCategory(payload)
      ElMessage.success('Category created')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`Delete category "${row.name}"?`, 'Confirm deletion', { type: 'warning' })
  await adminApi.deleteCategory(row.id)
  ElMessage.success('Category deleted')
  await load()
}

onMounted(load)
</script>
