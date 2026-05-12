package com.oai.trafficdrone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.system.entity.SysUserRole;

/**
 * 【文件11-4：SysUserRoleMapper.java — 用户-角色关联表数据访问接口】
 *
 * 对应 sys_user_role 中间表，继承 BaseMapper 获得通用 CRUD。
 *
 * 主要使用场景：
 *   - 给用户分配角色：insert(new SysUserRole(userId, roleId))
 *   - 查询用户的角色：selectList(wrapper.eq("user_id", userId))
 *   - 删除用户的角色：delete(wrapper.eq("user_id", userId))
 *   - DemoDataInitializer 中初始化用户角色关联数据
 */
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
}
