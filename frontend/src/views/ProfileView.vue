<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { errorMessage, formatDateTime, roleLabel, roleTagType } from '../utils/format'

const auth = useAuthStore()

const formRef = ref(null)
const saving = ref(false)
const form = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })

const rules = {
  currentPassword: [{ required: true, message: 'Current password is required', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'New password is required', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,72}$/,
      message: '8-72 characters with uppercase, lowercase, digit and special character',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: 'Please repeat the new password', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.newPassword) callback(new Error('Passwords do not match'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function changePassword() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    await authApi.changePassword({ currentPassword: form.currentPassword, newPassword: form.newPassword })
    ElMessage.success('Password changed successfully')
    form.currentPassword = ''
    form.newPassword = ''
    form.confirmPassword = ''
    formRef.value.clearValidate()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not change the password'))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">My profile</h1>
        <p class="cq-page-subtitle">Your account details and password settings.</p>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="10" style="margin-bottom: 16px">
        <div class="cq-card">
          <div class="section-heading" style="margin-top: 0">Account details</div>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="Full name">{{ auth.user?.fullName }}</el-descriptions-item>
            <el-descriptions-item label="Username">{{ auth.user?.username }}</el-descriptions-item>
            <el-descriptions-item label="Email">{{ auth.user?.email }}</el-descriptions-item>
            <el-descriptions-item label="Role">
              <el-tag :type="roleTagType(auth.role)" size="small">{{ roleLabel(auth.role) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="User ID">{{ auth.user?.id }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </el-col>

      <el-col :xs="24" :md="14" style="margin-bottom: 16px">
        <div class="cq-card">
          <div class="section-heading" style="margin-top: 0">Change password</div>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="changePassword">
            <el-form-item label="Current password" prop="currentPassword">
              <el-input v-model="form.currentPassword" type="password" show-password autocomplete="current-password" />
            </el-form-item>
            <el-form-item label="New password" prop="newPassword">
              <el-input v-model="form.newPassword" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-form-item label="Confirm new password" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-button type="primary" :loading="saving" native-type="submit">Update password</el-button>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>
