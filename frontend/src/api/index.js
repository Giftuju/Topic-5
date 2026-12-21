import http from './http'

/** Every backend endpoint used by the frontend, grouped by feature. */

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  me: () => http.get('/auth/me'),
  changePassword: (data) => http.put('/auth/me/password', data)
}

export const categoryApi = {
  list: () => http.get('/categories'),
  create: (data) => http.post('/categories', data),
  update: (id, data) => http.put(`/categories/${id}`, data),
  remove: (id) => http.delete(`/categories/${id}`)
}

export const courseApi = {
  list: (params) => http.get('/courses', { params }),
  mine: () => http.get('/courses/mine'),
  create: (data) => http.post('/courses', data),
  update: (id, data) => http.put(`/courses/${id}`, data),
  remove: (id) => http.delete(`/courses/${id}`)
}

export const documentApi = {
  list: (params) => http.get('/documents', { params }),
  readyByCourse: (courseId) => http.get(`/documents/course/${courseId}`),
  get: (id) => http.get(`/documents/${id}`),
  upload: (formData) =>
    http.post('/documents', formData, { headers: { 'Content-Type': 'multipart/form-data' } }),
  update: (id, data) => http.put(`/documents/${id}`, data),
  remove: (id) => http.delete(`/documents/${id}`),
  reprocess: (id) => http.post(`/documents/${id}/reprocess`),
  chunks: (id, params) => http.get(`/documents/${id}/chunks`, { params })
}

/**
 * Downloads a protected file. A plain <a href> cannot send the Authorization header,
 * so the file is fetched as a Blob with Axios and then saved with a temporary link.
 */
export async function downloadDocument(id, filename) {
  const blob = await http.get(`/documents/${id}/download`, { responseType: 'blob' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || 'document'
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

export const searchApi = {
  search: (data) => http.post('/search', data)
}

export const faqApi = {
  listActive: (params) => http.get('/faqs', { params }),
  listManage: (params) => http.get('/faqs/manage', { params }),
  create: (data) => http.post('/faqs', data),
  update: (id, data) => http.put(`/faqs/${id}`, data),
  remove: (id) => http.delete(`/faqs/${id}`)
}

export const historyApi = {
  list: (params) => http.get('/history', { params }),
  get: (id) => http.get(`/history/${id}`),
  remove: (id) => http.delete(`/history/${id}`),
  submitFeedback: (id, data) => http.put(`/history/${id}/feedback`, data)
}

/** CR-5A (instructor side): Low-Satisfaction Questions + conversion to official FAQs. */
export const lowSatisfactionApi = {
  list: (params) => http.get('/instructor/low-satisfaction', { params })
}

export const adminApi = {
  stats: () => http.get('/admin/stats'),
  users: (params) => http.get('/admin/users', { params }),
  createUser: (data) => http.post('/admin/users', data),
  updateUser: (id, data) => http.put(`/admin/users/${id}`, data),
  resetPassword: (id, data) => http.put(`/admin/users/${id}/password`, data),
  deleteUser: (id) => http.delete(`/admin/users/${id}`)
}
