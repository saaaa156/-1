package com.oai.trafficdrone.integration.drone;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 模拟无人机通信网关实现类
 *
 * DroneGateway 接口的模拟实现，用于开发和测试阶段。
 * 不需要真实的无人机硬件，所有指令都会立即返回"执行成功"的模拟结果。
 *
 * 【为什么需要模拟实现？】
 * 1. 开发便利：开发人员无需连接真实无人机即可完整测试所有业务流程
 * 2. 演示需要：毕业设计答辩时可以完整演示系统功能，无需携带无人机设备
 * 3. 单元测试：自动化测试中使用模拟实现，保证测试的可重复性和稳定性
 *
 * 【Spring Bean 注册】
 * @Component 注解将该类注册为 Spring Bean，Spring 容器启动时自动创建实例。
 * 由于当前只有一个 DroneGateway 的实现类，Spring 会自动将其注入到
 * DroneService 中声明的 DroneGateway 类型的依赖中。
 *
 * 【如何切换为真实实现？】
 * 当需要对接真实无人机时：
 * 1. 创建新的实现类（如 DjiDroneGateway implements DroneGateway）
 * 2. 在新实现类上添加 @Component 和 @Primary 注解
 * 3. Spring 会优先注入带 @Primary 的实现，无需修改 DroneService 代码
 * 或者使用 @Profile("prod") / @Profile("dev") 按环境切换
 *
 * @author TrafficDrone
 */
@Component  // Spring注解：将该类注册为Spring管理的Bean，可被自动注入
public class MockDroneGateway implements DroneGateway {

    /**
     * 模拟发送无人机控制指令
     *
     * 不进行任何真实的硬件通信，直接构造一个成功响应返回。
     * 模拟了真实场景中无人机接收指令后的响应格式。
     *
     * 【执行流程】
     * 1. 创建响应Map，填入无人机ID、指令名称
     * 2. 设置 success=true 表示指令执行成功
     * 3. 设置友好的中文提示消息
     * 4. 记录执行时间戳
     * 5. 返回响应Map给调用方（DroneService）
     *
     * 【调用方后续处理】
     * DroneService.sendCommand() 收到此响应后，还会：
     * - 根据指令类型更新无人机状态（如 TAKEOFF → FLYING）
     * - 扣减电量（每次指令消耗1%）
     * - 更新心跳时间
     * - 同步状态到Redis缓存
     * - 更新关联的飞行任务状态
     * - 插入一条遥测数据记录
     *
     * @param droneId 目标无人机ID
     * @param command 控制指令（TAKEOFF/HOVER/ORBIT/RETURN_HOME/LAND）
     * @return 模拟的指令执行结果Map
     */
    @Override
    public Map<String, Object> sendCommand(Long droneId, String command) {
        // 构建模拟响应数据
        Map<String, Object> result = new HashMap<>();
        result.put("droneId", droneId);           // 回传无人机ID，便于调用方确认
        result.put("command", command);             // 回传指令名称，便于日志记录
        result.put("success", true);                // 模拟模式下始终返回成功
        result.put("message", "模拟无人机指令执行成功");  // 中文提示信息
        result.put("executedAt", LocalDateTime.now().toString());  // 记录执行时间
        return result;
    }
}
