<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">Welcome back, {{ auth.realName }}</h2>
        <p class="page-subtitle">
          {{ auth.role === 'STUDENT' ? 'Your evaluation result for the current semester'
            : 'Overview of the evaluation workflow for ' + app.semester }}
        </p>
      </div>
      <div class="toolbar" style="margin: 0">
        <el-button v-if="auth.isStudent" type="primary" @click="router.push('/applications')">
          New bonus application
        </el-button>
        <el-button v-if="auth.role === 'REP'" type="primary" @click="router.push('/reviews/first-tier')">
          Open review queue
        </el-button>
        <el-button v-if="auth.isAdvisor" type="primary" @click="router.push('/reviews/second-tier')">
          Open review queue
        </el-button>
        <el-button v-if="auth.isAdmin" type="primary" @click="router.push('/admin/users')">
          Manage accounts
        </el-button>
      </div>
    </div>

    <!-- ---------------------------------------------------------- student view -->
    <template v-if="auth.isStudent">
      <el-row :gutter="16">
        <el-col v-for="card in studentCards" :key="card.label" :xs="24" :sm="12" :md="6">
          <el-card shadow="never" class="stat-card">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-hint">{{ card.hint }}</div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16" style="margin-top: 16px">
        <el-col :md="12" :xs="24">
          <div class="card-block">
            <h3 class="section-title">Approved bonus items</h3>
            <el-table :data="breakdown?.bonusItems || []" size="small" empty-text="No approved bonus items yet">
              <el-table-column prop="categoryName" label="Category" min-width="140" />
              <el-table-column prop="title" label="Item" min-width="200" show-overflow-tooltip />
              <el-table-column prop="points" label="Points" width="80" align="right" />
            </el-table>
          </div>
        </el-col>
        <el-col :md="12" :xs="24">
          <div class="card-block">
            <h3 class="section-title">Deduction records</h3>
            <el-table :data="breakdown?.deductionItems || []" size="small" empty-text="No deductions recorded">
              <el-table-column prop="reason" label="Reason" min-width="200" show-overflow-tooltip />
              <el-table-column prop="points" label="Points" width="80" align="right" />
            </el-table>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ------------------------------------------------------------ staff view -->
    <template v-else>
      <el-row :gutter="16">
        <el-col v-for="card in staffCards" :key="card.label" :xs="12" :sm="8" :md="6">
          <el-card shadow="never" class="stat-card" :class="card.tone">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-hint">{{ card.hint }}</div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16" style="margin-top: 16px">
        <el-col :md="12" :xs="24">
          <div class="card-block">
            <h3 class="section-title">Workflow state</h3>
            <el-table :data="workflowRows" size="small">
              <el-table-column prop="stage" label="Stage" min-width="200" />
              <el-table-column prop="count" label="Applications" width="120" align="right" />
            </el-table>
          </div>
        </el-col>
        <el-col :md="12" :xs="24">
          <div class="card-block">
            <h3 class="section-title">Organisation</h3>
            <el-table :data="orgRows" size="small">
              <el-table-column prop="label" label="Item" min-width="160" />
              <el-table-column prop="value" label="Count" width="100" align="right" />
            </el-table>
          </div>
        </el-col>
      </el-row>

      <div class="card-block" style="margin-top: 16px">
        <h3 class="section-title">How the score is calculated</h3>
        <p class="muted" style="margin: 0">
          Total score = base score + approved bonus points − deduction points. A bonus item only counts
          after the class representative (first tier) and the advisor (second tier) have both approved it.
        </p>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { scoreApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

const auth = useAuthStore()
const app = useAppStore()
const router = useRouter()

const stats = ref(null)
const breakdown = ref(null)

async function loadStudent() {
  try {
    breakdown.value = await scoreApi.me(app.semester)
  } catch {
    breakdown.value = null
  }
}

async function loadStats() {
  if (auth.isStudent) return
  try {
    stats.value = await scoreApi.stats()
  } catch {
    stats.value = null
  }
}

onMounted(() => {
  auth.isStudent ? loadStudent() : loadStats()
})

watch(() => app.semester, () => {
  auth.isStudent ? loadStudent() : loadStats()
})

const studentCards = computed(() => {
  const data = breakdown.value
  return [
    { label: 'Base score', value: data?.baseScore ?? '—', hint: 'Academic and conduct base' },
    { label: 'Bonus points', value: data?.bonusPoints ?? '—', hint: 'Approved by advisor' },
    { label: 'Deduction points', value: data?.deductionPoints ?? '—', hint: 'Recorded by advisor' },
    {
      label: 'Total score',
      value: data?.totalScore ?? '—',
      hint: data ? `Rank ${data.classRank}/${data.classSize} in class` : 'Waiting for data',
    },
  ]
})

const staffCards = computed(() => {
  const s = stats.value || {}
  const cards = [
    { label: 'Students', value: s.students ?? '—', hint: 'Active student accounts' },
    { label: 'Pending first tier', value: s.pendingFirstTier ?? '—', hint: 'Waiting for class rep', tone: 'warn' },
    { label: 'Pending second tier', value: s.pendingSecondTier ?? '—', hint: 'Waiting for advisor', tone: 'warn' },
    { label: 'Approved items', value: s.approvedApplications ?? '—', hint: 'Counted into total score', tone: 'ok' },
  ]
  if (auth.isAdmin) {
    cards.push({ label: 'Advisors', value: s.advisors ?? '—', hint: 'Second-tier reviewers' })
    cards.push({ label: 'Class reps', value: s.representatives ?? '—', hint: 'First-tier reviewers' })
    cards.push({ label: 'Classes', value: s.classCount ?? '—', hint: 'Across all majors' })
    cards.push({ label: 'Majors', value: s.majorCount ?? '—', hint: 'Organisation units' })
  } else {
    cards.push({ label: 'Rejected items', value: s.rejectedApplications ?? '—', hint: 'By either tier' })
  }
  return cards
})

const workflowRows = computed(() => {
  const s = stats.value || {}
  return [
    { stage: 'Pending class review', count: s.pendingFirstTier ?? 0 },
    { stage: 'Approved by class rep (awaiting advisor)', count: s.pendingSecondTier ?? 0 },
    { stage: 'Approved (final)', count: s.approvedApplications ?? 0 },
    { stage: 'Rejected by either tier', count: s.rejectedApplications ?? 0 },
  ]
})

const orgRows = computed(() => {
  const s = stats.value || {}
  return [
    { label: 'Students', value: s.students ?? 0 },
    { label: 'Advisors', value: s.advisors ?? 0 },
    { label: 'Class representatives', value: s.representatives ?? 0 },
    { label: 'Classes', value: s.classCount ?? 0 },
    { label: 'Majors', value: s.majorCount ?? 0 },
  ]
})
</script>

<style scoped>
.stat-card {
  margin-bottom: 16px;
  border: 1px solid #e8edf5;
}

.stat-label {
  font-size: 12px;
  color: #8492a6;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.stat-value {
  font-size: 26px;
  font-weight: 600;
  color: #1f2d3d;
  margin: 6px 0 2px;
}

.stat-hint {
  font-size: 12px;
  color: #a3adba;
}

.stat-card.warn .stat-value {
  color: #e6a23c;
}

.stat-card.ok .stat-value {
  color: #2e9e6b;
}
</style>
