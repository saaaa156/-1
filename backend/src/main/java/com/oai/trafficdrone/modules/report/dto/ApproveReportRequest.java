package com.oai.trafficdrone.modules.report.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 审批报告请求 DTO
 *
 * 用于接收审批人对报告的审批操作数据。
 * 审批人在报告详情页点击"通过"或"驳回"按钮后，
 * 通过 POST /api/reports/{reportId}/approve 提交审批结果。
 *
 * 【权限要求】
 * 只有拥有 report:approve 权限的用户（交警角色）才能执行审批操作。
 *
 * @author TrafficDrone
 */
@Data   // Lombok注解：自动生成getter/setter
public class ApproveReportRequest {

    /**
     * 审批动作（必填）
     * 可选值：APPROVED（通过）、REJECTED（驳回）
     * ReportService.approve() 会校验该值，不在范围内则抛出异常
     */
    @NotBlank(message = "审批动作不能为空")
    private String action;

    /**
     * 审批意见/备注（可选）
     * 审批人可填写通过理由或驳回原因
     * 该内容会保存到 ReportApproval 记录中，用于审批流程追溯
     */
    private String comment;
}
