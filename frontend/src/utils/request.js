/**
 * Axios 请求封装模块 — 统一管理所有 HTTP 请求的配置、拦截和错误处理
 *
 * 本文件是前端与后端通信的核心基础设施，所有 API 调用（api/*.js）都基于此模块。
 *
 * 【核心功能】
 * 1. 创建 Axios 实例，配置 baseURL 和超时时间
 * 2. 请求拦截器：自动在请求头中附加 JWT Token（Bearer 认证）
 * 3. 响应拦截器：统一处理后端返回的 {code, message, data} 格式
 *    - code === 200：成功，自动解包返回 data 部分
 *    - code !== 200：业务错误，弹出错误提示
 *    - HTTP 401：Token 过期/无效，自动清除登录状态并跳转登录页
 *
 * 【数据流】
 * 前端组件 → api/*.js → request.js → Axios → Vite代理 → 后端API
 *                                                          ↓
 * 前端组件 ← api/*.js ← request.js（解包res.data） ← Axios ← 后端响应{code,message,data}
 *
 * 【重要约定】
 * 响应拦截器中 return res.data，所以 api 层拿到的直接是业务数据，
 * 不需要再 .data.data 访问。例如：
 *   const tasks = await getTasks()  // tasks 直接就是任务列表数组
 */
import axios from 'axios'              // HTTP 请求库
import { ElMessage } from 'element-plus' // Element Plus 消息提示组件

// ==================== 创建 Axios 实例 ====================
// 不直接使用 axios 全局实例，而是创建独立实例，避免多个项目间配置冲突
const request = axios.create({
  // baseURL：所有请求的基础路径前缀
  // 优先读取环境变量 VITE_API_BASE_URL（生产环境可配置），默认为 '/api'
  // 开发环境下 '/api' 会被 vite.config.js 的 proxy 转发到 http://localhost:8080
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  // 请求超时时间：20秒（无人机数据回传可能较慢，设置较长超时）
  timeout: 20000,
})

// ==================== 请求拦截器 ====================
// 在每个请求发出前自动执行，用于附加认证信息
request.interceptors.request.use((config) => {
  // 从 sessionStorage 读取 JWT Token（当前会话有效，关闭浏览器后自动清除）
  const token = sessionStorage.getItem('token')
  if (token) {
    // 在请求头中添加 Authorization 字段，格式为 Bearer Token
    // 后端 JwtAuthenticationFilter 会解析此 Header 进行身份验证
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// ==================== 响应拦截器 ====================
// 在收到后端响应后自动执行，统一处理成功和错误情况
request.interceptors.response.use(
  // ---- 成功回调（HTTP 状态码 2xx） ----
  (response) => {
    // 如果响应类型是 blob（文件下载），直接返回原始数据，不走 JSON 解析
    if (response.config.responseType === 'blob') {
      return response.data
    }

    const res = response.data  // 后端返回的完整响应体：{code: 200, message: "...", data: {...}}

    // 检查业务状态码（后端 ApiResponse 中的 code 字段）
    if (res.code !== 200) {
      // 业务逻辑错误（如参数校验失败、权限不足等）
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }

    // 成功：直接返回 data 部分（解包），调用方无需再 .data 访问
    return res.data
  },

  // ---- 失败回调（HTTP 状态码非 2xx，如 401、403、500 等） ----
  (error) => {
    // 提取错误信息：优先使用后端返回的 message，其次使用 Axios 的错误信息
    const message = error?.response?.data?.message || error.message || '服务异常'

    // 特殊处理 401 未授权（Token 过期或无效）
    if (error?.response?.status === 401) {
      // 清除会话存储的登录信息
      sessionStorage.removeItem('token')
      sessionStorage.removeItem('userInfo')
      // 如果当前不在登录页，则强制跳转到登录页
      // 使用 location.href 而非 router.push，确保完全刷新页面状态
      if (location.pathname !== '/login') {
        location.href = '/login'
      }
    }

    // 弹出错误提示
    ElMessage.error(message)
    return Promise.reject(error)
  },
)

// 导出 Axios 实例，供 api/*.js 模块使用
export default request
