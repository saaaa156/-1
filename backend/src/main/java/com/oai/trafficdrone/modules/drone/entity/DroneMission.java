package com.oai.trafficdrone.modules.drone.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 无人机飞行任务（Mission）实体类
 *
 * 对应数据库表 drone_mission，记录每次无人机执行飞行任务的详细信息。
 * 一个事故任务(AccidentTask)被分配无人机后，会自动创建一条 DroneMission 记录。
 *
 * 【与 AccidentTask 的关系】
 * AccidentTask 是业务层面的"事故处置任务"，DroneMission 是技术层面的"飞行执行任务"。
 * 一个 AccidentTask 对应一个 DroneMission（1:1关系），通过 taskId 关联。
 * AccidentTask 关注的是"哪里发生了事故、什么类型"，
 * DroneMission 关注的是"无人机怎么飞、飞了多久、执行了什么指令"。
 *
 * 【状态流转】
 * PENDING（待执行）→ IN_PROGRESS（执行中）→ COMPLETED（已完成）
 * 当操作员下发 TAKEOFF/HOVER/ORBIT 指令时，状态变为 IN_PROGRESS
 * 当操作员下发 RETURN_HOME/LAND 指令时，状态变为 COMPLETED
 *
 * 【数据流向】
 * 1. AccidentTaskService.autoDispatch() 或 manualAssign() 创建 DroneMission
 * 2. DroneService.sendCommand() 中的 updateMissionByCommand() 更新 Mission 状态
 * 3. StatisticsService 统计任务完成率、平均响应时间等指标
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("drone_mission")  // MyBatis-Plus注解：映射到数据库的 drone_mission 表
public class DroneMission {

    /**
     * 主键ID，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的事故任务ID
     * 外键关联 accident_task 表的主键
     * 通过该字段可以查询某个事故任务对应的飞行任务详情
     */
    private Long taskId;

    /**
     * 执行任务的无人机ID
     * 外键关联 drone_info 表的主键
     * 由自动调度算法或手动指派确定
     */
    private Long droneId;

    /**
     * 执行任务的操作员ID
     * 外键关联 sys_user 表的主键
     * 通常是无人机绑定的操作员，也可以是手动指定的操作员
     */
    private Long operatorId;

    /**
     * 任务类型
     * 可选值：EVIDENCE_COLLECTION（证据采集）、SCENE_SURVEY（现场勘查）、MONITORING（监控）
     * 不同任务类型可能对应不同的飞行模式和拍摄策略
     */
    private String missionType;

    /**
     * 飞行路线JSON数据
     * 存储无人机的预设飞行路径，格式为JSON数组
     * 示例：[{"lng":116.40,"lat":39.90,"alt":50},{"lng":116.41,"lat":39.91,"alt":50}]
     * 前端地图组件可解析该数据绘制飞行路径
     */
    private String routeJson;

    /**
     * 执行指令JSON数据
     * 记录本次任务中下发的所有指令序列
     * 示例：["TAKEOFF","HOVER","ORBIT","RETURN_HOME"]
     * 用于任务回溯和审计
     */
    private String commandJson;

    /**
     * 任务状态
     * 可选值：PENDING（待执行）、IN_PROGRESS（执行中）、COMPLETED（已完成）、FAILED（失败）
     * 与 AccidentTask 的状态联动更新
     */
    private String status;

    /**
     * 响应时间（秒）
     * 从任务创建到无人机起飞的时间间隔
     * 用于统计分析中的"平均响应时间"指标
     * 该值越小说明系统调度效率越高
     */
    private Integer responseSeconds;

    /**
     * 无人机起飞时间
     * 操作员下发第一个飞行指令（如TAKEOFF）时记录
     * 用于计算飞行时长 = finishedAt - takeoffAt
     */
    private LocalDateTime takeoffAt;

    /**
     * 任务完成时间
     * 操作员下发 RETURN_HOME 或 LAND 指令时记录
     * 与 takeoffAt 配合计算本次飞行的总时长
     */
    private LocalDateTime finishedAt;

    /**
     * 任务创建时间
     * 即 DroneMission 记录插入数据库的时间
     * 与 takeoffAt 的差值即为 responseSeconds（响应时间）
     */
    private LocalDateTime createdAt;
}
