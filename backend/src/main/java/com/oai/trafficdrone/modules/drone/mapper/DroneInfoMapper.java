package com.oai.trafficdrone.modules.drone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;

/**
 * 无人机信息 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 drone_info 表的标准 CRUD 操作：
 * - selectById(id)：根据ID查询单架无人机信息
 * - selectList(wrapper)：条件查询无人机列表（如按状态筛选空闲无人机）
 * - insert(entity)：新增无人机记录
 * - updateById(entity)：更新无人机信息（如状态、电量、位置等）
 * - deleteById(id)：删除无人机记录
 *
 * 【使用场景】
 * - DroneService.list()：查询所有无人机列表
 * - DroneService.getDrone()：根据ID获取单架无人机
 * - DroneService.sendCommand()：执行指令后更新无人机状态和电量
 * - AccidentTaskService.autoDispatch()：查询所有空闲无人机，计算最近距离
 * - DemoDataInitializer：初始化演示无人机数据
 *
 * 本接口无需自定义SQL，BaseMapper提供的方法已满足所有业务需求。
 * MyBatis-Plus会在启动时通过@MapperScan自动扫描并创建代理实现类。
 *
 * @author TrafficDrone
 */
public interface DroneInfoMapper extends BaseMapper<DroneInfo> {
    // 继承BaseMapper即可，无需额外定义方法
    // BaseMapper<DroneInfo> 泛型参数指定了操作的实体类型为 DroneInfo
    // MyBatis-Plus 会根据 DroneInfo 上的 @TableName("drone_info") 注解确定操作的数据库表
}
