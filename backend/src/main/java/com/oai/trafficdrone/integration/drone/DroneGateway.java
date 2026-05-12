package com.oai.trafficdrone.integration.drone;

import java.util.Map;

/**
 * 无人机通信网关接口（策略模式）
 *
 * 定义了与无人机硬件通信的统一接口，是系统与真实无人机之间的抽象层。
 * 采用策略模式（Strategy Pattern）设计，通过接口隔离具体的通信实现。
 *
 * 【设计模式：策略模式】
 * - DroneGateway（本接口）：定义策略接口，声明 sendCommand 方法
 * - MockDroneGateway：模拟实现，用于开发测试，不需要真实无人机硬件
 * - （未来扩展）DjiDroneGateway：对接大疆SDK的真实实现
 * - （未来扩展）HttpDroneGateway：通过HTTP接口对接第三方无人机平台
 *
 * 【为什么使用接口抽象？】
 * 1. 解耦：DroneService 只依赖接口，不依赖具体实现，符合依赖倒置原则（DIP）
 * 2. 可测试：开发阶段使用 MockDroneGateway，无需真实硬件即可完整测试业务流程
 * 3. 可扩展：对接新型号无人机时，只需新增实现类，无需修改业务代码
 * 4. 可切换：通过 Spring 的 @Component/@Primary 注解即可切换使用哪个实现
 *
 * 【调用链路】
 * 前端点击操控按钮 → DroneController.command() → DroneService.sendCommand()
 * → DroneGateway.sendCommand()（由Spring注入具体实现）→ 返回执行结果
 *
 * @author TrafficDrone
 */
public interface DroneGateway {

    /**
     * 向指定无人机发送控制指令
     *
     * @param droneId 无人机ID，标识要控制的目标无人机
     * @param command 控制指令，如 TAKEOFF、HOVER、ORBIT、RETURN_HOME、LAND
     * @return 指令执行结果，包含以下字段：
     *         - droneId: 无人机ID
     *         - command: 执行的指令
     *         - success: 是否执行成功（boolean）
     *         - message: 执行结果描述
     *         - executedAt: 执行时间
     *         调用方（DroneService）会在此基础上追加 status 和 batteryLevel 字段
     */
    Map<String, Object> sendCommand(Long droneId, String command);
}
