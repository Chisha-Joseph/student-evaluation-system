<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-head">
        <el-icon :size="30" color="#2f6fed"><School /></el-icon>
        <h1>Student Comprehensive Evaluation<br />&amp; Conduct Credit Management</h1>
        <p class="muted">Taizhou University · Software Project Training</p>
      </div>

      <el-form :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item label="Username">
          <el-input v-model="form.username" size="large" placeholder="e.g. stu001" autocomplete="username" />
        </el-form-item>
        <el-form-item label="Password">
          <el-input v-model="form.password" type="password" size="large" show-password
                    placeholder="Your password" autocomplete="current-password"
                    @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" size="large" :loading="loading" class="submit" @click="submit">
          Sign in
        </el-button>
      </el-form>

      <el-divider>Demo accounts</el-divider>
      <div class="demo">
        <el-button v-for="account in demoAccounts" :key="account.username" size="small" plain
                   @click="fill(account)">
          {{ account.label }} · {{ account.username }}
        </el-button>
      </div>
      <p class="muted hint">Every demo account uses the password shown after clicking. Data is seeded
        automatically the first time the backend starts.</p>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const form = reactive({ username: '', password: '' })
const loading = ref(false)

const demoAccounts = [
  { label: 'Administrator', username: 'admin', password: 'admin123' },
  { label: 'Advisor', username: 'advisor01', password: '123456' },
  { label: 'Class rep', username: 'rep01', password: '123456' },
  { label: 'Student', username: 'stu001', password: '123456' },
]

function fill(account) {
  form.username = account.username
  form.password = account.password
}

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('Enter both username and password')
    return
  }
  loading.value = true
  try {
    const user = await auth.login(form.username, form.password)
    ElMessage.success(`Welcome back, ${user.realName}`)
    router.push(route.query.redirect || '/')
  } catch {
    // The axios interceptor already shows the error message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #2f6fed 100%);
  padding: 24px;
}

.login-card {
  width: 420px;
  background: #fff;
  border-radius: 14px;
  padding: 32px 34px 26px;
  box-shadow: 0 18px 50px rgba(15, 30, 60, 0.28);
}

.login-head {
  text-align: center;
  margin-bottom: 22px;
}

.login-head h1 {
  font-size: 17px;
  line-height: 1.45;
  margin: 12px 0 6px;
  color: #1f2d3d;
  font-weight: 600;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.demo {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.hint {
  margin: 14px 0 0;
  text-align: center;
  line-height: 1.5;
}
</style>
