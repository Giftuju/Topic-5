<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { errorMessage } from '../utils/format'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const form = ref({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

const demoAccounts = [
  { username: 'student1', password: 'Student@123', role: 'Student' },
  { username: 'instructor1', password: 'Instructor@123', role: 'Instructor (CS301, SE302)' },
  { username: 'instructor2', password: 'Instructor@123', role: 'Instructor (CS305, DS310)' },
  { username: 'admin', password: 'Admin@123', role: 'Administrator' }
]

onMounted(() => {
  if (route.query.expired) {
    ElMessage.info('Your session has expired. Please sign in again.')
  }
})

function useAccount(account) {
  form.value.username = account.username
  form.value.password = account.password
}

async function submit() {
  error.value = ''
  if (!form.value.username.trim() || !form.value.password) {
    error.value = 'Please enter your username and password.'
    return
  }
  loading.value = true
  try {
    await auth.login(form.value.username.trim(), form.value.password)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.push(redirect || auth.homePath)
  } catch (err) {
    error.value = errorMessage(err, 'Login failed. Please check your username and password.')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="login-hero">
      <h1>CourseQ</h1>
      <p>
        An intelligent course material question-answering and knowledge retrieval system. Instructors upload
        lecture notes and training documents, the system extracts and indexes searchable knowledge chunks, and
        students receive ranked passages with clear source citations.
      </p>
      <ul>
        <li>Upload PDF, Word (.docx), TXT and Markdown course materials</li>
        <li>Ask natural-language questions or search with keywords</li>
        <li>Prioritised standard FAQ answers plus cited passages with highlighted keywords</li>
        <li>Personal query history and administrator analytics</li>
      </ul>
    </section>

    <section class="login-panel">
      <div class="login-card">
        <h2 style="margin: 0 0 4px">Sign in</h2>
        <p class="cq-muted" style="margin: 0 0 18px">Use your CourseQ account to continue.</p>

        <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon style="margin-bottom: 14px" />

        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="Username">
            <el-input v-model="form.username" size="large" placeholder="e.g. student1" autocomplete="username" autofocus />
          </el-form-item>
          <el-form-item label="Password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="Your password"
              autocomplete="current-password"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%" native-type="submit" :loading="loading">
            Sign in
          </el-button>
        </el-form>

        <el-divider>Demonstration accounts</el-divider>
        <table class="demo-table">
          <thead>
            <tr>
              <th>Username</th>
              <th>Password</th>
              <th>Role</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="account in demoAccounts" :key="account.username">
              <td><code>{{ account.username }}</code></td>
              <td><code>{{ account.password }}</code></td>
              <td>{{ account.role }}</td>
              <td><el-button link type="primary" size="small" @click="useAccount(account)">Use</el-button></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
