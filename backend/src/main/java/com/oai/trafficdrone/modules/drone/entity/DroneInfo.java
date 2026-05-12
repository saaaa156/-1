package com.oai.trafficdrone.modules.drone.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 无人机基本信息实体类
 *
 * 对应数据库表 drone_info，存储系统中所有注册无人机的基础信息。
 * 每架无人机有唯一编号(droneCode)和序列号(serialNo)，绑定一名操作员(operatorId)。
 *
 * 【设计思路】
 * - 无人机是本系统的核心硬件资源，所有飞行任务都需要分配一架可用的无人机
 * - status 字段记录无人机当前状态，用于任务调度时判断是否可用
 * - longitude/latitude 记录无人机最后已知位置，用于"就近调度"算法
 * - batteryLevel 电量信息用于调度优先级排序（优先选择电量充足的无人机）
 * - streamUrl 存储实时图传地址，前端可通过该URL查看无人机实时画面
 *
 * 【状态流转】
 * IDLE（空闲）→ FLYING（飞行中）→ HOVERING（悬停）→ ORBITING（环绕拍摄）→ RETURNING（返航中）→ IDLE
 * 其中 IDLE 表示无人机可被分配新任务，其他状态表示正在执行任务
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("drone_info")  // MyBatis-Plus注解：指定该实体类映射到数据库的 drone_info 表
public class DroneInfo {

    /**
     * 主键ID，数据库自增
     * MyBatis-Plus的@TableId注解指定主键生成策略为AUTO（数据库自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 无人机编号，如 "UAV-001"
     * 系统内部唯一标识，用于界面展示和日志记录
     * 格式约定：UAV-XXX（XXX为三位数字序号）
     */
    private String droneCode;

    /**
     * 无人机名称/别名，如 "天眼一号"
     * 方便操作员快速识别，支持自定义命名
     */
    private String name;

    /**
     * 无人机型号，如 "DJI Mavic 3 Enterprise"
     * 记录硬件型号信息，不同型号可能有不同的飞行参数和能力
     */
    private String model;

    /**
     * 无人机序列号（硬件唯一标识）
     * 由厂商出厂时分配，全球唯一，用于与真实无人机设备对应
     * 在对接大疆等厂商SDK时，通过序列号识别具体设备
     */
    private String serialNo;

    /**
     * 绑定的操作员用户ID
     * 关联 sys_user 表的主键，表示哪位操作员负责操控该无人机
     * 一架无人机同一时间只能绑定一名操作员
     */
    private Long operatorId;

    /**
     * 无人机当前状态
     * 可选值：IDLE（空闲）、FLYING（飞行中）、HOVERING（悬停）、
     *         ORBITING（环绕拍摄中）、RETURNING（返航中）、OFFLINE（离线）、MAINTENANCE（维护中）
     * 任务调度时只会选择 status='IDLE' 的无人机
     */
    private String status;

    /**
     * 当前电量百分比（0-100）
     * 由无人机心跳上报或指令执行后更新
     * 自动调度算法中，电量越高的无人机优先级越高
     * 当电量低于安全阈值时，系统应提示操作员返航
     */
    private Integer batteryLevel;

    /**
     * 无人机当前经度（WGS84坐标系）
     * 用于在高德地图上标注无人机位置
     * 自动调度算法通过经纬度计算与事故点的距离
     */
    private Double longitude;

    /**
     * 无人机当前纬度（WGS84坐标系）
     * 与longitude配合使用，定位无人机在地图上的精确位置
     */
    private Double latitude;

    /**
     * 实时视频流地址（RTMP/RTSP/HLS等协议）
     * 前端无人机控制台页面通过该URL播放实时图传画面
     * 在模拟模式下可为空或使用测试流地址
     */
    private String streamUrl;

    /**
     * 最后一次心跳时间
     * 无人机定期向系统上报心跳，用于判断无人机是否在线
     * 如果超过一定时间（如60秒）未收到心跳，系统可将状态标记为OFFLINE
     */
    private LocalDateTime lastHeartbeatAt;

    /**
     * 无人机注册/创建时间
     * 记录该无人机信息首次录入系统的时间
     */
    private LocalDateTime createdAt;
}
