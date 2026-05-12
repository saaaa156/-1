package com.oai.trafficdrone.modules.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.report.entity.AccidentReport;

/**
 * 事故报告 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 accident_report 表的标准 CRUD 操作。
 *
 * 【使用场景】
 * - ReportService.generate()：生成报告（insert 或 updateById）
 * - ReportService.list()：查询报告列表
 * - ReportService.update()：更新报告内容
 * - ReportService.submit()：提交报告审核
 * - ReportService.approve()：审批报告
 *
 * @author TrafficDrone
 */
public interface AccidentReportMapper extends BaseMapper<AccidentReport> {
}
