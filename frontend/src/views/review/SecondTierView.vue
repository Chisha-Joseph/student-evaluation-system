<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Second-tier review</h2>
        <p class="page-subtitle">
          Advisor review of {{ app.semester }} · the points you confirm here are the ones that count
        </p>
      </div>
      <el-button :icon="'Refresh'" @click="load">Refresh</el-button>
    </div>

    <div class="card-block">
      <div class="toolbar">
        <el-radio-group v-model="stage" @change="load">
          <el-radio-button value="REP_APPROVED">Awaiting advisor</el-radio-button>
          <el-radio-button value="REP_REJECTED">Rejected by rep</el-radio-button>
        </el-radio-group>
        <el-button type="success" :disabled="!selection.length" @click="openBatch">
          Batch approve ({{ selection.length }})
        </el-button>
        <span class="muted">{{ rows.length }} application(s)</span>
      </div>

      <el-table v-loading="loading" :data="rows" empty-text="Nothing waiting for your review"
                @selection-change="onSelectionChange">
        <el-table-column type="selection" width="46" />
        <el-table-column label="Student" min-width="160">
          <template #default="{ row }">
            <div>{{ row.studentName }}</div>
            <div class="muted">{{ row.studentNo }} · {{ row.className }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="Category" min-width="150" />
        <el-table-column prop="title" label="Item" min-width="220" show-overflow-tooltip />
        <el-table-column label="Requested" width="100" align="right">
          <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
        </el-table-column>
        <el-table-column label="Rep comment" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.repComment || '—' }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">Check</el-button>
            <el-button link type="success" @click="openReview(row, 'APPROVE')">Approve</el-button>
            <el-button link type="danger" @click="openReview(row, 'REJECT')">Reject</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- single review -->
    <el-dialog v-model="reviewVisible" :title="action === 'APPROVE' ? 'Approve application' : 'Reject application'" width="500px">
      <div v-if="active" class="review-target">
        <strong>{{ active.studentName }}</strong> · {{ active.title }}
        <div class="muted">{{ active.categoryName }} · requested {{ formatPoints(active.requestedPoints) }} points</div>
        <div v-if="active.repComment" class="rep-note">Rep: {{ active.repComment }}</div>
      </div>
      <el-form v-if="action === 'APPROVE'" label-position="top">
        <el-form-item label="Points granted">
          <el-input-number v-model="approvedPoints" :min="0" :max="Number(active?.requestedPoints || 50)" :step="0.5" />
          <span class="muted" style="margin-left: 10px">may be lower than requested, never higher</span>
        </el-form-item>
      </el-form>
      <el-form label-position="top">
        <el-form-item label="Comment">
          <el-input v-model="comment" type="textarea" :rows="3" maxlength="500" show-word-limit
                    placeholder="Reason for the final decision" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">Cancel</el-button>
        <el-button :type="action === 'APPROVE' ? 'success' : 'danger'" :loading="saving" @click="confirmReview">
          Confirm
        </el-button>
      </template>
    </el-dialog>

    <!-- batch approve -->
    <el-dialog v-model="batchVisible" title="Batch approve" width="460px">
      <p class="muted" style="margin-top: 0">
        {{ selection.length }} application(s) will be approved with their requested points.
        Use this for items the class representative already verified.
      </p>
      <el-form label-position="top">
        <el-form-item label="Comment (applied to every item)">
          <el-input v-model="batchComment" type="textarea" :rows="2" maxlength="300" show-word-limit
                    placeholder="e.g. Verified with the class committee" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">Cancel</el-button>
        <el-button type="success" :loading="saving" @click="confirmBatch">Approve all</el-button>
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
        <div class="label">Rep comment</div>
        <div>{{ active.repComment || '—' }}</div>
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
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { reviewApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { formatPoints } from '@/utils/format'

const app = useAppStore()

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const stage = ref('REP_APPROVED')
const selection = ref([])

const reviewVisible = ref(false)
const detailVisible = ref(false)
const batchVisible = ref(false)
const active = ref(null)
const action = ref('APPROVE')
const comment = ref('')
const approvedPoints = ref(0)
const batchComment = ref('')

async function load() {
  loading.value = true
  try {
    rows.value = await reviewApi.secondQueue(stage.value)
    selection.value = []
  } finally {
    loading.value = false
  }
}

function onSelectionChange(value) {
  selection.value = value
}

function openDetail(row) {
  active.value = row
  detailVisible.value = true
}

function openReview(row, nextAction) {
  active.value = row
  action.value = nextAction
  comment.value = ''
  approvedPoints.value = Number(row.requestedPoints)
  reviewVisible.value = true
}

async function confirmReview() {
  saving.value = true
  try {
    await reviewApi.secondReview(active.value.id, {
      action: action.value,
      comment: comment.value,
      approvedPoints: action.value === 'APPROVE' ? approvedPoints.value : null,
    })
    ElMessage.success('Final decision saved')
    reviewVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

function openBatch() {
  batchComment.value = ''
  batchVisible.value = true
}

async function confirmBatch() {
  saving.value = true
  try {
    const result = await reviewApi.batchSecond({
      ids: selection.value.map((row) => row.id),
      action: 'APPROVE',
      comment: batchComment.value,
    })
    ElMessage.success(`${result.processed} application(s) approved`)
    batchVisible.value = false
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

.rep-note {
  margin-top: 8px;
  font-size: 13px;
  color: #5c6b7f;
}
</style>
