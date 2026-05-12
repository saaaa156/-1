package com.oai.trafficdrone.modules.task.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【文件16-1：AccidentTask.java — 事故任务实体类】
 *
 * 对应数据库表：accident_task（事故任务表）
 * 这是整个系统的核心业务表，记录每一起交通事故的取证任务。
 *
 * 任务生命周期（状态流转）：
 *   NEW（新建）→ DISPATCHED（已调度无人机）→ IN_PROGRESS（取证中）→ COMPLETED（已完成）
 *
 * 调度方式：
 *   AUTO — 系统自动选择距离最近、电量最高的空闲无人机
 *   MANUAL — 操作员手动指定无人机
 *   PENDING — 尚未调度
 *
 * 与其他表的关系：
 *   - reporter_id → sys_user.id（报案交警）
 *   - assigned_drone_id → drone_info.id（分配的无人机）
 *   - 一个任务可以有多个飞行任务（drone_mission）
 *   - 一个任务可以有多个证据文件（evidence_file）
 *   - 一个任务对应一个事故报告（accident_report）
 */
@Data
@TableName("accident_task")
public class AccidentTask {

    /** 任务ID（主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务编号（唯一），格式：AC + 时间戳，如 AC1700000000000 */
    private String taskNo;

    /** 报案人ID（交警），关联 sys_user.id */
    private Long reporterId;

    /** 事故发生时间 */
    private LocalDateTime accidentTime;

    /** 涉事车牌号码，如 沪A12345 */
    private String licensePlate;

    /** 事故类型：追尾、刮擦、侧翻、多车事故 */
    private String accidentType;

    /** 事故地点名称，如 浦东新区世纪大道与陆家嘴环路交叉口 */
    private String locationName;

    /** 事故地点经度（WGS84坐标系） */
    private Double longitude;

    /** 事故地点纬度（WGS84坐标系） */
    private Double latitude;

    /** 任务状态：NEW/DISPATCHED/IN_PROGRESS/COMPLETED */
    private String status;

    /** 调度方式：AUTO（自动）/MANUAL（手动）/PENDING（待调度） */
    private String dispatchMode;

    /** 分配的无人机ID，关联 drone_info.id */
    private Long assignedDroneId;

    /** 事故描述（详细情况说明） */
    private String description;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
