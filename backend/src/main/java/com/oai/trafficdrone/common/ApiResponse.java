package com.oai.trafficdrone.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 【文件5：ApiResponse.java — 统一 API 响应格式】
 *
 * 所有后端接口都使用这个类来包装返回数据，确保前端收到的 JSON 格式统一。
 * 前端只需要判断 code 是否为 200 就知道请求是否成功。
 *
 * 返回格式示例：
 * 成功：{ "code": 200, "message": "success", "data": { ... } }
 * 失败：{ "code": 500, "message": "用户名已存在", "data": null }
 *
 * 泛型 <T> 表示 data 字段可以是任意类型：
 * - ApiResponse<List<AccidentTask>>：data 是任务列表
 * - ApiResponse<Map<String, Object>>：data 是键值对
 * - ApiResponse<Void>：data 为 null（如失败响应）
 *
 * Lombok 注解说明：
 * @Data — 自动生成 getter、setter、toString、equals、hashCode 方法
 * @NoArgsConstructor — 自动生成无参构造方法：new ApiResponse()
 * @AllArgsConstructor — 自动生成全参构造方法：new ApiResponse(code, message, data)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private Integer code;    // 状态码：200=成功，500=失败，401=未登录，403=无权限
    private String message;  // 提示信息：成功时为 "success"，失败时为具体错误原因
    private T data;          // 实际数据：成功时包含业务数据，失败时为 null

    /**
     * 快捷成功响应（只传数据）
     * 用法：return ApiResponse.ok(taskList);
     * 结果：{ "code": 200, "message": "success", "data": [...] }
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(200, "success", data);
    }

    /**
     * 快捷成功响应（自定义消息 + 数据）
     * 用法：return ApiResponse.ok("创建成功", newTask);
     * 结果：{ "code": 200, "message": "创建成功", "data": {...} }
     */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(200, message, data);
    }

    /**
     * 快捷失败响应
     * 用法：return ApiResponse.fail("用户名已存在");
     * 结果：{ "code": 500, "message": "用户名已存在", "data": null }
     */
    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(500, message, null);
    }
}
