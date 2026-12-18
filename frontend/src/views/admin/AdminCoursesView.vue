<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, categoryApi, courseApi } from '../../api'
import { errorMessage } from '../../utils/format'

const courses = ref([])
const categories = ref([])
const instructors = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const dialogError = ref('')
const editingId = ref(null)
const form = reactive({ code: '', name: '', description: '', categoryId: null, instructorId: null })

async function load() {
  loading.value = true
  try {
    const [courseList, categoryList, instructorList] = await Promise.all([
      courseApi.list(),
      categoryApi.list(),
      adminApi.users({ role: 'INSTRUCTOR' })
    ])
    courses.value = courseList
    categories.value = categoryList
    instructors.value = instructorList
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load courses'))
  } finally {
    loading.value = false
  }
}

onMounted(load)

function openCreate() {
  editingId.value = null
  Object.assign(form, { code: '', name: '', description: '', categoryId: null, instructorId: null })
  dialogError.value = ''
  dialogVisible.value = true
}

function openEdit(course) {
  editingId.value = course.id
  Object.assign(form, {
    code: course.code,
    name: course.name,
    description: course.description || '',
    categoryId: course.categoryId,
    instructorId: course.instructorId
  })
  dialogError.value = ''
  dialogVisible.value = true
}

async function submit() {
  dialogError.value = ''
  if (!form.code.trim() || !form.name.trim()) {
    dialogError.value = 'Course code and name are required.'
    return
  }
  if (!form.categoryId || !form.instructorId) {
    dialogError.value = 'Please select a category and an instructor.'
    return
  }
  saving.value = true
  try {
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      description: form.description.trim() || null,
      categoryId: form.categoryId,
      instructorId: form.instructorId
    }
    if (editingId.value) {
      await courseApi.update(editingId.value, payload)
      ElMessage.success('Course updated')
    } else {
      await courseApi.create(payload)
      ElMessage.success('Course created')
    }
    dialogVisible.value = false
    await load()
  } catch (err) {
    dialogError.value = errorMessage(err, 'Could not save the course')
  } finally {
    saving.value = false
  }
}

async function remove(course) {
  try {
    await ElMessageBox.confirm(
      `Delete the course "${course.code} — ${course.name}"? A course that still has documents or FAQs cannot be deleted.`,
      'Delete course',
      { type: 'warning', confirmButtonText: 'Delete', cancelButtonText: 'Cancel' }
    )
    await courseApi.remove(course.id)
    ElMessage.success('Course deleted')
    await load()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the course'))
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Courses</h1>
        <p class="cq-page-subtitle">Each course belongs to one category and is assigned to one instructor.</p>
      </div>
      <el-button type="primary" @click="openCreate">New course</el-button>
    </div>

    <div class="cq-card">
      <el-table v-loading="loading" :data="courses" style="width: 100%" empty-text="No courses yet.">
        <el-table-column prop="code" label="Code" width="100" />
        <el-table-column prop="name" label="Name" min-width="180" />
        <el-table-column prop="categoryName" label="Category" width="160" />
        <el-table-column prop="instructorName" label="Instructor" width="170" />
        <el-table-column label="Documents" width="120">
          <template #default="{ row }">{{ row.readyDocumentCount }} ready / {{ row.documentCount }} total</template>
        </el-table-column>
        <el-table-column prop="description" label="Description" min-width="220" />
        <el-table-column label="Actions" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">Edit</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit course' : 'Create course'" width="540px">
      <el-alert v-if="dialogError" :title="dialogError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="Code"><el-input v-model="form.code" maxlength="20" placeholder="CS301" /></el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item label="Name"><el-input v-model="form.name" maxlength="150" placeholder="Database Systems" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="Description"><el-input v-model="form.description" type="textarea" :rows="2" maxlength="1000" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="Category">
              <el-select v-model="form.categoryId" placeholder="Select category" style="width: 100%">
                <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Instructor">
              <el-select v-model="form.instructorId" placeholder="Select instructor" style="width: 100%">
                <el-option v-for="instructor in instructors" :key="instructor.id" :label="instructor.fullName" :value="instructor.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? 'Save changes' : 'Create course' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>
