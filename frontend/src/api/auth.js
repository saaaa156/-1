/**
 * 认证相关 API — 登录、注册、获取当前用户信息
 *
 * 【对应后端接口】AuthController.java
 * 【使用页面】LoginView.vue（登录/注册）、AdminLayout.vue（获取用户信息）
 *
 * 所有函数返回 Promise，resolve 的值已经被 request.js 响应拦截器解包，
 * 直接就是后端 ApiResponse 中的 data 部分。
 */
import request from '../utils/request'

/**
 * 用户登录
 * POST /api/auth/login
 * @param {Object} data - { username: string, password: string }
 * @returns {Promise<{token: string, userInfo: Object}>} 登录成功返回 Token 和用户信息
 */
export const loginApi = (data) => request.post('/auth/login', data)

/**
 * 获取当前登录用户信息
 * GET /api/auth/me
 * @returns {Promise<Object>} 当前用户信息（id, username, realName, roleName, permissions）
 */
export const meApi = () => request.get('/auth/me')

/**
 * 用户注册
 * POST /api/auth/register
 * @param {Object} data - { username: string, password: string, realName: string }
 * @returns {Promise<Object>} 注册成功返回用户信息
 */
export const registerApi = (data) => request.post('/auth/register', data)
