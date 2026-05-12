package com.oai.trafficdrone.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.system.entity.SysUser;

/**
 * 【文件11-1：SysUserMapper.java — 用户表数据访问接口】
 *
 * 继承 MyBatis-Plus 的 BaseMapper<SysUser>，自动获得以下 CRUD 方法（无需写 SQL）：
 *   - insert(entity)          插入一条记录
 *   - deleteById(id)          根据ID删除
 *   - updateById(entity)      根据ID更新
 *   - selectById(id)          根据ID查询
 *   - selectList(wrapper)     条件查询列表
 *   - selectPage(page, wrapper) 分页查询
 *   - selectCount(wrapper)    统计数量
 *   - selectOne(wrapper)      查询单条记录
 *
 * 使用示例（在 Service 中）：
 *   sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
 *       .eq(SysUser::getUsername, "admin"));
 *
 * 注意：这个接口不需要写实现类，MyBatis-Plus 会在运行时自动生成代理实现
 * 前提是启动类上有 @MapperScan 注解扫描到这个包
 */
public interface SysUserMapper extends BaseMapper<SysUser> {
}
