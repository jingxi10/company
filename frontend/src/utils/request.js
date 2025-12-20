import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建 axios 实例
const service = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器
service.interceptors.request.use(
  config => {
    // 可以在这里添加 token 等认证信息
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  response => {
    // 如果是 blob 响应（文件下载），直接返回 response
    if (response.config.responseType === 'blob') {
      return response
    }
    
    const res = response.data
    
    // 根据实际后端返回的数据结构调整
    if (res.code !== 200 && res.code !== undefined) {
      ElMessage({
        message: res.message || '请求失败',
        type: 'error',
        duration: 3000
      })
      return Promise.reject(new Error(res.message || '请求失败'))
    } else {
      return res
    }
  },
  error => {
    // 404错误不在这里统一处理，由具体业务代码处理
    if (error.response && error.response.status === 404) {
      // 404错误不显示全局错误提示，由调用方处理
      return Promise.reject(error)
    }
    
    console.error('响应错误:', error)
    ElMessage({
      message: error.message || '网络错误',
      type: 'error',
      duration: 3000
    })
    return Promise.reject(error)
  }
)

export default service

