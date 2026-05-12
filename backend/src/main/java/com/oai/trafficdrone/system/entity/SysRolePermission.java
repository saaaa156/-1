package com.oai.trafficdrone.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 【文件10-5：SysRolePermission.java — 角色-权限关联实体（中间表）】
 *
 * 对应数据库表：sys_role_permission
 * 这是 RBAC 模型中角色与权限的多对多关联表。
 *
 * 关系示意：
 *   sys_role (角色表)  ←——  sys_role_permission (本表)  ——→  sys_permission (权限表)
 *
 * 例如：
 *   | id | roleId | permissionId |  含义
 *   |----|--------|--------------|------------------------------------------
 *   | 1  | 2      | 1            |  角色2（交警）拥有权限1（task:create 创建任务）
 *   | 2  | 2      | 5            |  角色2（交警）拥有权限5（report:approve 审批报告）
 *   | 3  | 3      | 3            |  角色3（操作员）拥有权限3（drone:control 控制无人机）
 *
 * 完整的权限查询链路：
 *   用户登录 → 查 sys_user_role 获取角色 → 查 sys_role_permission 获取权限
 *   → 将角色编码（ROLE_xxx）和权限编码（task:create等）合并为 authorities
 *   → 放入 LoginUser 对象 → Spring Security 据此判断访问权限
 */
@Data
@TableName("sys_role_permission")
public class SysRolePermission {

    /** 关联记录ID（主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色ID，关联 sys_role.id */
    private Long roleId;

    /** 权限ID，关联 sys_permission.id */
    private Long permissionId;
}
