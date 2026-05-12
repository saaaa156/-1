package com.oai.trafficdrone.modules.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.report.entity.ReportApproval;

/**
 * 报告审批记录 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 report_approval 表的标准 CRUD 操作。
 *
 * 【使用场景】
 * - ReportService.approve()：审批时插入审批记录
 * - ReportService.detail()：查询报告详情时获取审批历史
 * - ReportController.approvals()：单独查询某报告的审批记录列表
 *
 * @author TrafficDrone
 */
public interface ReportApprovalMapper extends BaseMapper<ReportApproval> {
}
