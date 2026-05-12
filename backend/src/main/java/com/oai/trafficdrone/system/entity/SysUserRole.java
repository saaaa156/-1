package com.oai.trafficdrone.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 【文件10-4：SysUserRole.java — 用户-角色关联实体（中间表）】
 *
 * 对应数据库表：sys_user_role
 * 这是 RBAC 模型中用户与角色的多对多关联表。
 *
 * 关系示意：
 *   sys_user (用户表)  ←——  sys_user_role (本表)  ——→  sys_role (角色表)
 *
 * 例如：
 *   | id | userId | roleId |  含义
 *   |----|--------|--------|---------------------------
 *   | 1  | 1      | 1      |  用户1（admin）拥有角色1（ADMIN）
 *   | 2  | 2      | 2      |  用户2（police01）拥有角色2（TRAFFIC_POLICE）
 *   | 3  | 3      | 3      |  用户3（operator01）拥有角色3（DRONE_OPERATOR）
 *
 * 一个用户可以拥有多个角色，一个角色也可以分配给多个用户
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {

    /** 关联记录ID（主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID，关联 sys_user.id */
    private Long userId;

    /** 角色ID，关联 sys_role.id */
    private Long roleId;
}
