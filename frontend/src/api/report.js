/**
 * 报告管理相关 API — 报告的查询、生成、编辑、提交和审批
 *
 * 对应后端接口：ReportController.java
 * 使用页面：ReportCenterView.vue（报告中心）
 *
 * 报告生命周期：DRAFT(草稿) -> SUBMITTED(已提交) -> APPROVED(通过)/REJECTED(驳回)
 */
import request from '../utils/request'

/** 获取所有报告列表 GET /api/reports */
export const fetchReportsApi = () => request.get('/reports')

/** 获取报告详情（含任务、证据、审批历史） GET /api/reports/{reportId} */
export const fetchReportDetailApi = (reportId) => request.get(`/reports/${reportId}`)

/** 获取报告审批记录 GET /api/reports/{reportId}/approvals */
export const fetchReportApprovalsApi = (reportId) => request.get(`/reports/${reportId}/approvals`)

/** 自动生成报告 POST /api/reports/generate/{taskId} */
export const generateReportApi = (taskId) => request.post(`/reports/generate/${taskId}`)

/** 编辑报告内容 PUT /api/reports/{reportId} */
export const updateReportApi = (reportId, data) => request.put(`/reports/${reportId}`, data)

/** 提交报告审核 POST /api/reports/{reportId}/submit */
export const submitReportApi = (reportId) => request.post(`/reports/${reportId}/submit`)

/** 审批报告（通过或驳回） POST /api/reports/{reportId}/approve */
export const approveReportApi = (reportId, data) => request.post(`/reports/${reportId}/approve`, data)
