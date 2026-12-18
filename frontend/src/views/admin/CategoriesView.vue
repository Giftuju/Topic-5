<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi } from '../../api'
import { errorMessage, formatDateTime } from '../../utils/format'

const categories = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const dialogError = ref('')
const editingId = ref(null)
const form = reactive({ name: '', description: '' })

async function load() {
  loading.value = true
  try {
    categories.value = await categoryApi.list()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load categories'))
  } finally {
    loading.value = false
  }
}

onMounted(load)

function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  dialogError.value = ''
  dialogVisible.value = true
}

function openEdit(category) {
  editingId.value = category.id
  form.name = category.name
  form.description = category.description || ''
  dialogError.value = ''
  dialogVisible.value = true
}

async function submit() {
  dialogError.value = ''
  if (!form.name.trim()) {
    dialogError.value = 'Category name is required.'
    return
  }
  saving.value = true
  try {
    const payload = { name: form.name.trim(), description: form.description.trim() || null }
    if (editingId.value) {
      await categoryApi.update(editingId.value, payload)
      ElMessage.success('Category updated')
    } else {
      await categoryApi.create(payload)
      ElMessage.success('Category created')
    }
    dialogVisible.value = false
    await load()
  } catch (err) {
    dialogError.value = errorMessage(err, 'Could not save the category')
  } finally {
    saving.value = false
  }
}

async function remove(category) {
  try {
    await ElMessageBox.confirm(`Delete the category "${category.name}"? Categories that still contain courses cannot be deleted.`, 'Delete category', {
      type: 'warning',
      confirmButtonText: 'Delete',
      cancelButtonText: 'Cancel'
    })
    await categoryApi.remove(category.id)
    ElMessage.success('Category deleted')
    await load()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the category'))
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Course categories</h1>
        <p class="cq-page-subtitle">Organise courses into high-level categories such as Computer Science or Data Science.</p>
      </div>
      <el-button type="primary" @click="openCreate">New category</el-button>
    </div>

    <div class="cq-card">
      <el-table v-loading="loading" :data="categories" style="width: 100%" empty-text="No categories yet.">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="Name" min-width="180" />
        <el-table-column prop="description" label="Description" min-width="260" />
        <el-table-column prop="courseCount" label="Courses" width="100" />
        <el-table-column label="Created" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">Edit</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit category' : 'Create category'" width="480px">
      <el-alert v-if="dialogError" :title="dialogError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Name"><el-input v-model="form.name" maxlength="100" /></el-form-item>
        <el-form-item label="Description"><el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? 'Save changes' : 'Create category' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>
