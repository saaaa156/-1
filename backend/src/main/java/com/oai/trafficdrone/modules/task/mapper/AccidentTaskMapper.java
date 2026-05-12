package com.oai.trafficdrone.modules.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 【文件16-2：AccidentTaskMapper.java — 事故任务数据访问接口】
 *
 * 除了继承 BaseMapper 的通用 CRUD 外，还定义了5个统计查询方法，
 * 供 StatisticsService 调用，用于数据统计与可视化。
 *
 * 所有统计查询都返回 List<Map<String, Object>>，
 * 每个 Map 包含 name（分类名）和 value（数量）两个字段，
 * 这样前端 ECharts 图表可以直接使用。
 */
public interface AccidentTaskMapper extends BaseMapper<AccidentTask> {

    /**
     * 查询近7天每日事故数量趋势
     * 返回：[{name: "2026-03-22", value: 3}, {name: "2026-03-23", value: 5}, ...]
     * 用于前端折线图展示
     */
    @Select("""
            select date_format(created_at, '%Y-%m-%d') as name, count(*) as value
            from accident_task
            where created_at >= date_sub(curdate(), interval 6 day)
            group by date_format(created_at, '%Y-%m-%d')
            order by name
            """)
    List<Map<String, Object>> selectDailyTrend();

    /**
     * 查询事故类型分布
     * 返回：[{name: "追尾", value: 8}, {name: "刮擦", value: 5}, ...]
     * 用于前端饼图展示
     */
    @Select("""
            select accident_type as name, count(*) as value
            from accident_task
            group by accident_type
            order by value desc
            """)
    List<Map<String, Object>> selectTypeDistribution();

    /**
     * 查询事故热力图数据（所有事故的经纬度坐标）
     * 返回：[{longitude: 121.5015, latitude: 31.2354, value: 1}, ...]
     * 用于前端高德地图热力图展示
     */
    @Select("""
            select longitude, latitude, 1 as value
            from accident_task
            where longitude is not null and latitude is not null
            """)
    List<Map<String, Object>> selectHeatmapData();

    /**
     * 查询事故时段分布（按小时统计）
     * 返回：[{name: 8, value: 5}, {name: 9, value: 3}, ...]
     * 用于前端柱状图展示，分析事故高发时段
     */
    @Select("""
            select hour(accident_time) as name, count(*) as value
            from accident_task
            where accident_time is not null
            group by hour(accident_time)
            order by name
            """)
    List<Map<String, Object>> selectHourDistribution();

    /**
     * 查询事故区域分布（按区名统计）
     * 使用 substring_index 截取"区"字前面的部分作为区域名
     * 返回：[{name: "浦东新", value: 4}, {name: "黄浦", value: 2}, ...]
     * 用于前端柱状图展示，分析事故高发区域
     */
    @Select("""
            select substring_index(location_name, '区', 1) as name, count(*) as value
            from accident_task
            where location_name is not null and location_name like '%区%'
            group by substring_index(location_name, '区', 1)
            order by value desc
            """)
    List<Map<String, Object>> selectAreaDistribution();
}
