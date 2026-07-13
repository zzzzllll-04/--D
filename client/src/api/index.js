/**
 * Axios API封装层
 * 统一管理所有后端接口请求，包含请求拦截和响应处理
 */
import axios from 'axios'

// 创建axios实例，配置基础URL和超时时间
const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

// 请求拦截器：为管理后台请求自动附加 token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('admin_token')
  // adminApi 使用相对路径 /admin/xxx，拼接 baseURL 后完整路径为 /api/admin/xxx
  const fullPath = config.baseURL + config.url
  if (token && (config.url.startsWith('/admin') || fullPath.includes('/api/admin'))) {
    config.headers['X-Admin-Token'] = token
  }
  return config
})

// 响应拦截器：401 时自动清除 token 并跳转登录页
api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401 && window.location.pathname.startsWith('/admin')) {
      localStorage.removeItem('admin_token')
      window.location.href = '/admin/login'
    }
    console.error('API请求异常:', error.message)
    return Promise.reject(error)
  }
)

// ========== 游客侧API ==========

/** 聊天对话相关API */
export const chatApi = {
  /** 发送文本消息 */
  send: (data) => api.post('/chat', data),
  /** 发送语音消息 */
  sendVoice: (formData) => api.post('/chat/voice', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }),
  /** 文本转语音 */
  tts: (data) => api.post('/tts', data),
}

/** 景点查询API */
export const spotApi = {
  /** 获取景点列表 */
  list: (params) => api.get('/spots', { params }),
  /** 获取景点详情 */
  detail: (id) => api.get(`/spots/${id}`),
  /** 获取景点区域 */
  areas: () => api.get('/spots/areas'),
  /** 获取景点分类 */
  categories: () => api.get('/spots/categories'),
}

/** 常见问答API */
export const qaApi = {
  /** 获取问答列表 */
  list: (params) => api.get('/qa', { params }),
  /** 获取问答分类 */
  categories: () => api.get('/qa/categories'),
}

/** 公开API（无需认证） */
export const publicApi = {
  /** 获取当前激活的数字人模型配置 */
  activeAvatar: () => api.get('/public/avatar'),
}

// ========== 管理后台API ==========

/** 数据大屏API */
export const adminApi = {
  /** 获取大屏数据 */
  dashboard: () => api.get('/admin/dashboard'),
  /** 生成分析报告 */
  report: (params) => api.get('/admin/report', { params }),
}

/** 数字人形象管理API */
export const avatarApi = {
  /** 获取形象列表 */
  list: () => api.get('/admin/avatar'),
  /** 获取当前激活形象 */
  active: () => api.get('/admin/avatar/active'),
  /** 创建形象 */
  create: (data) => api.post('/admin/avatar', data),
  /** 更新形象 */
  update: (id, data) => api.put(`/admin/avatar/${id}`, data),
  /** 上传形象文件 */
  upload: (formData) => api.post('/admin/avatar/upload', formData),
}

/** 知识库管理API */
export const knowledgeApi = {
  /** 获取文档列表 */
  list: (params) => api.get('/admin/knowledge', { params }),
  /** 获取文档详情 */
  detail: (id) => api.get(`/admin/knowledge/${id}`),
  /** 上传文档 */
  upload: (formData) => api.post('/admin/knowledge/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }),
  /** 更新文档 */
  update: (id, data) => api.put(`/admin/knowledge/${id}`, data),
  /** 删除文档 */
  delete: (id) => api.delete(`/admin/knowledge/${id}`),
  /** 获取分类 */
  categories: () => api.get('/admin/knowledge/categories'),
  /** 获取问答列表 */
  qaList: () => api.get('/admin/knowledge/qa'),
  /** 新增问答 */
  qaCreate: (data) => api.post('/admin/knowledge/qa', data),
  /** 更新问答 */
  qaUpdate: (id, data) => api.put(`/admin/knowledge/qa/${id}`, data),
  /** 删除问答 */
  qaDelete: (id) => api.delete(`/admin/knowledge/qa/${id}`),
}

/** 通用上传API */
export const uploadApi = {
  /** 上传文件 */
  upload: (formData, type = 'general') => {
    const fd = new FormData()
    for (const key of formData.keys()) {
      fd.append(key, formData.get(key))
    }
    return api.post(`/upload?type=${type}`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
}

/** 管理后台认证 */
export const adminAuthApi = {
  login: (secretKey) => api.post('/admin/auth/login', { secretKey }),
  logout: () => api.post('/admin/auth/logout'),
  changePassword: (newPassword) => api.post('/admin/auth/change-password', { newPassword }),
  verify: () => api.get('/admin/dashboard'),     // 有拦截器，验证 token
}

export default api
