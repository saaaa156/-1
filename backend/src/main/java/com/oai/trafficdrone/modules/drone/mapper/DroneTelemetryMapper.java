package com.oai.trafficdrone.modules.drone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.drone.entity.DroneTelemetry;

/**
 * 无人机遥测数据 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 drone_telemetry 表的标准 CRUD 操作。
 *
 * 【使用场景】
 * - DroneService.insertTelemetry()：每次执行指令后插入一条遥测记录
 * - DroneController.telemetry()：查询某架无人机最近50条遥测数据
 *   使用 LambdaQueryWrapper 按 droneId 过滤，按 id 倒序排列，limit 50
 * - StatisticsService：可用于统计飞行数据（如总飞行时长、平均速度等）
 *
 * 【数据量说明】
 * 遥测数据是系统中增长最快的表，每次指令执行都会产生一条记录。
 * 在生产环境中，可能需要考虑数据归档或分表策略。
 * 当前查询限制为最近50条，避免大数据量查询影响性能。
 *
 * @author TrafficDrone
 */
public interface DroneTelemetryMapper extends BaseMapper<DroneTelemetry> {
    // 继承BaseMapper即可，无需额外定义方法
    // 所有查询通过 LambdaQueryWrapper 在 Service/Controller 层动态构建
}
