import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  me: () => request.get('/auth/me'),
  changePassword: (data) => request.post('/auth/change-password', data),
}

export const metaApi = {
  classes: () => request.get('/meta/classes'),
  myClasses: () => request.get('/meta/my-classes'),
  majors: () => request.get('/meta/majors'),
  categories: () => request.get('/meta/categories'),
  advisors: () => request.get('/meta/advisors'),
  representatives: () => request.get('/meta/representatives'),
}

export const adminApi = {
  majors: () => request.get('/admin/majors'),
  createMajor: (data) => request.post('/admin/majors', data),
  updateMajor: (id, data) => request.put(`/admin/majors/${id}`, data),
  deleteMajor: (id) => request.delete(`/admin/majors/${id}`),

  classes: () => request.get('/admin/classes'),
  createClass: (data) => request.post('/admin/classes', data),
  updateClass: (id, data) => request.put(`/admin/classes/${id}`, data),
  deleteClass: (id) => request.delete(`/admin/classes/${id}`),

  users: (params) => request.get('/admin/users', { params }),
  createUser: (data) => request.post('/admin/users', data),
  updateUser: (id, data) => request.put(`/admin/users/${id}`, data),
  deleteUser: (id) => request.delete(`/admin/users/${id}`),

  categories: () => request.get('/admin/categories'),
  createCategory: (data) => request.post('/admin/categories', data),
  updateCategory: (id, data) => request.put(`/admin/categories/${id}`, data),
  deleteCategory: (id) => request.delete(`/admin/categories/${id}`),
}

export const applicationApi = {
  mine: (semester) => request.get('/applications/mine', { params: { semester } }),
  detail: (id) => request.get(`/applications/${id}`),
  logs: (id) => request.get(`/applications/${id}/logs`),
  create: (data) => request.post('/applications', data),
  resubmit: (id, data) => request.put(`/applications/${id}/resubmit`, data),
  remove: (id) => request.delete(`/applications/${id}`),
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/files/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
}

export const reviewApi = {
  firstQueue: (status) => request.get('/reviews/first-tier', { params: { status } }),
  firstReview: (id, data) => request.post(`/reviews/${id}/first-tier`, data),
  secondQueue: (status) => request.get('/reviews/second-tier', { params: { status } }),
  secondReview: (id, data) => request.post(`/reviews/${id}/second-tier`, data),
  batchSecond: (data) => request.post('/reviews/second-tier/batch', data),
}

export const scoreApi = {
  classStudents: (classId, semester) =>
    request.get(`/scores/class/${classId}/students`, { params: { semester } }),
  saveBase: (rows) => request.post('/scores/base', rows),
  deductions: (classId, semester) =>
    request.get('/scores/deductions', { params: { classId, semester } }),
  addDeduction: (data) => request.post('/scores/deductions', data),
  deleteDeduction: (id) => request.delete(`/scores/deductions/${id}`),
  me: (semester) => request.get('/scores/me', { params: { semester } }),
  student: (studentId, semester) => request.get(`/scores/student/${studentId}`, { params: { semester } }),
  stats: () => request.get('/stats/overview'),
}

export const rankingApi = {
  classRanking: (classId, semester) =>
    request.get('/rankings/class', { params: { classId, semester } }),
  majorRanking: (majorId, semester) =>
    request.get('/rankings/major', { params: { majorId, semester } }),
  exportClass: (classId, semester) =>
    request.get('/rankings/class/export', { params: { classId, semester }, responseType: 'blob' }),
  exportStudent: (studentId, semester) =>
    request.get('/rankings/student/export', { params: { studentId, semester }, responseType: 'blob' }),
}

/** Saves a Blob returned by the API as a local file. */
export function downloadBlob(blob, filename) {
  const url = window.URL.createObjectURL(new Blob([blob]))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}
