/**
 * 证据管理相关 API — 证据文件的查询、上传、下载与删除
 *
 * 对应后端接口：EvidenceController.java
 * 使用页面：EvidenceCenterView.vue（证据中心）
 */
import request from '../utils/request'

/**
 * 查询证据文件列表（可按任务ID筛选）
 * GET /api/evidences?taskId={taskId}
 * @param {number} taskId - 事故任务ID（可选，不传则查全部）
 * @returns {Promise<Array>} 证据文件列表
 */
export const fetchEvidencesApi = (taskId) => request.get('/evidences', { params: { taskId } })

/**
 * 上传证据文件（支持图片和视频）
 * POST /api/evidences/upload
 * @param {FormData} formData - 包含 file、taskId、longitude、latitude、takenAt 等字段
 * @param {Function} onProgress - 上传进度回调（可选）
 * @returns {Promise<Object>} 上传成功的证据文件信息
 */
export const uploadEvidenceApi = (formData, onProgress) => request.post('/evidences/upload', formData, {
  headers: { 'Content-Type': 'multipart/form-data' },
  timeout: 120000,
  onUploadProgress: onProgress,
})

/**
 * 下载证据文件
 * GET /api/evidences/{id}/download
 * @param {number} id - 证据文件ID
 * @returns {Promise<Blob>} 文件二进制数据
 */
export const downloadEvidenceApi = (id) => request.get(`/evidences/${id}/download`, {
  responseType: 'blob',
})

/**
 * 删除证据文件
 * DELETE /api/evidences/{id}
 * @param {number} id - 证据文件ID
 * @returns {Promise<void>}
 */
export const deleteEvidenceApi = (id) => request.delete(`/evidences/${id}`)
