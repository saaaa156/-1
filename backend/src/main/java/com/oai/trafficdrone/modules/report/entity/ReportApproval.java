package com.oai.trafficdrone.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 报告审批记录实体类
 *
 * 对应数据库表 report_approval，记录每次报告审批的操作详情。
 * 一份报告可能经历多次审批（如驳回后重新提交再审批），每次审批都会生成一条记录。
 *
 * 【设计思路】
 * 审批记录与报告分离存储，实现审批流程的完整追溯：
 * - AccidentReport 记录报告的当前状态（最终结果）
 * - ReportApproval 记录每次审批的详细操作（审批历史）
 * 这种设计满足了"审批流程可追踪"的需求。
 *
 * 【审批流程】
 * 1. 交警提交报告 → 报告状态变为 SUBMITTED
 * 2. 审批人查看报告 → 选择"通过"或"驳回"
 * 3. 系统创建 ReportApproval 记录，同时更新 AccidentReport 状态
 * 4. 如果驳回，交警可修改后重新提交，产生新的审批记录
 *
 * 【前端展示】
 * 报告详情页的"审批记录"面板展示该报告的所有审批历史，
 * 按时间正序排列，展示审批人、审批动作和审批意见。
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("report_approval")  // MyBatis-Plus注解：映射到数据库的 report_approval 表
public class ReportApproval {

    /** 主键ID，数据库自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的报告ID
     * 外键关联 accident_report 表，标识这条审批记录属于哪份报告
     */
    private Long reportId;

    /**
     * 审批人ID
     * 外键关联 sys_user 表，记录执行审批操作的用户
     * 通过 SecurityUtils.getCurrentUserId() 获取
     */
    private Long approverId;

    /**
     * 审批动作
     * 可选值：APPROVED（通过）、REJECTED（驳回）
     * 由 ReportService.approve() 方法校验，只接受这两个值
     */
    private String action;

    /**
     * 审批意见/备注
     * 审批人填写的文字说明，如驳回原因或通过备注
     * 可为空（审批人可以不填写意见）
     */
    private String comment;

    /** 审批记录创建时间（即审批操作的执行时间） */
    private LocalDateTime createdAt;
}
