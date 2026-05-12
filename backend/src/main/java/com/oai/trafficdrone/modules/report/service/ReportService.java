package com.oai.trafficdrone.modules.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;
import com.oai.trafficdrone.modules.evidence.mapper.EvidenceFileMapper;
import com.oai.trafficdrone.modules.report.dto.ApproveReportRequest;
import com.oai.trafficdrone.modules.report.dto.UpdateReportRequest;
import com.oai.trafficdrone.modules.report.entity.AccidentReport;
import com.oai.trafficdrone.modules.report.entity.ReportApproval;
import com.oai.trafficdrone.modules.report.mapper.AccidentReportMapper;
import com.oai.trafficdrone.modules.report.mapper.ReportApprovalMapper;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.mapper.AccidentTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报告管理服务层 — 事故报告的生成、编辑、提交与审批
 *
 * 实现完整的报告生命周期：生成 -> 编辑 -> 提交 -> 审批
 *
 * @author TrafficDrone
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** 事故报告Mapper */
    private final AccidentReportMapper accidentReportMapper;
    /** 审批记录Mapper */
    private final ReportApprovalMapper reportApprovalMapper;
    /** 事故任务Mapper（获取任务信息用于生成报告） */
    private final AccidentTaskMapper accidentTaskMapper;
    /** 证据文件Mapper（获取证据列表用于生成报告） */
    private final EvidenceFileMapper evidenceFileMapper;

    /**
     * 自动生成事故报告
     *
     * 根据事故任务和关联证据，自动生成标准化Markdown格式的电子报告。
     * 如果该任务已有报告则更新，没有则新建（幂等设计）。
     *
     * 【生成逻辑】
     * 1. 校验事故任务是否存在
     * 2. 查询该任务关联的所有证据文件
     * 3. 查询是否已有该任务的报告（幂等：重复生成不会创建多份）
     * 4. 填充报告标题、摘要、正文（Markdown格式）
     * 5. 设置状态为DRAFT（草稿），等待交警编辑
     * 6. 插入或更新数据库记录
     *
     * 【对应接口】POST /api/reports/generate/{taskId}
     *
     * @param taskId      事故任务ID
     * @param submitterId 当前操作用户ID（交警）
     * @return 生成的报告实体
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentReport generate(Long taskId, Long submitterId) {
        // 校验事故任务存在性
        AccidentTask task = accidentTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("事故任务不存在");
        }
        // 查询该任务的所有证据文件
        List<EvidenceFile> evidences = evidenceFileMapper.selectList(new LambdaQueryWrapper<EvidenceFile>()
                .eq(EvidenceFile::getTaskId, taskId)
                .orderByDesc(EvidenceFile::getId));

        // 幂等设计：查询是否已有该任务的报告
        AccidentReport report = accidentReportMapper.selectOne(new LambdaQueryWrapper<AccidentReport>()
                .eq(AccidentReport::getTaskId, taskId)
                .last("limit 1"));
        if (report == null) {
            // 首次生成：创建新报告
            report = new AccidentReport();
            report.setTaskId(taskId);
            report.setReportNo("RP" + System.currentTimeMillis()); // 报告编号：RP+时间戳
            report.setCreatedAt(LocalDateTime.now());
        }
        // 填充报告内容
        report.setTitle("交通事故无人机取证报告-" + task.getTaskNo());
        report.setSummary("系统根据事故任务、无人机任务和证据文件自动生成初始报告，请交警补充后提交审批。");
        report.setContentMd(buildContent(task, evidences)); // 生成Markdown正文
        report.setStatus("DRAFT");          // 草稿状态
        report.setSubmitterId(submitterId);  // 记录操作人
        report.setUpdatedAt(LocalDateTime.now());

        // 根据是否有ID判断新增还是更新
        if (report.getId() == null) {
            accidentReportMapper.insert(report);
        } else {
            accidentReportMapper.updateById(report);
        }
        return report;
    }

    /**
     * 查询所有报告列表（按ID倒序）
     *
     * 【对应接口】GET /api/reports
     */
    public List<AccidentReport> list() {
        return accidentReportMapper.selectList(new LambdaQueryWrapper<AccidentReport>().orderByDesc(AccidentReport::getId));
    }

    /**
     * 查询报告详情（聚合多表数据）
     *
     * 返回报告本体 + 关联的事故任务 + 证据列表 + 审批历史。
     * 前端报告详情页需要展示这些完整信息。
     *
     * 【对应接口】GET /api/reports/{reportId}
     *
     * @param reportId 报告ID
     * @return 包含 report、task、evidences、approvals 的聚合数据
     */
    public Map<String, Object> detail(Long reportId) {
        AccidentReport report = getReport(reportId);
        // 查询关联的事故任务
        AccidentTask task = accidentTaskMapper.selectById(report.getTaskId());
        // 查询关联的证据文件
        List<EvidenceFile> evidences = evidenceFileMapper.selectList(new LambdaQueryWrapper<EvidenceFile>()
                .eq(EvidenceFile::getTaskId, report.getTaskId())
                .orderByDesc(EvidenceFile::getId));
        // 查询审批历史（按时间正序）
        List<ReportApproval> approvals = reportApprovalMapper.selectList(new LambdaQueryWrapper<ReportApproval>()
                .eq(ReportApproval::getReportId, reportId)
                .orderByAsc(ReportApproval::getId));

        // 聚合返回
        Map<String, Object> result = new HashMap<>();
        result.put("report", report);
        result.put("task", task);
        result.put("evidences", evidences);
        result.put("approvals", approvals);
        return result;
    }

    /**
     * 更新报告内容（编辑草稿）
     *
     * 交警在线编辑报告的标题、摘要和正文内容。
     * 仅更新内容字段，不改变报告状态。
     *
     * 【对应接口】PUT /api/reports/{reportId}
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentReport update(Long reportId, UpdateReportRequest request) {
        AccidentReport report = getReport(reportId);
        report.setTitle(request.getTitle());
        report.setSummary(request.getSummary());
        report.setContentMd(request.getContentMd());
        report.setUpdatedAt(LocalDateTime.now());
        accidentReportMapper.updateById(report);
        return report;
    }

    /**
     * 提交报告审核
     *
     * 交警编辑完成后提交给上级审批。
     * 状态从 DRAFT → SUBMITTED，记录提交人和提交时间。
     *
     * 【对应接口】POST /api/reports/{reportId}/submit
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentReport submit(Long reportId, Long submitterId) {
        AccidentReport report = getReport(reportId);
        report.setStatus("SUBMITTED");              // 状态变为"已提交"
        report.setSubmitterId(submitterId);          // 记录提交人
        report.setSubmittedAt(LocalDateTime.now());  // 记录提交时间
        report.setUpdatedAt(LocalDateTime.now());
        accidentReportMapper.updateById(report);
        return report;
    }

    /**
     * 审批报告（通过或驳回）
     *
     * 审批人对已提交的报告进行审核，可选择通过(APPROVED)或驳回(REJECTED)。
     * 同时创建审批记录，记录审批人、审批动作和审批意见。
     *
     * 【执行流程】
     * 1. 校验审批动作（只接受 APPROVED 或 REJECTED）
     * 2. 更新报告状态、审批人、审批时间
     * 3. 创建 ReportApproval 审批记录
     *
     * 【对应接口】POST /api/reports/{reportId}/approve
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentReport approve(Long reportId, ApproveReportRequest request, Long approverId) {
        AccidentReport report = getReport(reportId);
        // 校验审批动作
        String action = request.getAction().trim().toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(action)) {
            throw new BusinessException("审批动作仅支持 APPROVED 或 REJECTED");
        }
        // 更新报告状态
        report.setStatus(action);
        report.setApproverId(approverId);
        report.setApprovedAt(LocalDateTime.now());
        report.setUpdatedAt(LocalDateTime.now());
        accidentReportMapper.updateById(report);

        // 创建审批记录（用于审批流程追溯）
        ReportApproval approval = new ReportApproval();
        approval.setReportId(report.getId());
        approval.setApproverId(approverId);
        approval.setAction(action);
        approval.setComment(request.getComment());
        approval.setCreatedAt(LocalDateTime.now());
        reportApprovalMapper.insert(approval);
        return report;
    }

    /**
     * 根据ID获取报告（内部工具方法）
     */
    private AccidentReport getReport(Long reportId) {
        AccidentReport report = accidentReportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException("报告不存在");
        }
        return report;
    }

    /**
     * 构建报告Markdown正文
     *
     * 根据事故任务信息和证据列表，自动生成标准化的Markdown格式报告内容。
     * 报告包含四个章节：基础信息、现场描述、证据清单、处理意见。
     *
     * @param task      事故任务实体
     * @param evidences 证据文件列表
     * @return Markdown格式的报告正文
     */
    private String buildContent(AccidentTask task, List<EvidenceFile> evidences) {
        StringBuilder builder = new StringBuilder();
        // 第一章：基础信息
        builder.append("# 交通事故电子报告\n\n");
        builder.append("## 一、基础信息\n");
        builder.append("- 任务编号：").append(task.getTaskNo()).append("\n");
        builder.append("- 事故时间：").append(task.getAccidentTime()).append("\n");
        builder.append("- 事故地点：").append(task.getLocationName()).append("\n");
        builder.append("- 车牌号码：").append(task.getLicensePlate()).append("\n");
        builder.append("- 事故类型：").append(task.getAccidentType()).append("\n");
        builder.append("- 坐标：").append(task.getLongitude()).append(", ").append(task.getLatitude()).append("\n\n");
        // 第二章：现场描述
        builder.append("## 二、现场描述\n");
        builder.append(task.getDescription() == null ? "待补充" : task.getDescription()).append("\n\n");
        // 第三章：证据清单
        builder.append("## 三、证据清单\n");
        if (evidences.isEmpty()) {
            builder.append("- 当前暂无上传证据\n");
        } else {
            for (EvidenceFile evidence : evidences) {
                builder.append("- ").append(evidence.getFileName())
                        .append("（").append(evidence.getFileType()).append("）")
                        .append(" 预览：").append(evidence.getPreviewUrl()).append("\n");
            }
        }
        // 第四章：处理意见（待交警补充）
        builder.append("\n## 四、处理意见\n- 请交警补充现场处置意见。\n");
        return builder.toString();
    }
}
