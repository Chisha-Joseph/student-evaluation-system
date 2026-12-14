<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">My profile</h2>
        <p class="page-subtitle">Account information and password</p>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :md="11" :xs="24">
        <div class="card-block">
          <h3 class="section-title">Account</h3>
          <div class="detail-grid">
            <div class="label">Username</div>
            <div>{{ user?.username }}</div>
            <div class="label">Name</div>
            <div>{{ user?.realName }}</div>
            <div class="label">Role</div>
            <div>{{ roleLabel }}</div>
            <div class="label">Student number</div>
            <div>{{ user?.studentNo || '—' }}</div>
            <div class="label">Major</div>
            <div>{{ user?.majorName || '—' }}</div>
            <div class="label">Class</div>
            <div>{{ user?.className || '—' }}</div>
            <div class="label">Email</div>
            <div>{{ user?.email || '—' }}</div>
            <div class="label">Status</div>
            <div>
              <el-tag size="small" :type="user?.enabled ? 'success' : 'info'">
                {{ user?.enabled ? 'Active' : 'Disabled' }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-col>

      <el-col :md="13" :xs="24">
        <div class="card-block">
          <h3 class="section-title">Change password</h3>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="150px">
            <el-form-item label="Current password" prop="oldPassword">
              <el-input v-model="form.oldPassword" type="password" show-password autocomplete="current-password" />
            </el-form-item>
            <el-form-item label="New password" prop="newPassword">
              <el-input v-model="form.newPassword" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-form-item label="Confirm password" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="submit">Update password</el-button>
            </el-form-item>
          </el-form>
          <el-alert type="info" :closable="false" show-icon
                    title="Passwords are stored as BCrypt hashes; the new one must be at least 6 characters." />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const user = ref(auth.user)
const saving = ref(false)
const formRef = ref()

const ROLE_LABELS = {
  ADMIN: 'Administrator',
  ADVISOR: 'Advisor',
  REP: 'Class representative',
  STUDENT: 'Student',
}
const roleLabel = computed(() => ROLE_LABELS[auth.role] || auth.role)

const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const rules = {
  oldPassword: [{ required: true, message: 'Enter your current password', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'Enter a new password', trigger: 'blur' },
    { min: 6, message: 'At least 6 characters', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: 'Repeat the new password', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.newPassword) callback(new Error('The two passwords do not match'))
        else callback()
      },
      trigger: 'blur',
    },
  ],
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    await authApi.changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success('Password updated')
    form.oldPassword = ''
    form.newPassword = ''
    form.confirmPassword = ''
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    user.value = await auth.reloadProfile()
  } catch {
    // keep the cached profile
  }
})
</script>
