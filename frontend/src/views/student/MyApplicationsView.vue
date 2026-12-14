<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">My bonus applications</h2>
        <p class="page-subtitle">Semester {{ app.semester }} · reviewed by your class representative, then your advisor</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon> New application
      </el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-select v-model="statusFilter" placeholder="All statuses" clearable style="width: 220px">
          <el-option v-for="(label, value) in STATUS_LABELS" :key="value" :label="label" :value="value" />
        </el-select>
        <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
        <span class="muted">{{ filtered.length }} record(s)</span>
      </div>

      <el-table v-loading="loading" :data="filtered" empty-text="No applications yet — create one to claim bonus points">
        <el-table-column prop="title" label="Item" min-width="220" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="Category" min-width="160" />
        <el-table-column label="Requested" width="100" align="right">
          <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
        </el-table-column>
        <el-table-column label="Approved" width="100" align="right">
          <template #default="{ row }">{{ row.approvedPoints === null ? '—' : formatPoints(row.approvedPoints) }}</template>
        </el-table-column>
        <el-table-column label="Status" width="200">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" effect="light" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Updated" width="150">
          <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">Details</el-button>
            <el-button v-if="row.status === 'RETURNED'" link type="warning" @click="openEdit(row)">Revise</el-button>
            <el-button v-if="canDelete(row)" link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- create / revise -->
    <el-dialog v-model="dialogVisible" :title="editing ? 'Revise application' : 'New bonus application'" width="560px">
      <el-alert v-if="editing && explanation" :title="explanation" type="warning" :closable="false"
                show-icon style="margin-bottom: 16px" />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="150px">
        <el-form-item label="Category" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="Select a bonus category" style="width: 100%">
            <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Item title" prop="title">
          <el-input v-model="form.title" maxlength="120" show-word-limit
                    placeholder="e.g. National Programming Contest - Second Prize" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="1000" show-word-limit
                    placeholder="What did you do, when and where? Reviewers rely on this." />
        </el-form-item>
        <el-form-item label="Requested points" prop="requestedPoints">
          <el-input-number v-model="form.requestedPoints" :min="0.5" :max="50" :step="0.5" />
          <span v-if="selectedCategory" class="muted" style="margin-left: 10px">
            suggested {{ formatPoints(selectedCategory.defaultPoints) }}
          </span>
        </el-form-item>
        <el-form-item label="Evidence file">
          <el-upload :show-file-list="false" :http-request="uploadEvidence" :disabled="uploading">
            <el-button :loading="uploading" :icon="'Upload'">Upload evidence</el-button>
          </el-upload>
          <div v-if="form.attachmentName" class="attachment">
            <el-icon><Paperclip /></el-icon>
            <a :href="form.attachmentUrl" target="_blank" rel="noopener">{{ form.attachmentName }}</a>
            <el-button link type="danger" size="small" @click="clearAttachment">Remove</el-button>
          </div>
          <div v-else class="muted" style="margin-top: 6px">PDF, image, Word, Excel or ZIP · max 10 MB</div>
        </el-form-item>
        <el-form-item label="Semester">
          <el-input :model-value="app.semester" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">
          {{ editing ? 'Resubmit' : 'Submit' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- detail -->
    <el-drawer v-model="drawerVisible" title="Application details" size="480px">
      <div v-if="current">
        <div class="detail-grid">
          <div class="label">Item</div>
          <div>{{ current.title }}</div>
          <div class="label">Category</div>
          <div>{{ current.categoryName }}</div>
          <div class="label">Status</div>
          <div><el-tag :type="statusTagType(current.status)" size="small">{{ statusLabel(current.status) }}</el-tag></div>
          <div class="label">Requested</div>
          <div>{{ formatPoints(current.requestedPoints) }} points</div>
          <div class="label">Approved</div>
          <div>{{ current.approvedPoints === null ? 'Not decided yet' : formatPoints(current.approvedPoints) + ' points' }}</div>
          <div class="label">Semester</div>
          <div>{{ current.semester }}</div>
          <div class="label">Description</div>
          <div>{{ current.description || '—' }}</div>
          <div class="label">Evidence</div>
          <div>
            <a v-if="current.attachmentUrl" :href="current.attachmentUrl" target="_blank" rel="noopener">
              {{ current.attachmentName || 'Open attachment' }}
            </a>
            <span v-else class="muted">No attachment</span>
          </div>
          <div class="label">Created</div>
          <div>{{ formatDateTime(current.createdAt) }}</div>
        </div>

        <el-divider>Review history</el-divider>
        <el-timeline v-if="logs.length">
          <el-timeline-item v-for="(log, index) in logs" :key="index"
                            :timestamp="formatDateTime(log.createdAt)" placement="top">
            <div class="log-title">
              {{ log.stage === 'FIRST' ? 'Class representative' : 'Advisor' }} · {{ log.action }}
            </div>
            <div class="muted">{{ log.reviewerName || '—' }}</div>
            <div v-if="log.comment" class="log-comment">{{ log.comment }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="No review action yet" :image-size="70" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { applicationApi, metaApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { STATUS_LABELS, formatDateTime, formatPoints, statusLabel, statusTagType } from '@/utils/format'

const app = useAppStore()

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const rows = ref([])
const categories = ref([])
const statusFilter = ref('')

const dialogVisible = ref(false)
const drawerVisible = ref(false)
const editing = ref(null)
const current = ref(null)
const logs = ref([])
const explanation = ref('')
const formRef = ref()

const form = reactive({
  categoryId: null,
  title: '',
  description: '',
  requestedPoints: 2,
  attachmentUrl: null,
  attachmentName: null,
})

const rules = {
  categoryId: [{ required: true, message: 'Choose a category', trigger: 'change' }],
  title: [{ required: true, message: 'Enter an item title', trigger: 'blur' }],
  requestedPoints: [{ required: true, message: 'Enter the requested points', trigger: 'change' }],
}

const filtered = computed(() =>
  statusFilter.value ? rows.value.filter((row) => row.status === statusFilter.value) : rows.value,
)

const selectedCategory = computed(() =>
  categories.value.find((item) => item.id === form.categoryId) || null,
)

async function load() {
  loading.value = true
  try {
    rows.value = await applicationApi.mine(app.semester)
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  categories.value = (await metaApi.categories()).filter((item) => item.type === 'BONUS')
}

function resetForm() {
  form.categoryId = null
  form.title = ''
  form.description = ''
  form.requestedPoints = 2
  form.attachmentUrl = null
  form.attachmentName = null
}

function openCreate() {
  editing.value = null
  explanation.value = ''
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  explanation.value = row.repComment || ''
  form.categoryId = row.categoryId
  form.title = row.title
  form.description = row.description || ''
  form.requestedPoints = Number(row.requestedPoints)
  form.attachmentUrl = row.attachmentUrl
  form.attachmentName = row.attachmentName
  dialogVisible.value = true
}

async function openDetail(row) {
  current.value = row
  drawerVisible.value = true
  logs.value = []
  try {
    const [detail, history] = await Promise.all([applicationApi.detail(row.id), applicationApi.logs(row.id)])
    current.value = detail
    logs.value = history
  } catch {
    // interceptor shows the message
  }
}

function canDelete(row) {
  return ['PENDING_REP', 'RETURNED'].includes(row.status)
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  const payload = {
    categoryId: form.categoryId,
    title: form.title.trim(),
    description: form.description,
    requestedPoints: form.requestedPoints,
    attachmentUrl: form.attachmentUrl,
    attachmentName: form.attachmentName,
    semester: app.semester,
  }
  try {
    if (editing.value) {
      await applicationApi.resubmit(editing.value.id, payload)
      ElMessage.success('Application resubmitted for review')
    } else {
      await applicationApi.create(payload)
      ElMessage.success('Application submitted')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`Delete "${row.title}"? This cannot be undone.`, 'Confirm deletion', { type: 'warning' })
  await applicationApi.remove(row.id)
  ElMessage.success('Application deleted')
  await load()
}

async function uploadEvidence(options) {
  const file = options.file
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.error('File is larger than 10 MB')
    return
  }
  uploading.value = true
  try {
    const stored = await applicationApi.upload(file)
    form.attachmentUrl = stored.url
    form.attachmentName = stored.originalName
    ElMessage.success('Evidence uploaded')
  } finally {
    uploading.value = false
  }
}

function clearAttachment() {
  form.attachmentUrl = null
  form.attachmentName = null
}

onMounted(async () => {
  await Promise.all([load(), loadCategories()])
})

watch(() => app.semester, load)
</script>

<style scoped>
.attachment {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  font-size: 13px;
}

.log-title {
  font-weight: 600;
  font-size: 13px;
}

.log-comment {
  margin-top: 4px;
  font-size: 13px;
  color: #5c6b7f;
  background: #f6f8fb;
  padding: 6px 10px;
  border-radius: 6px;
}
</style>
