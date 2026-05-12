package com.oai.trafficdrone.modules.statistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import com.oai.trafficdrone.modules.drone.mapper.DroneInfoMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneMissionMapper;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;
import com.oai.trafficdrone.modules.evidence.mapper.EvidenceFileMapper;
import com.oai.trafficdrone.modules.report.entity.AccidentReport;
import com.oai.trafficdrone.modules.report.mapper.AccidentReportMapper;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.mapper.AccidentTaskMapper;
import com.oai.trafficdrone.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计分析服务 — 为前端统计分析页面（StatisticsView.vue）和工作台（DashboardView.vue）提供数据支撑
 *
 * 本服务是整个系统的"数据大脑"，负责从各业务模块的数据库表中聚合计算统计指标。
 * 不涉及任何写操作，所有方法均为只读查询。
 *
 * 【提供的统计维度】
 * 1. overview()          — 系统总览：各模块核心计数 + 任务完成率 + 平均响应时间
 * 2. dailyTrend()        — 每日事故趋势：近30天每天的事故数量折线图数据
 * 3. typeDistribution()  — 事故类型分布：追尾/侧碰/翻车等各类型占比饼图数据
 * 4. heatmapData()       — 热力图数据：事故经纬度坐标，用于高德地图热力图渲染
 * 5. hourDistribution()  — 时段分布：24小时各时段事故数量柱状图数据
 * 6. areaDistribution()  — 区域分布：各行政区/路段事故数量排行
 * 7. dronePerformance()  — 无人机绩效：每架无人机的任务数、完成率、飞行时长、证据数
 *
 * 【数据来源】
 * - AccidentTask（事故任务表）→ 任务计数、趋势、类型、热力图、时段、区域
 * - DroneInfo（无人机信息表）→ 无人机计数、状态
 * - DroneMission（飞行任务表）→ 任务完成率、响应时间、飞行时长
 * - EvidenceFile（证据文件表）→ 证据计数
 * - AccidentReport（事故报告表）→ 报告计数
 * - SysUser（系统用户表）→ 用户计数
 *
 * @author TrafficDrone
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    // ==================== 注入各模块的 Mapper ====================
    /** 事故任务Mapper — 提供任务计数和自定义SQL统计查询 */
    private final AccidentTaskMapper accidentTaskMapper;
    /** 无人机信息Mapper — 查询无人机数量和状态 */
    private final DroneInfoMapper droneInfoMapper;
    /** 飞行任务Mapper — 查询任务完成情况和响应时间 */
    private final DroneMissionMapper droneMissionMapper;
    /** 证据文件Mapper — 统计证据数量 */
    private final EvidenceFileMapper evidenceFileMapper;
    /** 事故报告Mapper — 统计报告数量和审批状态 */
    private final AccidentReportMapper accidentReportMapper;
    /** 系统用户Mapper — 统计用户数量 */
    private final SysUserMapper sysUserMapper;

    /**
     * 系统总览统计 — 聚合所有核心指标
     *
     * 【前端调用】stats.js -> getOverview() -> GET /api/statistics/overview
     * 【前端使用】DashboardView.vue 顶部统计卡片 + StatisticsView.vue 概览区域
     *
     * 返回的 Map 包含以下字段：
     * - taskCount:             总任务数
     * - completedTaskCount:    已完成任务数
     * - inProgressTaskCount:   进行中任务数
     * - newTaskCount:          新建任务数
     * - droneCount:            无人机总数
     * - idleDroneCount:        空闲无人机数
     * - evidenceCount:         证据文件总数
     * - userCount:             系统用户总数
     * - missionCount:          飞行任务总数
     * - completedMissionCount: 已完成飞行任务数
     * - missionCompletionRate: 任务完成率（百分比，保留1位小数）
     * - reportCount:           报告总数
     * - approvedReportCount:   已审批通过报告数
     * - avgResponseTime:       平均响应时间（秒，取整）
     * - avgMissionDuration:    平均任务时长（分钟，保留1位小数）
     *
     * @return 包含所有统计指标的 Map
     */
    public Map<String, Object> overview() {
        // ---- 1. 事故任务统计 ----
        long taskCount = accidentTaskMapper.selectCount(null);                          // 全部任务
        long completedTaskCount = accidentTaskMapper.selectCount(
                new LambdaQueryWrapper<AccidentTask>().eq(AccidentTask::getStatus, "COMPLETED"));  // 已完成
        long inProgressTaskCount = accidentTaskMapper.selectCount(
                new LambdaQueryWrapper<AccidentTask>().eq(AccidentTask::getStatus, "IN_PROGRESS")); // 进行中
        long newTaskCount = accidentTaskMapper.selectCount(
                new LambdaQueryWrapper<AccidentTask>().eq(AccidentTask::getStatus, "NEW"));         // 新建

        // ---- 2. 无人机统计 ----
        long droneCount = droneInfoMapper.selectCount(null);                            // 全部无人机
        long idleDroneCount = droneInfoMapper.selectCount(
                new LambdaQueryWrapper<DroneInfo>().eq(DroneInfo::getStatus, "IDLE"));   // 空闲无人机

        // ---- 3. 证据 & 用户统计 ----
        long evidenceCount = evidenceFileMapper.selectCount(null);                      // 证据文件总数
        long userCount = sysUserMapper.selectCount(null);                               // 系统用户总数

        // ---- 4. 飞行任务统计 ----
        long missionCount = droneMissionMapper.selectCount(null);                       // 全部飞行任务
        long completedMissionCount = droneMissionMapper.selectCount(
                new LambdaQueryWrapper<DroneMission>().eq(DroneMission::getStatus, "COMPLETED")); // 已完成飞行任务

        // ---- 5. 报告统计 ----
        long reportCount = accidentReportMapper.selectCount(null);                      // 全部报告
        long approvedReportCount = accidentReportMapper.selectCount(
                new LambdaQueryWrapper<AccidentReport>().eq(AccidentReport::getStatus, "APPROVED")); // 已审批

        // ---- 6. 计算任务完成率（百分比） ----
        // 公式：completedMissionCount / missionCount * 100，保留1位小数
        BigDecimal missionCompletionRate = missionCount == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(completedMissionCount * 100.0 / missionCount).setScale(1, RoundingMode.HALF_UP);

        // ---- 7. 计算平均响应时间（秒） ----
        // responseSeconds 字段记录了从任务创建到无人机起飞的时间差
        // 只统计已完成且有响应时间记录的任务
        List<DroneMission> completedMissions = droneMissionMapper.selectList(
                new LambdaQueryWrapper<DroneMission>()
                        .eq(DroneMission::getStatus, "COMPLETED")
                        .isNotNull(DroneMission::getResponseSeconds));
        double avgResponseTime = completedMissions.stream()
                .mapToInt(DroneMission::getResponseSeconds)
                .average().orElse(0);   // 如果没有数据则返回0

        // ---- 8. 计算平均任务时长（分钟） ----
        // 通过 takeoffAt（起飞时间）和 finishedAt（完成时间）计算时长
        double avgMissionDuration = completedMissions.stream()
                .filter(m -> m.getTakeoffAt() != null && m.getFinishedAt() != null)  // 过滤掉时间为空的记录
                .mapToLong(m -> Duration.between(m.getTakeoffAt(), m.getFinishedAt()).toMinutes())
                .average().orElse(0);

        // ---- 9. 组装返回结果 ----
        Map<String, Object> result = new HashMap<>();
        result.put("taskCount", taskCount);
        result.put("completedTaskCount", completedTaskCount);
        result.put("inProgressTaskCount", inProgressTaskCount);
        result.put("newTaskCount", newTaskCount);
        result.put("droneCount", droneCount);
        result.put("idleDroneCount", idleDroneCount);
        result.put("evidenceCount", evidenceCount);
        result.put("userCount", userCount);
        result.put("missionCount", missionCount);
        result.put("completedMissionCount", completedMissionCount);
        result.put("missionCompletionRate", missionCompletionRate);
        result.put("reportCount", reportCount);
        result.put("approvedReportCount", approvedReportCount);
        result.put("avgResponseTime", BigDecimal.valueOf(avgResponseTime).setScale(0, RoundingMode.HALF_UP));
        result.put("avgMissionDuration", BigDecimal.valueOf(avgMissionDuration).setScale(1, RoundingMode.HALF_UP));
        return result;
    }

    /**
     * 每日事故趋势 — 近30天每天的事故数量
     *
     * 【前端调用】stats.js -> getTrend() -> GET /api/statistics/trend
     * 【前端使用】StatisticsView.vue 折线图（X轴=日期，Y轴=事故数）
     *
     * 由 AccidentTaskMapper.selectDailyTrend() 自定义SQL实现：
     * SELECT DATE(accident_time) AS name, COUNT(*) AS value
     * FROM accident_task
     * WHERE accident_time >= DATE_SUB(NOW(), INTERVAL 30 DAY)
     * GROUP BY DATE(accident_time)
     * ORDER BY name
     *
     * @return 列表，每项包含 {name: "2025-03-01", value: 5}
     */
    public List<Map<String, Object>> dailyTrend() {
        return accidentTaskMapper.selectDailyTrend();
    }

    /**
     * 事故类型分布 — 各事故类型的数量占比
     *
     * 【前端调用】stats.js -> getTypeDistribution() -> GET /api/statistics/types
     * 【前端使用】StatisticsView.vue 饼图（追尾碰撞、侧面碰撞、翻车等）
     *
     * 由 AccidentTaskMapper.selectTypeDistribution() 自定义SQL实现：
     * SELECT accident_type AS name, COUNT(*) AS value
     * FROM accident_task
     * GROUP BY accident_type
     *
     * @return 列表，每项包含 {name: "追尾碰撞", value: 12}
     */
    public List<Map<String, Object>> typeDistribution() {
        return accidentTaskMapper.selectTypeDistribution();
    }

    /**
     * 热力图数据 — 事故发生的经纬度坐标
     *
     * 【前端调用】stats.js -> getHeatmapData() -> GET /api/statistics/heatmap
     * 【前端使用】StatisticsView.vue 高德地图热力图层
     *
     * 由 AccidentTaskMapper.selectHeatmapData() 自定义SQL实现：
     * SELECT longitude AS lng, latitude AS lat, COUNT(*) AS count
     * FROM accident_task
     * WHERE longitude IS NOT NULL AND latitude IS NOT NULL
     * GROUP BY longitude, latitude
     *
     * @return 列表，每项包含 {lng: 116.397, lat: 39.908, count: 3}
     */
    public List<Map<String, Object>> heatmapData() {
        return accidentTaskMapper.selectHeatmapData();
    }

    /**
     * 时段分布 — 24小时各时段的事故数量
     *
     * 【前端调用】stats.js -> getHourDistribution() -> GET /api/statistics/hours
     * 【前端使用】StatisticsView.vue 柱状图（X轴=0~23时，Y轴=事故数）
     *
     * 由 AccidentTaskMapper.selectHourDistribution() 自定义SQL实现：
     * SELECT HOUR(accident_time) AS name, COUNT(*) AS value
     * FROM accident_task
     * GROUP BY HOUR(accident_time)
     * ORDER BY name
     *
     * @return 列表，每项包含 {name: 8, value: 15}（表示8点发生15起事故）
     */
    public List<Map<String, Object>> hourDistribution() {
        return accidentTaskMapper.selectHourDistribution();
    }

    /**
     * 区域分布 — 各区域/路段的事故数量排行
     *
     * 【前端调用】stats.js -> getAreaDistribution() -> GET /api/statistics/areas
     * 【前端使用】StatisticsView.vue 横向柱状图（区域排名）
     *
     * 由 AccidentTaskMapper.selectAreaDistribution() 自定义SQL实现：
     * SELECT location AS name, COUNT(*) AS value
     * FROM accident_task
     * GROUP BY location
     * ORDER BY value DESC
     * LIMIT 10
     *
     * @return 列表，每项包含 {name: "朝阳区建国路", value: 8}
     */
    public List<Map<String, Object>> areaDistribution() {
        return accidentTaskMapper.selectAreaDistribution();
    }

    /**
     * 无人机绩效统计 — 每架无人机的详细运营数据
     *
     * 【前端调用】stats.js -> getDronePerformance() -> GET /api/statistics/drone-performance
     * 【前端使用】StatisticsView.vue 无人机绩效表格
     *
     * 对每架无人机计算以下指标：
     * - droneId / droneName / droneCode / model / status / batteryLevel — 基本信息
     * - totalMissions      — 总任务数（包含所有状态）
     * - completedMissions   — 已完成任务数
     * - completionRate      — 完成率（百分比，保留1位小数）
     * - totalFlightMinutes  — 总飞行时长（分钟）
     * - avgFlightMinutes    — 平均飞行时长（分钟，保留1位小数）
     * - totalEvidences      — 采集证据总数
     *
     * 【实现思路】
     * 1. 查询所有无人机列表
     * 2. 对每架无人机，查询其所有飞行任务（DroneMission）
     * 3. 筛选已完成任务，计算飞行时长
     * 4. 通过任务ID关联查询证据数量
     * 5. 组装结果返回
     *
     * @return 无人机绩效列表
     */
    public List<Map<String, Object>> dronePerformance() {
        // 1. 查询所有无人机
        List<DroneInfo> drones = droneInfoMapper.selectList(null);
        List<Map<String, Object>> result = new ArrayList<>();

        for (DroneInfo drone : drones) {
            // 2. 查询该无人机的所有飞行任务
            List<DroneMission> allMissions = droneMissionMapper.selectList(
                    new LambdaQueryWrapper<DroneMission>().eq(DroneMission::getDroneId, drone.getId()));
            long totalMissions = allMissions.size();

            // 3. 筛选已完成的任务
            List<DroneMission> completed = allMissions.stream()
                    .filter(m -> "COMPLETED".equals(m.getStatus()))
                    .collect(Collectors.toList());
            long completedMissions = completed.size();

            // 4. 计算总飞行时长（分钟）— 通过起飞时间和完成时间的差值累加
            long totalFlightMinutes = completed.stream()
                    .filter(m -> m.getTakeoffAt() != null && m.getFinishedAt() != null)
                    .mapToLong(m -> Duration.between(m.getTakeoffAt(), m.getFinishedAt()).toMinutes())
                    .sum();

            // 5. 计算平均飞行时长（分钟）
            double avgFlightMinutes = completed.stream()
                    .filter(m -> m.getTakeoffAt() != null && m.getFinishedAt() != null)
                    .mapToLong(m -> Duration.between(m.getTakeoffAt(), m.getFinishedAt()).toMinutes())
                    .average().orElse(0);

            // 6. 统计该无人机关联的所有证据数量
            //    通过飞行任务ID（missionId）关联 evidence_file 表
            List<Long> missionIds = allMissions.stream().map(DroneMission::getId).collect(Collectors.toList());
            long totalEvidences = 0;
            if (!missionIds.isEmpty()) {
                totalEvidences = evidenceFileMapper.selectCount(
                        new LambdaQueryWrapper<EvidenceFile>().in(EvidenceFile::getMissionId, missionIds));
            }

            // 7. 组装单架无人机的绩效数据
            Map<String, Object> item = new HashMap<>();
            item.put("droneId", drone.getId());
            item.put("droneName", drone.getName());
            item.put("droneCode", drone.getDroneCode());
            item.put("model", drone.getModel());
            item.put("status", drone.getStatus());
            item.put("batteryLevel", drone.getBatteryLevel());
            item.put("totalMissions", totalMissions);
            item.put("completedMissions", completedMissions);
            item.put("completionRate", totalMissions == 0 ? 0
                    : BigDecimal.valueOf(completedMissions * 100.0 / totalMissions).setScale(1, RoundingMode.HALF_UP));
            item.put("totalFlightMinutes", totalFlightMinutes);
            item.put("avgFlightMinutes", BigDecimal.valueOf(avgFlightMinutes).setScale(1, RoundingMode.HALF_UP));
            item.put("totalEvidences", totalEvidences);
            result.add(item);
        }
        return result;
    }
}