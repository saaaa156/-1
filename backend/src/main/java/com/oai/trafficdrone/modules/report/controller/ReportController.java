package com.oai.trafficdrone.modules.report.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.modules.report.dto.ApproveReportRequest;
import com.oai.trafficdrone.modules.report.dto.UpdateReportRequest;
import com.oai.trafficdrone.modules.report.entity.AccidentReport;
import com.oai.trafficdrone.modules.report.entity.ReportApproval;
import com.oai.trafficdrone.modules.report.mapper.ReportApprovalMapper;
import com.oai.trafficdrone.modules.report.service.ReportService;
import com.oai.trafficdrone.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 报告管理控制器 — 提供事故报告全生命周期管理的 RESTful API
 *
 * 本控制器是前端报告中心页面（ReportCenterView.vue）的后端接口。
 * 提供报告的列表查询、详情查看、自动生成、在线编辑、提交审核和审批功能。
 *
 * 【API 接口清单】
 * GET  /api/reports                       — 查询报告列表
 * GET  /api/reports/{reportId}            — 查询报告详情（含任务、证据、审批历史）
 * GET  /api/reports/{reportId}/approvals  — 查询审批记录
 * POST /api/reports/generate/{taskId}     — 自动生成报告（需 report:edit 权限）
 * PUT  /api/reports/{reportId}            — 编辑报告内容（需 report:edit 权限）
 * POST /api/reports/{reportId}/submit     — 提交审核（需 report:edit 权限）
 * POST /api/reports/{reportId}/approve    — 审批报告（需 report:approve 权限）
 *
 * 【权限说明】
 * - report:edit：交警和管理员拥有，可生成、编辑、提交报告
 * - report:approve：交警拥有（审批上级），可通过或驳回报告
 *
 * @author TrafficDrone
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    /** 报告服务层 */
    private final ReportService reportService;
    /** 审批记录Mapper（简单查询直接在Controller层） */
    private final ReportApprovalMapper reportApprovalMapper;

    /**
     * 查询所有报告列表
     * 【前端调用】report.js -> getReports() -> GET /api/reports
     */
    @GetMapping
    public ApiResponse<List<AccidentReport>> list() {
        return ApiResponse.ok(reportService.list());
    }

    /**
     * 查询报告详情（聚合数据：报告+任务+证据+审批历史）
     * 【前端调用】report.js -> getReportDetail(id) -> GET /api/reports/{reportId}
     */
    @GetMapping("/{reportId}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long reportId) {
        return ApiResponse.ok(reportService.detail(reportId));
    }

    /**
     * 查询报告的审批记录列表
     * 【前端调用】report.js -> getReportApprovals(id) -> GET /api/reports/{reportId}/approvals
     */
    @GetMapping("/{reportId}/approvals")
    public ApiResponse<List<ReportApproval>> approvals(@PathVariable Long reportId) {
        return ApiResponse.ok(reportApprovalMapper.selectList(
                new LambdaQueryWrapper<ReportApproval>()
                        .eq(ReportApproval::getReportId, reportId)
                        .orderByAsc(ReportApproval::getId)));
    }

    /**
     * 自动生成事故报告
     * SecurityUtils.getCurrentUserId() 获取当前登录用户ID作为提交人
     * 【前端调用】report.js -> generateReport(taskId) -> POST /api/reports/generate/{taskId}
     */
    @PostMapping("/generate/{taskId}")
    @PreAuthorize("hasAuthority('report:edit')")
    public ApiResponse<AccidentReport> generate(@PathVariable Long taskId) {
        return ApiResponse.ok("生成成功", reportService.generate(taskId, SecurityUtils.getCurrentUserId()));
    }

    /**
     * 编辑报告内容
     * 【前端调用】report.js -> updateReport(id, data) -> PUT /api/reports/{reportId}
     */
    @PutMapping("/{reportId}")
    @PreAuthorize("hasAuthority('report:edit')")
    public ApiResponse<AccidentReport> update(@PathVariable Long reportId,
                                              @RequestBody @Validated UpdateReportRequest request) {
        return ApiResponse.ok("保存成功", reportService.update(reportId, request));
    }

    /**
     * 提交报告审核
     * 【前端调用】report.js -> submitReport(id) -> POST /api/reports/{reportId}/submit
     */
    @PostMapping("/{reportId}/submit")
    @PreAuthorize("hasAuthority('report:edit')")
    public ApiResponse<AccidentReport> submit(@PathVariable Long reportId) {
        return ApiResponse.ok("提交成功", reportService.submit(reportId, SecurityUtils.getCurrentUserId()));
    }

    /**
     * 审批报告（通过或驳回）
     * 需要 report:approve 权限，仅交警（审批角色）可操作
     * 【前端调用】report.js -> approveReport(id, data) -> POST /api/reports/{reportId}/approve
     */
    @PostMapping("/{reportId}/approve")
    @PreAuthorize("hasAuthority('report:approve')")
    public ApiResponse<AccidentReport> approve(@PathVariable Long reportId,
                                               @RequestBody @Validated ApproveReportRequest request) {
        return ApiResponse.ok("审批完成", reportService.approve(reportId, request, SecurityUtils.getCurrentUserId()));
    }
}
