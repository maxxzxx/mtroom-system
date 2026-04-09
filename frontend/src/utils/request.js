import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 10000
})

request.interceptors.request.use(
  config => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 0) {
      // 拉黑错误由业务层处理，不在这里显示
      if (res.code !== 40302) {
        ElMessage.error(res.message || '请求失败')
      }
      const requestUrl = response.config?.url || ''
      const isAuthLoginRequest = requestUrl.includes('/auth/login')
      const isOnLoginPage = window.location.pathname === '/login'
      if (res.code === 40101 && !isAuthLoginRequest && !isOnLoginPage) {
        const userStore = useUserStore()
        userStore.logout()
        window.location.href = '/login'
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res.data
  },
  error => {
    const requestUrl = error.config?.url || ''
    const isAuthLoginRequest = requestUrl.includes('/auth/login')
    const isOnLoginPage = window.location.pathname === '/login'
    if (!(isAuthLoginRequest && isOnLoginPage)) {
      ElMessage.error(error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
