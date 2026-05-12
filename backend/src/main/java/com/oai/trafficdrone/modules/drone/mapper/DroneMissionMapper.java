package com.oai.trafficdrone.modules.drone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import org.apache.ibatis.annotations.Select;

/**
 * 无人机飞行任务 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 drone_mission 表的标准 CRUD 操作。
 * 同时定义了一个自定义统计查询方法。
 *
 * 【使用场景】
 * - DroneService.updateMissionByCommand()：根据无人机ID查询最新任务并更新状态
 * - DroneController.missions()：查询某架无人机的所有飞行任务历史
 * - AccidentTaskService.autoDispatch()/manualAssign()：创建新的飞行任务记录
 * - StatisticsService：统计已完成任务数量、计算完成率
 *
 * @author TrafficDrone
 */
public interface DroneMissionMapper extends BaseMapper<DroneMission> {

    /**
     * 查询已完成的飞行任务总数
     *
     * 使用 @Select 注解直接编写SQL，无需XML映射文件。
     * 统计 drone_mission 表中 status='COMPLETED' 的记录数。
     *
     * 【调用方】StatisticsService.dronePerformance()
     * 用于计算"任务完成率" = 已完成数 / 总任务数 * 100%
     * 该指标反映了无人机任务执行的成功率，是系统运维的重要KPI
     *
     * @return 已完成的飞行任务数量
     */
    @Select("select count(*) from drone_mission where status = 'COMPLETED'")
    Long selectCompletedCount();
}
