/**
 * 用户管理相关 API — 用户的增删改查、状态切换、密码重置
 *
 * 对应后端接口：UserController.java
 * 使用页面：UserManageView.vue（用户管理）
 *
 * 仅管理员（ADMIN）角色可访问这些接口（后端 @PreAuthorize 控制）。
 */
import request from '../utils/request'

/** 获取所有用户列表 GET /api/users */
export const fetchUsersApi = () => request.get('/users')

/** 创建新用户 POST /api/users */
export const createUserApi = (data) => request.post('/users', data)

/** 更新用户信息 PUT /api/users/{userId} */
export const updateUserApi = (userId, data) => request.put(`/users/${userId}`, data)

/** 切换用户启用/禁用状态 PUT /api/users/{userId}/status */
export const toggleUserStatusApi = (userId) => request.put(`/users/${userId}/status`)

/** 重置用户密码（重置为默认密码） POST /api/users/{userId}/reset-password */
export const resetPasswordApi = (userId) => request.post(`/users/${userId}/reset-password`)
