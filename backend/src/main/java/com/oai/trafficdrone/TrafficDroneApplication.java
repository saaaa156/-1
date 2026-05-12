package com.oai.trafficdrone;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 【系统启动入口】车辆交通事故无人机取证管理系统 - 后端主程序
 *
 * 这是整个 Spring Boot 后端应用的入口类，Java 程序从这里的 main 方法开始运行。
 *
 * @SpringBootApplication 是一个组合注解，等价于同时使用：
 *   - @Configuration：标记为配置类，可以定义 Bean
 *   - @EnableAutoConfiguration：开启自动配置，Spring Boot 会根据 pom.xml 中的依赖
 *     自动配置数据库连接、Web 服务器、安全框架等
 *   - @ComponentScan：自动扫描当前包（com.oai.trafficdrone）及其所有子包，
 *     找到所有带 @Controller、@Service、@Component 等注解的类并注册到 Spring 容器中
 *
 * @MapperScan 告诉 MyBatis-Plus 框架去扫描指定包下所有的 Mapper 接口
 * （如 SysUserMapper、AccidentTaskMapper 等），自动为它们生成数据库操作的实现类，
 * 这样我们只需要写接口，不需要手动写 SQL 实现。
 *
 * 启动后系统会依次完成：
 * 1. 启动内嵌 Tomcat Web 服务器（端口 8080）
 * 2. 连接 MySQL 数据库并执行建表脚本 schema.sql
 * 3. 连接 Redis 缓存服务
 * 4. 扫描并注册所有 Controller、Service、Mapper 等组件
 * 5. 运行 DemoDataInitializer 自动插入演示数据
 */
@SpringBootApplication
@MapperScan({
    "com.oai.trafficdrone.system.mapper",
    "com.oai.trafficdrone.modules.task.mapper",
    "com.oai.trafficdrone.modules.drone.mapper",
    "com.oai.trafficdrone.modules.evidence.mapper",
    "com.oai.trafficdrone.modules.report.mapper"
})
public class TrafficDroneApplication {

    /**
     * Java 程序的入口方法
     * SpringApplication.run() 会启动整个 Spring Boot 应用
     * 参数 args 是命令行参数，可以用来覆盖配置（如 --server.port=9090）
     */
    public static void main(String[] args) {
        SpringApplication.run(TrafficDroneApplication.class, args);
    }
}
