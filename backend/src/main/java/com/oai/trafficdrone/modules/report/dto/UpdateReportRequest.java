package com.oai.trafficdrone.modules.report.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新报告请求 DTO
 *
 * 用于接收前端编辑报告时提交的数据。
 * 交警在报告中心页面编辑报告内容后，通过 PUT /api/reports/{reportId} 提交修改。
 *
 * 【使用场景】
 * 系统自动生成报告后，交警需要补充现场描述、修改处理意见等。
 * 编辑完成后保存为草稿（不改变状态），或直接提交审核。
 *
 * @author TrafficDrone
 */
@Data   // Lombok注解：自动生成getter/setter
public class UpdateReportRequest {

    /**
     * 报告标题（必填）
     * @NotBlank 校验确保标题不为空
     */
    @NotBlank(message = "报告标题不能为空")
    private String title;

    /**
     * 报告摘要（可选）
     * 简要描述报告内容
     */
    private String summary;

    /**
     * 报告正文（Markdown格式，必填）
     * @NotBlank 校验确保内容不为空
     * 前端使用文本编辑器编辑Markdown内容
     */
    @NotBlank(message = "报告内容不能为空")
    private String contentMd;
}
