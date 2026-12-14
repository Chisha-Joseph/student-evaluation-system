import { createRouter, createWebHistory } from 'vue-router'

/**
 * Route table. `meta.roles` is enforced by the guard below and mirrors the
 * backend @PreAuthorize rules, so the UI never offers an action the API rejects.
 */
const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: 'Sign in' },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: 'Dashboard' },
      },
      {
        path: 'applications',
        name: 'my-applications',
        component: () => import('@/views/student/MyApplicationsView.vue'),
        meta: { title: 'My applications', roles: ['STUDENT'] },
      },
      {
        path: 'my-result',
        name: 'my-result',
        component: () => import('@/views/student/MyResultView.vue'),
        meta: { title: 'My evaluation result', roles: ['STUDENT'] },
      },
      {
        path: 'reviews/first-tier',
        name: 'first-tier',
        component: () => import('@/views/review/FirstTierView.vue'),
        meta: { title: 'First-tier review', roles: ['ADMIN', 'REP'] },
      },
      {
        path: 'reviews/second-tier',
        name: 'second-tier',
        component: () => import('@/views/review/SecondTierView.vue'),
        meta: { title: 'Second-tier review', roles: ['ADMIN', 'ADVISOR'] },
      },
      {
        path: 'scores/base',
        name: 'base-scores',
        component: () => import('@/views/score/BaseScoreView.vue'),
        meta: { title: 'Base scores', roles: ['ADMIN', 'ADVISOR'] },
      },
      {
        path: 'scores/deductions',
        name: 'deductions',
        component: () => import('@/views/score/DeductionView.vue'),
        meta: { title: 'Deduction records', roles: ['ADMIN', 'ADVISOR'] },
      },
      {
        path: 'results/class',
        name: 'class-ranking',
        component: () => import('@/views/result/ClassRankingView.vue'),
        meta: { title: 'Class ranking', roles: ['ADMIN', 'ADVISOR', 'REP'] },
      },
      {
        path: 'results/major',
        name: 'major-ranking',
        component: () => import('@/views/result/MajorRankingView.vue'),
        meta: { title: 'Major ranking', roles: ['ADMIN', 'ADVISOR'] },
      },
      {
        path: 'admin/majors',
        name: 'admin-majors',
        component: () => import('@/views/admin/MajorView.vue'),
        meta: { title: 'Majors', roles: ['ADMIN'] },
      },
      {
        path: 'admin/classes',
        name: 'admin-classes',
        component: () => import('@/views/admin/ClassView.vue'),
        meta: { title: 'Classes', roles: ['ADMIN'] },
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/views/admin/UserView.vue'),
        meta: { title: 'Accounts', roles: ['ADMIN'] },
      },
      {
        path: 'admin/categories',
        name: 'admin-categories',
        component: () => import('@/views/admin/CategoryView.vue'),
        meta: { title: 'Scoring categories', roles: ['ADMIN'] },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: 'My profile' },
      },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.public) {
    return token && to.name === 'login' ? { name: 'dashboard' } : true
  }
  if (!token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  const user = JSON.parse(localStorage.getItem('user') || 'null')
  if (to.meta.roles && user && !to.meta.roles.includes(user.role)) {
    return { name: 'dashboard' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} | Student Evaluation System` : 'Student Evaluation System'
})

export default router
