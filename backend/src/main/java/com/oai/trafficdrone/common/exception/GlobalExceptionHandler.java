package com.oai.trafficdrone.common.exception;

import com.oai.trafficdrone.common.ApiResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 【文件6b：GlobalExceptionHandler.java — 全局异常处理器】
 *
 * 这个类的作用是"兜底"——捕获所有 Controller 中抛出的异常，
 * 统一转换为 ApiResponse 格式返回给前端，避免直接暴露 Java 堆栈信息。
 *
 * @RestControllerAdvice 是 Spring 提供的全局异常处理注解，
 * 它会拦截所有 @RestController 中抛出的异常。
 *
 * 工作原理：
 * 1. Controller 方法执行时抛出异常
 * 2. Spring 检查这个类中是否有匹配的 @ExceptionHandler
 * 3. 找到匹配的处理方法，执行并返回结果
 * 4. 前端收到统一格式的错误响应
 *
 * 异常处理优先级：精确匹配优先。
 * 例如抛出 BusinessException 时，会优先匹配 handleBusiness 方法，
 * 而不是最后的通用 handleException 方法。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常（BusinessException）
     * 场景：代码中主动 throw new BusinessException("xxx") 时触发
     * 例如：用户名已存在、密码错误、无人机不存在等
     * 返回：{ "code": 500, "message": "具体错误信息", "data": null }
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> handleBusiness(BusinessException ex) {
        return ApiResponse.fail(ex.getMessage());
    }

    /**
     * 处理参数校验异常（@RequestBody 参数校验失败时触发）
     * 场景：前端传的 JSON 参数不满足 @NotBlank、@NotNull 等校验注解
     * 例如：登录时用户名为空，触发 @NotBlank(message = "用户名不能为空")
     * 返回：{ "code": 500, "message": "用户名不能为空", "data": null }
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleValid(MethodArgumentNotValidException ex) {
        // 从校验结果中提取第一个错误的提示信息
        String message = ex.getBindingResult().getFieldError() != null
                ? ex.getBindingResult().getFieldError().getDefaultMessage()
                : "参数校验失败";
        return ApiResponse.fail(message);
    }

    /**
     * 处理参数绑定异常（表单参数绑定失败时触发）
     * 场景：前端传的表单参数类型不匹配等
     */
    @ExceptionHandler(BindException.class)
    public ApiResponse<Void> handleBind(BindException ex) {
        String message = ex.getBindingResult().getFieldError() != null
                ? ex.getBindingResult().getFieldError().getDefaultMessage()
                : "参数绑定失败";
        return ApiResponse.fail(message);
    }

    /**
     * 处理权限不足异常
     * 场景：用户访问了没有权限的接口（如操作员试图审批报告）
     * 由 Spring Security 的 @PreAuthorize 注解触发
     * 返回：{ "code": 403, "message": "无权限访问", "data": null }
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ApiResponse<Void> handleDenied(AccessDeniedException ex) {
        return new ApiResponse<>(403, "无权限访问", null);
    }

    /**
     * 兜底处理：捕获所有未被上面方法处理的异常
     * 场景：数据库连接失败、空指针异常等未预期的错误
     * 返回：{ "code": 500, "message": "具体异常信息", "data": null }
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleException(Exception ex) {
        return ApiResponse.fail(ex.getMessage());
    }
}
