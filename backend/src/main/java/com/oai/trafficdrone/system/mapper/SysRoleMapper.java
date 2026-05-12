package com.oai.trafficdrone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.system.entity.SysRole;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 【文件11-2：SysRoleMapper.java — 角色表数据访问接口】
 *
 * 除了继承 BaseMapper 的通用 CRUD 方法外，还自定义了一个查询方法。
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 根据用户ID查询该用户拥有的所有角色编码
     *
     * SQL 执行逻辑：
     *   1. 从 sys_user_role 表中找到该用户关联的所有 role_id
     *   2. 再从 sys_role 表中查出对应的 code（角色编码）
     *   3. 使用 DISTINCT 去重（防止重复分配同一角色）
     *
     * 返回示例：["ADMIN"] 或 ["TRAFFIC_POLICE"] 或 ["DRONE_OPERATOR"]
     *
     * 使用场景：用户登录时，查询角色编码，加上 "ROLE_" 前缀后作为 GrantedAuthority
     *   例如：ADMIN → ROLE_ADMIN，用于 @PreAuthorize("hasRole('ADMIN')") 判断
     *
     * @param userId 用户ID
     * @return 角色编码列表
     */
    @Select("""
            select distinct r.code
            from sys_role r
            join sys_user_role ur on r.id = ur.role_id
            where ur.user_id = #{userId}
            """)
    List<String> selectRoleCodesByUserId(Long userId);
}
