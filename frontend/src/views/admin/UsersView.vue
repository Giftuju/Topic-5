<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api'
import { errorMessage, formatDateTime, roleLabel, roleTagType } from '../../utils/format'

const users = ref([])
const loading = ref(false)
const filters = reactive({ role: '', q: '' })
let keywordTimer = null

const roles = ['STUDENT', 'INSTRUCTOR', 'ADMIN']

async function load() {
  loading.value = true
  try {
    const params = {}
    if (filters.role) params.role = filters.role
    if (filters.q.trim()) params.q = filters.q.trim()
    users.value = await adminApi.users(params)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load users'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(() => filters.role, load)
watch(
  () => filters.q,
  () => {
    clearTimeout(keywordTimer)
    keywordTimer = setTimeout(load, 350)
  }
)

// ---------- Create dialog ----------
const createVisible = ref(false)
const createSaving = ref(false)
const createError = ref('')
const createForm = reactive({ username: '', email: '', fullName: '', password: '', role: 'STUDENT' })

function openCreate() {
  Object.assign(createForm, { username: '', email: '', fullName: '', password: '', role: 'STUDENT' })
  createError.value = ''
  createVisible.value = true
}

async function submitCreate() {
  createError.value = ''
  if (!createForm.username.trim() || !createForm.email.trim() || !createForm.fullName.trim() || !createForm.password) {
    createError.value = 'All fields are required.'
    return
  }
  createSaving.value = true
  try {
    await adminApi.createUser({ ...createForm, username: createForm.username.trim(), email: createForm.email.trim(), fullName: createForm.fullName.trim() })
    ElMessage.success('User account created')
    createVisible.value = false
    await load()
  } catch (err) {
    createError.value = errorMessage(err, 'Could not create the user')
  } finally {
    createSaving.value = false
  }
}

// ---------- Edit dialog ----------
const editVisible = ref(false)
const editSaving = ref(false)
const editError = ref('')
const editForm = reactive({ id: null, username: '', email: '', fullName: '', role: 'STUDENT', active: true })

function openEdit(user) {
  Object.assign(editForm, { id: user.id, username: user.username, email: user.email, fullName: user.fullName, role: user.role, active: user.active })
  editError.value = ''
  editVisible.value = true
}

async function submitEdit() {
  editError.value = ''
  if (!editForm.email.trim() || !editForm.fullName.trim()) {
    editError.value = 'Email and full name are required.'
    return
  }
  editSaving.value = true
  try {
    await adminApi.updateUser(editForm.id, {
      email: editForm.email.trim(),
      fullName: editForm.fullName.trim(),
      role: editForm.role,
      active: editForm.active
    })
    ElMessage.success('User updated')
    editVisible.value = false
    await load()
  } catch (err) {
    editError.value = errorMessage(err, 'Could not update the user')
  } finally {
    editSaving.value = false
  }
}

// ---------- Reset password dialog ----------
const resetVisible = ref(false)
const resetSaving = ref(false)
const resetError = ref('')
const resetForm = reactive({ id: null, username: '', newPassword: '' })

function openReset(user) {
  Object.assign(resetForm, { id: user.id, username: user.username, newPassword: '' })
  resetError.value = ''
  resetVisible.value = true
}

async function submitReset() {
  resetError.value = ''
  if (!resetForm.newPassword) {
    resetError.value = 'Please enter a new password.'
    return
  }
  resetSaving.value = true
  try {
    await adminApi.resetPassword(resetForm.id, { newPassword: resetForm.newPassword })
    ElMessage.success(`Password for ${resetForm.username} has been reset`)
    resetVisible.value = false
  } catch (err) {
    resetError.value = errorMessage(err, 'Could not reset the password')
  } finally {
    resetSaving.value = false
  }
}

async function remove(user) {
  try {
    await ElMessageBox.confirm(
      `Delete the account "${user.username}" (${user.fullName})? Users who own courses, documents or FAQs cannot be deleted — disable them instead.`,
      'Delete user',
      { type: 'warning', confirmButtonText: 'Delete', cancelButtonText: 'Cancel' }
    )
    await adminApi.deleteUser(user.id)
    ElMessage.success('User account deleted')
    await load()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the user'))
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">User management</h1>
        <p class="cq-page-subtitle">Create accounts, assign roles, disable accounts and reset passwords.</p>
      </div>
      <el-button type="primary" @click="openCreate">New user</el-button>
    </div>

    <div class="cq-card">
      <div class="cq-toolbar">
        <el-select v-model="filters.role" clearable placeholder="All roles" style="width: 180px">
          <el-option v-for="role in roles" :key="role" :label="roleLabel(role)" :value="role" />
        </el-select>
        <el-input v-model="filters.q" clearable placeholder="Search username, name or email" style="width: 280px" />
        <el-button @click="load">Refresh</el-button>
      </div>

      <el-table v-loading="loading" :data="users" style="width: 100%" empty-text="No users found.">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="Username" width="140" />
        <el-table-column prop="fullName" label="Full name" min-width="160" />
        <el-table-column prop="email" label="Email" min-width="190" />
        <el-table-column label="Role" width="130">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)" size="small">{{ roleLabel(row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Status" width="100">
          <template #default="{ row }">
            <el-tag :type="row.active ? 'success' : 'info'" size="small" effect="plain">{{ row.active ? 'Active' : 'Disabled' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Created" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="250" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">Edit</el-button>
            <el-button size="small" @click="openReset(row)">Reset password</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="createVisible" title="Create user account" width="520px">
      <el-alert v-if="createError" :title="createError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Username"><el-input v-model="createForm.username" maxlength="50" /></el-form-item>
        <el-form-item label="Full name"><el-input v-model="createForm.fullName" maxlength="100" /></el-form-item>
        <el-form-item label="Email"><el-input v-model="createForm.email" maxlength="120" /></el-form-item>
        <el-form-item label="Password (8–72 characters with upper, lower, digit and special character)">
          <el-input v-model="createForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="Role">
          <el-select v-model="createForm.role" style="width: 100%">
            <el-option v-for="role in roles" :key="role" :label="roleLabel(role)" :value="role" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="createSaving" @click="submitCreate">Create user</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="Edit user" width="520px">
      <el-alert v-if="editError" :title="editError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Username"><el-input :model-value="editForm.username" disabled /></el-form-item>
        <el-form-item label="Full name"><el-input v-model="editForm.fullName" maxlength="100" /></el-form-item>
        <el-form-item label="Email"><el-input v-model="editForm.email" maxlength="120" /></el-form-item>
        <el-form-item label="Role">
          <el-select v-model="editForm.role" style="width: 100%">
            <el-option v-for="role in roles" :key="role" :label="roleLabel(role)" :value="role" />
          </el-select>
        </el-form-item>
        <el-form-item label="Account enabled">
          <el-switch v-model="editForm.active" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitEdit">Save changes</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" :title="`Reset password — ${resetForm.username}`" width="460px">
      <el-alert v-if="resetError" :title="resetError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="New password (8–72 characters with upper, lower, digit and special character)">
          <el-input v-model="resetForm.newPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="resetSaving" @click="submitReset">Reset password</el-button>
      </template>
    </el-dialog>
  </div>
</template>
