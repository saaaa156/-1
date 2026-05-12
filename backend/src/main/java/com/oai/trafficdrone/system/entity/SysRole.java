package com.oai.trafficdrone.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 【文件10-2：SysRole.java — 系统角色实体类】
 *
 * 对应数据库表：sys_role（角色表）
 * RBAC 权限模型的核心表之一，定义系统中的角色。
 *
 * 本系统预设的三个角色：
 *   | id | code            | name       | remark           |
 *   |----|-----------------|------------|------------------|
 *   | 1  | ADMIN           | 系统管理员  | 拥有所有权限       |
 *   | 2  | TRAFFIC_POLICE  | 交警       | 事故处理与报告审批  |
 *   | 3  | DRONE_OPERATOR  | 无人机操作员 | 无人机飞行与取证   |
 *
 * 角色与用户的关系通过 sys_user_role 中间表关联（多对多）
 * 角色与权限的关系通过 sys_role_permission 中间表关联（多对多）
 */
@Data
@TableName("sys_role")
public class SysRole {

    /** 角色ID（主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色编码（唯一标识），如 ADMIN、TRAFFIC_POLICE、DRONE_OPERATOR */
    private String code;

    /** 角色名称（显示用），如 系统管理员、交警、无人机操作员 */
    private String name;

    /** 角色备注说明 */
    private String remark;
}
