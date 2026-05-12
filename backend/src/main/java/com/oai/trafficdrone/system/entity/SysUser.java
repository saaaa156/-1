package com.oai.trafficdrone.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【文件10-1：SysUser.java — 系统用户实体类】
 *
 * 对应数据库表：sys_user（用户表）
 * 这是 RBAC 权限模型的核心表之一，存储所有系统用户的基本信息。
 *
 * RBAC 权限模型中的关系：
 *   SysUser（用户） —— 多对多 ——> SysRole（角色） —— 多对多 ——> SysPermission（权限）
 *   中间表：sys_user_role、sys_role_permission
 *
 * 本系统的三种角色：
 *   - ADMIN（管理员）：拥有所有权限，可管理用户、查看所有数据
 *   - TRAFFIC_POLICE（交警）：可创建事故任务、审核报告、查看证据
 *   - DRONE_OPERATOR（无人机操作员）：可操控无人机、执行飞行任务、上传证据
 *
 * @Data — Lombok 注解，自动生成 getter/setter/toString/equals/hashCode
 * @TableName("sys_user") — MyBatis-Plus 注解，指定对应的数据库表名
 */
@Data
@TableName("sys_user")
public class SysUser {

    /**
     * 用户ID（主键，自增）
     * @TableId(type = IdType.AUTO) — 主键策略为数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户名（登录账号），唯一，如 admin、police01、operator01 */
    private String username;

    /** 密码（BCrypt 加密后的哈希值），不会存储明文密码 */
    private String password;

    /** 真实姓名，如 张三、李四 */
    private String realName;

    /** 手机号码 */
    private String phone;

    /** 账号状态：1=启用，0=禁用（禁用后无法登录） */
    private Integer status;

    /** 所属部门名称，如 交通管理局、无人机中队 */
    private String deptName;

    /** 创建时间（注册时间） */
    private LocalDateTime createdAt;

    /** 更新时间（最后修改时间） */
    private LocalDateTime updatedAt;
}
