package com.oai.trafficdrone.common.exception;

/**
 * 【文件6a：BusinessException.java — 业务异常类】
 *
 * 自定义的业务异常，用于在业务逻辑中抛出可预期的错误。
 * 继承自 RuntimeException（运行时异常），不需要在方法签名中声明 throws。
 *
 * 使用场景举例：
 * - 登录时用户名或密码错误：throw new BusinessException("用户名或密码错误")
 * - 创建用户时用户名已存在：throw new BusinessException("用户名已存在")
 * - 调度无人机时没有空闲无人机：throw new BusinessException("当前无可调度无人机")
 *
 * 抛出后会被 GlobalExceptionHandler 捕获，自动返回：
 * { "code": 500, "message": "用户名或密码错误", "data": null }
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);  // 调用父类构造方法，设置异常消息
    }
}
