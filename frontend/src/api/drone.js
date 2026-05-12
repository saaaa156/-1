/**
 * 无人机相关 API — 无人机列表、状态监控、遥测数据、任务记录、指令下发
 *
 * 【对应后端接口】DroneController.java
 * 【使用页面】DroneConsoleView.vue（无人机控制台）、TaskListView.vue（调度时选择无人机）
 *
 * 无人机控制台是本系统的核心特色功能，操作员可通过 Web 端实时监控和远程控制无人机。
 */
import request from '../utils/request'

/**
 * 获取所有无人机列表
 * GET /api/drones
 * @returns {Promise<Array>} 无人机列表（包含 id, name, droneCode, model, status, batteryLevel 等）
 */
export const fetchDronesApi = () => request.get('/drones')

/**
 * 获取指定无人机的实时状态（优先从 Redis 缓存读取）
 * GET /api/drones/{droneId}/status
 * @param {number} droneId - 无人机ID
 * @returns {Promise<Object>} 无人机状态信息（status, batteryLevel, longitude, latitude 等）
 */
export const fetchDroneStatusApi = (droneId) => request.get(`/drones/${droneId}/status`)

/**
 * 获取指定无人机的遥测数据历史记录
 * GET /api/drones/{droneId}/telemetry
 * @param {number} droneId - 无人机ID
 * @returns {Promise<Array>} 遥测数据列表（altitude, speed, heading, batteryLevel, gpsLng, gpsLat 等）
 */
export const fetchDroneTelemetryApi = (droneId) => request.get(`/drones/${droneId}/telemetry`)

/**
 * 获取指定无人机的飞行任务记录
 * GET /api/drones/{droneId}/missions
 * @param {number} droneId - 无人机ID
 * @returns {Promise<Array>} 飞行任务列表（包含任务状态、起飞时间、完成时间等）
 */
export const fetchDroneMissionsApi = (droneId) => request.get(`/drones/${droneId}/missions`)

/**
 * 向无人机下发控制指令
 * POST /api/drones/{droneId}/command
 * @param {number} droneId - 无人机ID
 * @param {string} command - 指令名称（TAKEOFF=起飞, HOVER=悬停, ORBIT=环绕拍摄, RTH=返航, LAND=降落）
 * @returns {Promise<Object>} 指令执行结果
 */
export const sendDroneCommandApi = (droneId, command) => request.post(`/drones/${droneId}/command`, { command })
