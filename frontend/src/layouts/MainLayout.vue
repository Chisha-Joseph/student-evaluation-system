<template>
  <el-container class="layout">
    <el-aside width="232px" class="aside">
      <div class="brand">
        <el-icon :size="22" color="#ffffff"><School /></el-icon>
        <div>
          <div class="brand-title">Student Evaluation</div>
          <div class="brand-sub">Conduct &amp; Credit System</div>
        </div>
      </div>

      <el-menu :default-active="activePath" router background-color="#1f2d3d"
               text-color="#c0c8d4" active-text-color="#ffffff" class="menu">
        <template v-for="group in visibleGroups" :key="group.group">
          <div class="menu-group">{{ group.group }}</div>
          <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || 'Dashboard' }}</div>
        <div class="header-right">
          <el-tooltip content="Semester used by every score and ranking" placement="bottom">
            <el-select v-model="semester" size="default" style="width: 150px" @change="changeSemester">
              <el-option v-for="item in SEMESTERS" :key="item" :label="item" :value="item" />
            </el-select>
          </el-tooltip>

          <el-dropdown trigger="click" @command="onCommand">
            <span class="user">
              <el-avatar :size="30" class="avatar">{{ initials }}</el-avatar>
              <span class="user-name">{{ auth.realName }}</span>
              <el-tag size="small" effect="plain" type="info">{{ roleLabel }}</el-tag>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">My profile</el-dropdown-item>
                <el-dropdown-item command="logout" divided>Sign out</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useAppStore, SEMESTERS } from '@/stores/app'

const auth = useAuthStore()
const app = useAppStore()
const route = useRoute()
const router = useRouter()

const NAV = [
  {
    group: 'Overview',
    items: [
      { path: '/', label: 'Dashboard', icon: 'Odometer', roles: ['ADMIN', 'ADVISOR', 'REP', 'STUDENT'] },
    ],
  },
  {
    group: 'Student',
    items: [
      { path: '/applications', label: 'My applications', icon: 'Document', roles: ['STUDENT'] },
      { path: '/my-result', label: 'My result', icon: 'Medal', roles: ['STUDENT'] },
    ],
  },
  {
    group: 'Review',
    items: [
      { path: '/reviews/first-tier', label: 'First-tier review', icon: 'Stamp', roles: ['ADMIN', 'REP'] },
      { path: '/reviews/second-tier', label: 'Second-tier review', icon: 'Finished', roles: ['ADMIN', 'ADVISOR'] },
    ],
  },
  {
    group: 'Scores',
    items: [
      { path: '/scores/base', label: 'Base scores', icon: 'EditPen', roles: ['ADMIN', 'ADVISOR'] },
      { path: '/scores/deductions', label: 'Deduction records', icon: 'Warning', roles: ['ADMIN', 'ADVISOR'] },
    ],
  },
  {
    group: 'Results',
    items: [
      { path: '/results/class', label: 'Class ranking', icon: 'Histogram', roles: ['ADMIN', 'ADVISOR', 'REP'] },
      { path: '/results/major', label: 'Major ranking', icon: 'DataLine', roles: ['ADMIN', 'ADVISOR'] },
    ],
  },
  {
    group: 'Administration',
    items: [
      { path: '/admin/majors', label: 'Majors', icon: 'Collection', roles: ['ADMIN'] },
      { path: '/admin/classes', label: 'Classes', icon: 'OfficeBuilding', roles: ['ADMIN'] },
      { path: '/admin/users', label: 'Accounts', icon: 'User', roles: ['ADMIN'] },
      { path: '/admin/categories', label: 'Scoring categories', icon: 'Files', roles: ['ADMIN'] },
    ],
  },
]

const visibleGroups = computed(() =>
  NAV.map((group) => ({ ...group, items: group.items.filter((item) => item.roles.includes(auth.role)) }))
    .filter((group) => group.items.length > 0),
)

const activePath = computed(() => route.path)

const ROLE_LABELS = {
  ADMIN: 'Administrator',
  ADVISOR: 'Advisor',
  REP: 'Class representative',
  STUDENT: 'Student',
}
const roleLabel = computed(() => ROLE_LABELS[auth.role] || auth.role)
const initials = computed(() => (auth.realName || '?').trim().charAt(0).toUpperCase())

const semester = computed({
  get: () => app.semester,
  set: (value) => app.setSemester(value),
})

function changeSemester() {
  // Views watch the store value and reload their own data
}

async function onCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  await ElMessageBox.confirm('Sign out of the system?', 'Confirm', { type: 'warning' })
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
}

.aside {
  background: #1f2d3d;
  color: #fff;
  display: flex;
  flex-direction: column;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-title {
  font-size: 15px;
  font-weight: 600;
  color: #fff;
}

.brand-sub {
  font-size: 11px;
  color: #8c9bb0;
}

.menu {
  border-right: none;
  flex: 1;
}

.menu-group {
  padding: 14px 20px 6px;
  font-size: 11px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #6b7c93;
}

.menu :deep(.el-menu-item) {
  height: 42px;
  line-height: 42px;
}

.menu :deep(.el-menu-item.is-active) {
  background: #2f6fed;
}

.header {
  background: #fff;
  border-bottom: 1px solid #e6ebf2;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
}

.avatar {
  background: #2f6fed;
  color: #fff;
  font-weight: 600;
}

.user-name {
  font-size: 14px;
}

.main {
  background: #f2f5f9;
  padding: 0;
}
</style>
