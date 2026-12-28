import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器：自动注入 Bearer Token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('campus_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 200) {
      if (res.code === 401 || res.code === 403) {
        localStorage.removeItem('campus_token')
        localStorage.removeItem('campus_user')
        window.dispatchEvent(new Event('auth_logout'))
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res.data
  },
  (error) => {
    if (error.response?.status === 401 || error.response?.status === 403) {
      localStorage.removeItem('campus_token')
      localStorage.removeItem('campus_user')
      window.dispatchEvent(new Event('auth_logout'))
    }
    const msg = error.response?.data?.message || error.message || '网络通信异常'
    return Promise.reject(new Error(msg))
  }
)

export const api = {
  // 1. 认证与菜单
  getPublicSchools: () => request.get('/auth/schools'),
  login: (data: { schoolId?: number | null; username: string; password: string }) => request.post('/auth/login', data),
  getCurrentUser: () => request.get('/auth/current-user'),
  getNavMenus: () => request.get('/menu/nav'),

  // 2. 大屏监控与设备管理
  getDevices: (schoolId?: number) => request.get(`/admin/devices${schoolId ? '?schoolId=' + schoolId : ''}`),
  refreshPairCode: (deviceUuid: string) => request.post(`/device/pair-code/refresh?deviceUuid=${deviceUuid}`),
  pairDevice: (data: { schoolId: number; pairCode: string; roomName: string; classId: number }) =>
    request.post('/teacher/device/pair', data),
  relocateDevice: (data: { schoolId: number; deviceUuid: string; roomName: string; classId: number }) =>
    request.post('/admin/device/relocate', data),
  unbindDevice: (data: { schoolId: number; deviceUuid: string }) =>
    request.post('/admin/device/unbind', data),

  // 3. 物理空间教室管理
  getRooms: (schoolId?: number) => request.get(`/room/list${schoolId ? '?schoolId=' + schoolId : ''}`),
  createRoom: (data: any) => request.post('/room/create', data),
  deleteRoom: (id: number) => request.delete(`/room/${id}`),

  // 4. 教师账号与准入管理
  getTeachers: (schoolId?: number) => request.get(`/user/teachers${schoolId ? '?schoolId=' + schoolId : ''}`),
  createTeacher: (data: any) => request.post('/user/teacher/create', data),
  toggleUserStatus: (userId: number, status: number) => request.post(`/user/${userId}/status?status=${status}`),
  resetPassword: (userId: number) => request.post(`/user/${userId}/reset-password`),
  getTeacherClasses: (userId: number) => request.get(`/user/teacher/${userId}/classes`),
  assignTeacherClasses: (userId: number, classIds: number[]) => request.post(`/user/teacher/${userId}/classes`, classIds),
  getMyTeacherClasses: (teacherId?: number, schoolId?: number) =>
    request.get('/teacher/classes', { params: { teacherId, schoolId } }),

  // 5. 学年与班级管理
  getClasses: (schoolId?: number) => request.get(`/admin/classes${schoolId ? '?schoolId=' + schoolId : ''}`),
  createClass: (data: any) => request.post('/admin/class/create', data),
  updateClass: (data: any) => request.put('/admin/class/update', data),
  deleteClass: (id: number) => request.delete(`/admin/class/${id}`),
  batchInitClasses: (data: { schoolId: number; schoolType?: string; classesPerGrade?: number; baseYear?: number }) =>
    request.post('/admin/class/batch-init', data),
  upgradeAcademicYear: (data: { schoolId: number; newAcademicYear: string; graduationGrade?: number }) =>
    request.post('/admin/academic/upgrade', data),

  // 6. 数据字典管理
  getDictTypes: () => request.get('/dict/types'),
  getDictData: (dictType: string) => request.get(`/dict/data/${dictType}`),
  addDictData: (data: any) => request.post('/dict/data', data),
  deleteDictData: (id: number) => request.delete(`/dict/data/${id}`),

  // 7. 平台超管租户管理
  getTenants: () => request.get('/super/tenants'),
  createTenant: (data: any) => request.post('/super/tenant/create', data),
  updateQuota: (schoolId: number, quota: number) => request.post(`/super/tenant/${schoolId}/quota?quota=${quota}`),
  toggleSchoolStatus: (schoolId: number, status: number) => request.post(`/super/tenant/${schoolId}/status?status=${status}`),
  renewTenant: (schoolId: number, data: { years?: number; expireAt?: string }) =>
    request.post(`/super/tenant/${schoolId}/renew`, data),
  impersonateTenant: (schoolId: number) => request.post(`/super/tenant/${schoolId}/impersonate`),

  // 用户个人中心
  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    request.post('/user/change-password', data),

  // 8. 历史归档管理
  getArchiveStats: (schoolId?: number) =>
    request.get(`/admin/archive/stats${schoolId ? '?schoolId=' + schoolId : ''}`),
  getArchivedClasses: (params?: { schoolId?: number; enrollmentYear?: number; keyword?: string }) =>
    request.get('/admin/archive/classes', { params }),
  getArchivedTeachers: (params?: { schoolId?: number; academicYear?: string; keyword?: string }) =>
    request.get('/admin/archive/teachers', { params }),
  getArchivedAcademicYears: (schoolId?: number) =>
    request.get(`/admin/archive/academic-years${schoolId ? '?schoolId=' + schoolId : ''}`),
  getArchivedNotices: (params?: { schoolId?: number; teacherId?: number; classId?: number; academicYear?: string; keyword?: string }) =>
    request.get('/admin/archive/notices', { params }),

  // 9. 通知投送与回执审计
  sendNotice: (data: any) => request.post('/teacher/notice/send', data),
  getNoticeHistory: (teacherId?: number, schoolId: number = 1) =>
    request.get(`/teacher/notice/history?${teacherId ? 'teacherId=' + teacherId + '&' : ''}schoolId=${schoolId}`),
  getNoticeDetail: (noticeId: number) => request.get(`/teacher/notice/${noticeId}`),
  recallNotice: (noticeId: number, teacherId?: number) =>
    request.post(`/teacher/notice/${noticeId}/recall${teacherId ? '?teacherId=' + teacherId : ''}`),

  // 10. 教师常用快捷短语管理
  getTeacherPhrases: (teacherId?: number, schoolId?: number) =>
    request.get('/teacher/phrases', { params: { teacherId, schoolId } }),
  createPhrase: (data: { phraseTitle: string; content: string; icon?: string; sortOrder?: number }) =>
    request.post('/teacher/phrase/create', data),
  updatePhrase: (data: { id: number; phraseTitle?: string; content?: string; icon?: string; sortOrder?: number }) =>
    request.put('/teacher/phrase/update', data),
  deletePhrase: (id: number) =>
    request.delete(`/teacher/phrase/${id}`),
  initDefaultPhrases: (teacherId?: number, schoolId?: number) =>
    request.post('/teacher/phrase/init-default', null, { params: { teacherId, schoolId } })
}
