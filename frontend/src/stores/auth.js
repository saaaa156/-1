/**
 * 认证状态管理 Store — 使用 Pinia 管理用户登录状态
 *
 * 本文件是前端认证体系的核心，负责管理 JWT Token 和用户信息的存储与读取。
 *
 * 【Pinia 简介】
 * Pinia 是 Vue 3 官方推荐的状态管理库（替代 Vuex），支持 Composition API，
 * 提供 state（数据）、getters（计算属性）、actions（方法）三个核心概念。
 *
 * 【数据持久化策略】
 * Token 和用户信息同时存储在两个地方：
 * 1. Pinia store（内存）— 供 Vue 组件响应式访问
 * 2. localStorage（浏览器本地存储）— 页面刷新后数据不丢失
 * 初始化时从 localStorage 恢复数据，确保刷新页面后仍保持登录状态。
 *
 * 【使用场景】
 * - LoginView.vue：登录成功后调用 setAuth() 保存 Token 和用户信息
 * - AdminLayout.vue：读取 userInfo 显示用户名和角色
 * - request.js：读取 token 附加到请求头（注意：request.js 直接读 localStorage）
 * - 退出登录：调用 clearAuth() 清除所有认证数据
 *
 * 【用户信息结构（userInfo）】
 * {
 *   id: 1,                    // 用户ID
 *   username: "admin",        // 用户名
 *   realName: "系统管理员",    // 真实姓名
 *   roleName: "ADMIN",        // 角色标识（ADMIN / TRAFFIC_POLICE / DRONE_OPERATOR）
 *   permissions: [...]        // 权限列表（如 task:view, drone:control 等）
 * }
 */
import { defineStore } from 'pinia'  // Pinia 的 store 定义函数

/**
 * 定义认证 Store
 * 第一个参数 'auth' 是 store 的唯一标识（ID），在 Vue DevTools 中可看到
 */
export const useAuthStore = defineStore('auth', {
  // ==================== State：响应式数据 ====================
  // 使用 sessionStorage 替代 localStorage，关闭浏览器/标签页后登录状态自动失效
  state: () => ({
    // JWT Token — 从 sessionStorage 恢复，若无则为空字符串
    token: sessionStorage.getItem('token') || '',

    // 用户信息对象 — 从 sessionStorage 恢复（JSON 字符串 → 对象）
    userInfo: JSON.parse(sessionStorage.getItem('userInfo') || '{}'),
  }),

  // ==================== Getters：计算属性 ====================
  getters: {
    // 判断用户是否已登录 — 通过 Token 是否存在来判断
    // 使用：if (authStore.isLogin) { ... }
    isLogin: (state) => !!state.token,
  },

  // ==================== Actions：方法 ====================
  actions: {
    /**
     * 保存认证信息 — 登录成功后调用
     *
     * 同时更新 Pinia store（内存）和 localStorage（持久化），
     * 确保组件能响应式获取数据，且页面刷新后数据不丢失。
     *
     * @param {string} token - JWT Token 字符串
     * @param {Object} userInfo - 用户信息对象（id, username, realName, roleName, permissions）
     */
    setAuth(token, userInfo) {
      // 更新 Pinia store（触发 Vue 组件响应式更新）
      this.token = token
      this.userInfo = userInfo || {}
      // 持久化到 sessionStorage（当前会话有效，关闭浏览器后自动清除）
      sessionStorage.setItem('token', token)
      sessionStorage.setItem('userInfo', JSON.stringify(userInfo || {}))
    },

    /**
     * 清除认证信息 — 退出登录时调用
     *
     * 同时清空 Pinia store 和 localStorage，
     * 清除后 isLogin getter 返回 false，路由守卫会将用户重定向到登录页。
     */
    clearAuth() {
      // 清空 Pinia store
      this.token = ''
      this.userInfo = {}
      // 清空 sessionStorage
      sessionStorage.removeItem('token')
      sessionStorage.removeItem('userInfo')
    },
  },
})
