package com.oai.trafficdrone.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 【文件10-3：SysPermission.java — 系统权限实体类】
 *
 * 对应数据库表：sys_permission（权限表）
 * RBAC 权限模型中最细粒度的控制单元，定义了每个 API 接口的访问权限。
 *
 * 权限设计思路：
 *   每个权限对应一个具体的 API 操作，例如：
 *   | code          | name       | httpMethod | apiPath          |
 *   |---------------|------------|------------|------------------|
 *   | task:create   | 创建任务   | POST       | /api/tasks       |
 *   | task:view     | 查看任务   | GET        | /api/tasks/**    |
 *   | drone:control | 控制无人机 | POST       | /api/drones/**   |
 *   | report:approve| 审批报告   | PUT        | /api/reports/**  |
 *
 * 在 Controller 方法上使用 @PreAuthorize("hasAuthority('task:create')") 来控制访问
 * Spring Security 会检查当前用户的 authorities 中是否包含该权限编码
 */
@Data
@TableName("sys_permission")
public class SysPermission {

    /** 权限ID（主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限编码（唯一标识），如 task:create、drone:control、report:approve */
    private String code;

    /** 权限名称（显示用），如 创建任务、控制无人机、审批报告 */
    private String name;

    /** HTTP 方法，如 GET、POST、PUT、DELETE */
    private String httpMethod;

    /** API 路径，如 /api/tasks、/api/drones/** */
    private String apiPath;
}
