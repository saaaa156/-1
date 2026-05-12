package com.oai.trafficdrone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.system.entity.SysRolePermission;

/**
 * 【文件11-5：SysRolePermissionMapper.java — 角色-权限关联表数据访问接口】
 *
 * 对应 sys_role_permission 中间表，继承 BaseMapper 获得通用 CRUD。
 *
 * 主要使用场景：
 *   - 给角色分配权限：insert(new SysRolePermission(roleId, permissionId))
 *   - 查询角色的权限：selectList(wrapper.eq("role_id", roleId))
 *   - 删除角色的权限：delete(wrapper.eq("role_id", roleId))
 *   - DemoDataInitializer 中初始化角色权限关联数据
 *
 * 注意：实际查询用户权限时，通常直接使用 SysPermissionMapper.selectPermissionCodesByUserId()
 * 进行三表联查，而不是分步查询，这样效率更高
 */
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {
}
