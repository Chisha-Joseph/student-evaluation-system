<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">First-tier review</h2>
        <p class="page-subtitle">
          Class representative review of {{ app.semester }} · approve, return for revision or reject
        </p>
      </div>
      <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
    </div>

    <div class="card-block">
      <el-table v-loading="loading" :data="rows" empty-text="Nothing waiting for your review">
        <el-table-column label="Student" min-width="160">
          <template #default="{ row }">
            <div>{{ row.studentName }}</div>
            <div class="muted">{{ row.studentNo }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="className" label="Class" width="110" />
        <el-table-column prop="categoryName" label="Category" min-width="150" />
        <el-table-column prop="title" label="Item" min-width="220" show-overflow-tooltip />
        <el-table-column label="Requested" width="100" align="right">
          <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
        </el-table-column>
        <el-table-column label="Submitted" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">Check</el-button>
            <el-button link type="success" @click="openReview(row, 'APPROVE')">Approve</el-button>
            <el-button link type="warning" @click="openReview(row, 'RETURN')">Return</el-button>
            <el-button link type="danger" @click="openReview(row, 'REJECT')">Reject</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="reviewVisible" :title="reviewTitle" width="480px">
      <div v-if="active" class="review-target">
        <strong>{{ active.studentName }}</strong> · {{ active.title }}
        <div class="muted">{{ active.categoryName }} · requested {{ formatPoints(active.requestedPoints) }} points</div>
      </div>
      <el-form label-position="top">
        <el-form-item :label="commentLabel">
          <el-input v-model="comment" type="textarea" :rows="4" maxlength="500" show-word-limit
                    :placeholder="commentPlaceholder" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">Cancel</el-button>
        <el-button :type="actionType" :loading="saving" @click="confirmReview">Confirm</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="Application details" width="520px">
      <div v-if="active" class="detail-grid">
        <div class="label">Student</div>
        <div>{{ active.studentName }} ({{ active.studentNo }})</div>
        <div class="label">Class</div>
        <div>{{ active.className }}</div>
        <div class="label">Category</div>
        <div>{{ active.categoryName }}</div>
        <div class="label">Item</div>
        <div>{{ active.title }}</div>
        <div class="label">Description</div>
        <div>{{ active.description || '—' }}</div>
        <div class="label">Requested</div>
        <div>{{ formatPoints(active.requestedPoints) }} points</div>
        <div class="label">Status</div>
        <div><el-tag :type="statusTagType(active.status)" size="small">{{ statusLabel(active.status) }}</el-tag></div>
        <div class="label">Evidence</div>
        <div>
          <a v-if="active.attachmentUrl" :href="active.attachmentUrl" target="_blank" rel="noopener">
            {{ active.attachmentName || 'Open attachment' }}
          </a>
          <span v-else class="muted">No attachment</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">Close</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { reviewApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatDateTime, formatPoints, statusLabel, statusTagType } from '@/utils/format'

const app = useAppStore()

const rows = ref([])
const loading = ref(false)
const saving = ref(false)

const reviewVisible = ref(false)
const detailVisible = ref(false)
const active = ref(null)
const action = ref('APPROVE')
const comment = ref('')

const ACTION_TITLES = {
  APPROVE: 'Approve application',
  RETURN: 'Return for revision',
  REJECT: 'Reject application',
}

const reviewTitle = computed(() => ACTION_TITLES[action.value] || 'Review')
const actionType = computed(() => (action.value === 'APPROVE' ? 'success' : action.value === 'RETURN' ? 'warning' : 'danger'))
const commentLabel = computed(() => (action.value === 'RETURN' ? 'What must the student fix?' : 'Comment'))
const commentPlaceholder = computed(() =>
  action.value === 'APPROVE' ? 'Optional note for the advisor' : 'Explain your decision to the student',
)

async function load() {
  loading.value = true
  try {
    rows.value = await reviewApi.firstQueue('PENDING_REP')
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  active.value = row
  detailVisible.value = true
}

function openReview(row, nextAction) {
  active.value = row
  action.value = nextAction
  comment.value = ''
  reviewVisible.value = true
}

async function confirmReview() {
  if (action.value === 'RETURN' && !comment.value.trim()) {
    ElMessage.warning('Please tell the student what to fix')
    return
  }
  saving.value = true
  try {
    await reviewApi.firstReview(active.value.id, { action: action.value, comment: comment.value })
    ElMessage.success('Review saved')
    reviewVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
watch(() => app.semester, load)
</script>

<style scoped>
.review-target {
  background: #f6f8fb;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 14px;
  font-size: 14px;
}
</style>
