package com.oai.trafficdrone.modules.drone.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 无人机指令请求 DTO（Data Transfer Object）
 *
 * 用于接收前端发送的无人机控制指令。
 * 前端无人机控制台页面点击操控按钮后，会发送 POST /api/drones/{droneId}/command 请求，
 * 请求体为 JSON 格式：{"command": "TAKEOFF"}
 *
 * 【支持的指令类型】
 * - TAKEOFF：一键起飞，无人机从地面起飞到预设高度
 * - HOVER：悬停，无人机在当前位置保持悬停状态
 * - ORBIT：环绕拍摄，无人机围绕事故现场进行360度环绕飞行并拍摄
 * - RETURN_HOME：自动返航，无人机自动飞回起飞点
 * - LAND：降落，无人机在当前位置降落
 *
 * 【验证规则】
 * 使用 JSR 303 的 @NotBlank 注解确保指令不能为空字符串。
 * Controller 层使用 @Validated 注解触发参数校验，
 * 校验失败时由 GlobalExceptionHandler 统一处理并返回错误信息。
 *
 * @author TrafficDrone
 */
@Data   // Lombok注解：自动生成getter/setter方法，用于Spring MVC的JSON反序列化
public class DroneCommandRequest {

    /**
     * 无人机控制指令
     * 不能为空（@NotBlank 同时校验 null 和空字符串）
     * 可选值：TAKEOFF、HOVER、ORBIT、RETURN_HOME、LAND
     * DroneService.sendCommand() 会根据指令类型更新无人机状态和任务状态
     */
    @NotBlank(message = "指令不能为空")
    private String command;
}
