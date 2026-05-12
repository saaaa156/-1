package com.oai.trafficdrone.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 事故报告实体类
 *
 * 对应数据库表 accident_report，存储系统生成的标准化电子事故报告。
 * 报告是整个取证流程的最终产出物，汇总了事故信息、证据清单和处理意见。
 *
 * 【业务流程】
 * 1. 交警点击"生成报告"→ 系统自动根据事故任务和证据数据生成初始报告（DRAFT状态）
 * 2. 交警在线编辑报告内容（补充现场描述、处理意见等）
 * 3. 交警提交报告审核（SUBMITTED状态）
 * 4. 上级审批人审核报告（APPROVED通过 / REJECTED驳回）
 * 5. 审批通过的报告可同步至交管业务系统（预留接口）
 *
 * 【状态流转】
 * DRAFT（草稿）→ SUBMITTED（已提交）→ APPROVED（已通过）/ REJECTED（已驳回）
 * 驳回后可重新编辑并再次提交
 *
 * 【报告内容格式】
 * contentMd 字段使用 Markdown 格式存储报告正文，包含：
 * - 基础信息（任务编号、事故时间、地点、车牌、类型、坐标）
 * - 现场描述
 * - 证据清单（含预览链接）
 * - 处理意见
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("accident_report")  // MyBatis-Plus注解：映射到数据库的 accident_report 表
public class AccidentReport {

    /** 主键ID，数据库自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的事故任务ID
     * 外键关联 accident_task 表，一个事故任务对应一份报告（1:1关系）
     */
    private Long taskId;

    /**
     * 报告编号，如 "RP1710000000000"
     * 格式：RP + 时间戳毫秒数，确保唯一性
     * 用于报告的唯一标识和检索
     */
    private String reportNo;

    /**
     * 报告标题
     * 自动生成格式："交通事故无人机取证报告-{任务编号}"
     * 交警可在编辑时修改
     */
    private String title;

    /**
     * 报告摘要
     * 简要描述报告内容，自动生成后可由交警修改
     */
    private String summary;

    /**
     * 报告正文（Markdown格式）
     * 使用Markdown格式存储，支持标题、列表、链接等富文本元素
     * 由 ReportService.buildContent() 自动生成初始内容
     * 前端可使用Markdown渲染器展示
     */
    private String contentMd;

    /**
     * 报告状态
     * 可选值：DRAFT（草稿）、SUBMITTED（已提交审核）、APPROVED（审核通过）、REJECTED（审核驳回）
     * 状态流转由 ReportService 的 submit() 和 approve() 方法控制
     */
    private String status;

    /**
     * 提交人ID（交警）
     * 外键关联 sys_user 表，记录谁创建/提交了这份报告
     * 通过 SecurityUtils.getCurrentUserId() 获取当前登录用户ID
     */
    private Long submitterId;

    /**
     * 审批人ID（上级领导）
     * 外键关联 sys_user 表，记录谁审批了这份报告
     * 审批时由系统自动记录当前操作用户
     */
    private Long approverId;

    /** 报告提交时间（交警点击"提交审核"的时间） */
    private LocalDateTime submittedAt;

    /** 审批完成时间（审批人点击"通过"或"驳回"的时间） */
    private LocalDateTime approvedAt;

    /** 报告创建时间（首次生成的时间） */
    private LocalDateTime createdAt;

    /** 最后更新时间（每次编辑、提交、审批都会更新） */
    private LocalDateTime updatedAt;
}
