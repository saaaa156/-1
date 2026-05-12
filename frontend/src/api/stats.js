/**
 * 统计分析相关 API — 系统总览、趋势、分布、热力图、无人机绩效
 *
 * 对应后端接口：StatisticsController.java
 * 使用页面：StatisticsView.vue（统计分析）、DashboardView.vue（工作台概览）
 *
 * 所有接口均为 GET 请求（只读），需要 stats:view 权限。
 */
import request from '../utils/request'

/** 系统总览数据（任务数、无人机数、完成率等） GET /api/statistics/overview */
export const fetchOverviewApi = () => request.get('/statistics/overview')

/** 近30天事故趋势（折线图数据） GET /api/statistics/trend */
export const fetchTrendApi = () => request.get('/statistics/trend')

/** 事故类型分布（饼图数据） GET /api/statistics/types */
export const fetchTypesApi = () => request.get('/statistics/types')

/** 事故热力图坐标数据 GET /api/statistics/heatmap */
export const fetchHeatmapApi = () => request.get('/statistics/heatmap')

/** 24小时时段分布（柱状图数据） GET /api/statistics/hours */
export const fetchHoursApi = () => request.get('/statistics/hours')

/** 区域事故排行（横向柱状图数据） GET /api/statistics/areas */
export const fetchAreasApi = () => request.get('/statistics/areas')

/** 无人机绩效数据（表格数据） GET /api/statistics/drone-performance */
export const fetchDronePerformanceApi = () => request.get('/statistics/drone-performance')
