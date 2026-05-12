package com.oai.trafficdrone.modules.statistics.controller;

import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.modules.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 统计分析控制器 — 提供数据统计与可视化的 RESTful API
 *
 * 本控制器是前端统计分析页面（StatisticsView.vue）和工作台（DashboardView.vue）的数据来源。
 * 所有接口均为 GET 请求（只读），需要 stats:view 权限（管理员和交警拥有）。
 *
 * 【API 接口清单】
 * GET /api/statistics/overview          — 系统总览数据（任务数、无人机数、完成率等）
 * GET /api/statistics/trend             — 近30天事故趋势（折线图）
 * GET /api/statistics/types             — 事故类型分布（饼图）
 * GET /api/statistics/heatmap           — 事故热力图坐标数据
 * GET /api/statistics/hours             — 24小时时段分布（柱状图）
 * GET /api/statistics/areas             — 区域事故排行（横向柱状图）
 * GET /api/statistics/drone-performance — 无人机绩效数据（表格）
 *
 * 【权限控制】
 * 类级别 @PreAuthorize("hasAuthority('stats:view')") — 所有接口统一要求 stats:view 权限
 * 在 RBAC 权限模型中，ADMIN 和 TRAFFIC_POLICE 角色拥有此权限
 *
 * @author TrafficDrone
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('stats:view')")  // 类级别权限：所有统计接口需要 stats:view 权限
public class StatisticsController {

    /** 统计分析服务层 — 负责从各业务表聚合计算统计数据 */
    private final StatisticsService statisticsService;

    /**
     * 系统总览 — 返回所有核心统计指标
     * 【前端调用】stats.js -> getOverview() -> GET /api/statistics/overview
     * 【前端使用】DashboardView.vue 顶部4个统计卡片 + StatisticsView.vue 概览区
     */
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(statisticsService.overview());
    }

    /**
     * 事故趋势 — 近30天每日事故数量
     * 【前端调用】stats.js -> getTrend() -> GET /api/statistics/trend
     * 【前端使用】StatisticsView.vue ECharts折线图
     * 【返回格式】[{name: "2025-03-01", value: 5}, ...]
     */
    @GetMapping("/trend")
    public ApiResponse<List<Map<String, Object>>> trend() {
        return ApiResponse.ok(statisticsService.dailyTrend());
    }

    /**
     * 事故类型分布 — 各类型事故数量
     * 【前端调用】stats.js -> getTypeDistribution() -> GET /api/statistics/types
     * 【前端使用】StatisticsView.vue ECharts饼图
     * 【返回格式】[{name: "追尾碰撞", value: 12}, ...]
     */
    @GetMapping("/types")
    public ApiResponse<List<Map<String, Object>>> types() {
        return ApiResponse.ok(statisticsService.typeDistribution());
    }

    /**
     * 热力图数据 — 事故经纬度坐标及频次
     * 【前端调用】stats.js -> getHeatmapData() -> GET /api/statistics/heatmap
     * 【前端使用】StatisticsView.vue 高德地图热力图层
     * 【返回格式】[{lng: 116.397, lat: 39.908, count: 3}, ...]
     */
    @GetMapping("/heatmap")
    public ApiResponse<List<Map<String, Object>>> heatmap() {
        return ApiResponse.ok(statisticsService.heatmapData());
    }

    /**
     * 时段分布 — 24小时各时段事故数量
     * 【前端调用】stats.js -> getHourDistribution() -> GET /api/statistics/hours
     * 【前端使用】StatisticsView.vue ECharts柱状图
     * 【返回格式】[{name: 8, value: 15}, ...]（8点发生15起）
     */
    @GetMapping("/hours")
    public ApiResponse<List<Map<String, Object>>> hours() {
        return ApiResponse.ok(statisticsService.hourDistribution());
    }

    /**
     * 区域分布 — 事故高发区域TOP10
     * 【前端调用】stats.js -> getAreaDistribution() -> GET /api/statistics/areas
     * 【前端使用】StatisticsView.vue ECharts横向柱状图
     * 【返回格式】[{name: "朝阳区建国路", value: 8}, ...]
     */
    @GetMapping("/areas")
    public ApiResponse<List<Map<String, Object>>> areas() {
        return ApiResponse.ok(statisticsService.areaDistribution());
    }

    /**
     * 无人机绩效 — 每架无人机的运营数据
     * 【前端调用】stats.js -> getDronePerformance() -> GET /api/statistics/drone-performance
     * 【前端使用】StatisticsView.vue 绩效数据表格
     * 【返回格式】[{droneId, droneName, totalMissions, completionRate, ...}, ...]
     */
    @GetMapping("/drone-performance")
    public ApiResponse<List<Map<String, Object>>> dronePerformance() {
        return ApiResponse.ok(statisticsService.dronePerformance());
    }
}
