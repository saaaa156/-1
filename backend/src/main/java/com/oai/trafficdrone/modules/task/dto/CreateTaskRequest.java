package com.oai.trafficdrone.modules.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【CreateTaskRequest.java — 创建事故任务请求体 DTO】
 *
 * DTO（Data Transfer Object）：数据传输对象，用于接收前端传来的请求参数。
 * 与实体类的区别：DTO 只包含前端需要传的字段，不包含 id、status 等后端自动生成的字段。
 *
 * JSR 303 校验注解：
 *   @NotNull — 不能为 null
 *   @NotBlank — 不能为 null 且不能为空字符串（仅用于 String）
 *   配合 Controller 方法参数上的 @Validated 注解使用
 *   校验失败时会被 GlobalExceptionHandler 捕获并返回错误信息
 */
@Data
public class CreateTaskRequest {

    /** 事故发生时间（必填） */
    @NotNull(message = "事故时间不能为空")
    private LocalDateTime accidentTime;

    /** 涉事车牌号码（必填），如 沪A12345 */
    @NotBlank(message = "车牌不能为空")
    private String licensePlate;

    /** 事故类型（必填）：追尾、刮擦、侧翻、多车事故 */
    @NotBlank(message = "事故类型不能为空")
    private String accidentType;

    /** 事故地点名称（必填） */
    @NotBlank(message = "地点名称不能为空")
    private String locationName;

    /** 事故地点经度（必填），前端通过高德地图选点获取 */
    @NotNull(message = "经度不能为空")
    private Double longitude;

    /** 事故地点纬度（必填） */
    @NotNull(message = "纬度不能为空")
    private Double latitude;

    /** 事故描述（选填），详细情况说明 */
    private String description;
}
