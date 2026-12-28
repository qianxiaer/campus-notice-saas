import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器：自动注入 Bearer Token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('teacher_token')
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
        localStorage.removeItem('teacher_token')
        localStorage.removeItem('teacher_user')
        window.dispatchEvent(new Event('teacher_logout'))
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res.data
  },
  (error) => {
    if (error.response?.status === 401 || error.response?.status === 403) {
      localStorage.removeItem('teacher_token')
      localStorage.removeItem('teacher_user')
      window.dispatchEvent(new Event('teacher_logout'))
    }
    const msg = error.response?.data?.message || error.message || '网络连接异常'
    return Promise.reject(new Error(msg))
  }
)

export const api = {
  // 1. 登录与学校
  getPublicSchools: () => request.get('/auth/schools'),
  login: (data: { schoolId?: number | null; username: string; password: string }) => request.post('/auth/login', data),
  registerTrialTeacher: (data: { schoolName: string; realName: string; mobile: string; password: string; className?: string }) =>
    request.post('/auth/teacher/register', data),
  getCurrentUser: () => request.get('/auth/current-user'),

  // 2. 教师任教班级列表 (含对应教室及大屏在线状态)
  getClasses: (teacherId: number, schoolId: number = 1) =>
    request.get(`/teacher/classes?teacherId=${teacherId}&schoolId=${schoolId}`),

  // 3. 投送大屏通知
  sendNotice: (data: {
    schoolId: number
    teacherId: number
    teacherName: string
    noticeType: string
    displayMode: string
    classIds: number[]
    content: string
    ttsEnabled: number
    durationSec: number
  }) => request.post('/teacher/notice/send', data),

  // 4. 查询教师发信流水
  getHistory: (teacherId: number, schoolId: number = 1) =>
    request.get(`/teacher/notice/history?teacherId=${teacherId}&schoolId=${schoolId}`),

  // 5. 查询通知详情与大屏 ACK 实时回执
  getNoticeDetail: (noticeId: number) => request.get(`/teacher/notice/${noticeId}`),

  // 6. 撤回通知
  recallNotice: (noticeId: number, teacherId: number) =>
    request.post(`/teacher/notice/${noticeId}/recall?teacherId=${teacherId}`),

  // 7. 6位配对码认领大屏
  pairDevice: (data: {
    schoolId: number
    pairCode: string
    roomName: string
    classId: number
    teacherId?: number
  }) => request.post('/teacher/device/pair', data),

  // 获取本校所有班级 (用于认领大屏时选择)
  getAllSchoolClasses: (schoolId: number) => request.get(`/admin/classes?schoolId=${schoolId}`),

  // 8. 新学年跟随升学确认
  confirmFollowUpgrade: (teacherId: number, schoolId: number = 1) =>
    request.post(`/teacher/academic/confirm-follow?teacherId=${teacherId}&schoolId=${schoolId}`),

  // 9. 教师快捷短语管理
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
