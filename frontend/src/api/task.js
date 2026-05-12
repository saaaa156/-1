/**
 * 事故任务相关 API — 任务的增删改查和无人机调度
 *
 * 【对应后端接口】TaskController.java
 * 【使用页面】TaskListView.vue（任务列表）、DashboardView.vue（快捷创建）
 *
 * 任务是整个系统的核心业务对象，串联了无人机调度、证据采集、报告生成的全流程。
 */
import request from '../utils/request'

/**
 * 获取所有事故任务列表
 * GET /api/tasks
 * @returns {Promise<Array>} 任务列表数组
 */
export const fetchTasksApi = () => request.get('/tasks')

/**
 * 创建新的事故任务
 * POST /api/tasks
 * @param {Object} data - 任务信息 { accidentType, location, longitude, latitude, accidentTime, description, ... }
 * @returns {Promise<Object>} 创建成功的任务对象
 */
export const createTaskApi = (data) => request.post('/tasks', data)

/**
 * 自动调度无人机 — 系统自动分配距离最近的空闲无人机
 * POST /api/tasks/{taskId}/dispatch-auto
 * @param {number} taskId - 任务ID
 * @returns {Promise<Object>} 调度结果（包含分配的无人机信息）
 */
export const dispatchAutoApi = (taskId) => request.post(`/tasks/${taskId}/dispatch-auto`)

/**
 * 手动指派无人机 — 操作员手动选择特定无人机执行任务
 * POST /api/tasks/{taskId}/assign/{droneId}
 * @param {number} taskId - 任务ID
 * @param {number} droneId - 无人机ID
 * @returns {Promise<Object>} 指派结果
 */
export const assignTaskApi = (taskId, droneId) => request.post(`/tasks/${taskId}/assign/${droneId}`)
