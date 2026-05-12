package com.oai.trafficdrone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.system.entity.SysPermission;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 【文件11-3：SysPermissionMapper.java — 权限表数据访问接口】
 *
 * 除了继承 BaseMapper 的通用 CRUD 方法外，还自定义了一个多表联查方法。
 */
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 根据用户ID查询该用户拥有的所有权限编码
     *
     * SQL 执行逻辑（三表联查）：
     *   1. sys_user_role 表：根据 user_id 找到用户的所有 role_id
     *   2. sys_role_permission 表：根据 role_id 找到角色关联的所有 permission_id
     *   3. sys_permission 表：根据 permission_id 找到权限的 code
     *
     * 查询链路：用户 → 用户角色关联 → 角色权限关联 → 权限
     *
     * 返回示例：["task:create", "task:view", "drone:control", "evidence:upload"]
     *
     * 使用场景：用户登录时，查询所有权限编码，作为 GrantedAuthority
     *   用于 @PreAuthorize("hasAuthority('task:create')") 判断
     *
     * @param userId 用户ID
     * @return 权限编码列表
     */
    @Select("""
            select distinct p.code
            from sys_permission p
            join sys_role_permission rp on p.id = rp.permission_id
            join sys_user_role ur on rp.role_id = ur.role_id
            where ur.user_id = #{userId}
            """)
    List<String> selectPermissionCodesByUserId(Long userId);
}
