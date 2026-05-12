package com.oai.trafficdrone.modules.drone.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 无人机遥测数据实体类
 *
 * 对应数据库表 drone_telemetry，存储无人机飞行过程中实时上报的遥测数据。
 * 每次执行指令后，系统会自动记录一条遥测数据，形成飞行轨迹和状态时间线。
 *
 * 【设计思路】
 * 遥测数据是无人机飞行的"黑匣子"，完整记录了飞行过程中的关键参数：
 * - 位置信息（经纬度）：用于绘制飞行轨迹
 * - 飞行参数（高度、速度）：用于飞行安全监控
 * - 电量信息：用于预警低电量风险
 * - 飞行状态：与 DroneInfo.status 对应，记录每个时刻的状态
 *
 * 【数据来源】
 * 在真实场景中，遥测数据由无人机通过SDK定期上报（如每秒一次）。
 * 在本系统的模拟模式下，每次执行指令时由 DroneService.insertTelemetry() 生成一条记录。
 *
 * 【前端展示】
 * 前端无人机控制台页面通过 GET /api/drones/{droneId}/telemetry 接口
 * 获取最近50条遥测数据，展示在表格和图表中，实现飞行状态的可视化监控。
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("drone_telemetry")  // MyBatis-Plus注解：映射到数据库的 drone_telemetry 表
public class DroneTelemetry {

    /**
     * 主键ID，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 无人机ID
     * 外键关联 drone_info 表的主键
     * 标识这条遥测数据属于哪架无人机
     */
    private Long droneId;

    /**
     * 飞行任务ID
     * 外键关联 drone_mission 表的主键
     * 标识这条遥测数据产生于哪次飞行任务
     * 可为null（如无人机待机时的心跳数据不关联任务）
     */
    private Long missionId;

    /**
     * 当前电量百分比（0-100）
     * 实时反映无人机的剩余电量
     * 前端可据此显示电量进度条，低于20%时显示警告
     */
    private Integer batteryLevel;

    /**
     * 飞行高度（米）
     * 无人机相对于起飞点的高度
     * 在模拟模式下默认为32.0米
     * 实际场景中由无人机气压计/GPS测量
     */
    private Double altitude;

    /**
     * 飞行速度（米/秒）
     * 无人机当前的水平飞行速度
     * 在模拟模式下默认为8.5m/s
     * 用于前端实时显示和飞行安全监控
     */
    private Double speed;

    /**
     * 当前经度（WGS84坐标系）
     * 无人机实时位置的经度坐标
     * 用于在地图上绘制实时位置和飞行轨迹
     */
    private Double longitude;

    /**
     * 当前纬度（WGS84坐标系）
     * 无人机实时位置的纬度坐标
     * 与longitude配合在高德地图上标注位置
     */
    private Double latitude;

    /**
     * 飞行状态
     * 与 DroneInfo.status 对应，记录采集该遥测数据时无人机的状态
     * 可选值：IDLE、FLYING、HOVERING、ORBITING、RETURNING等
     * 通过时间序列的状态变化可以还原完整的飞行过程
     */
    private String flightStatus;

    /**
     * 数据采集时间
     * 该条遥测数据的采集/上报时间戳
     * 用于按时间排序展示遥测数据，构建飞行时间线
     */
    private LocalDateTime collectedAt;
}
