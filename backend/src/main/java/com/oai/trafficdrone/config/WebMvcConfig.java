package com.oai.trafficdrone.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 【WebMvcConfig.java — Spring MVC 配置】
 *
 * 主要作用：配置静态资源映射，让上传的证据文件（图片、视频）可以通过 URL 直接访问。
 *
 * 实现原理：
 * 当前端请求 http://localhost:8080/uploads/xxx.jpg 时，
 * Spring MVC 会根据这里的映射规则，去本地磁盘的 uploads 目录下找对应文件并返回。
 *
 * @Configuration — 标记为 Spring 配置类
 * WebMvcConfigurer — Spring MVC 的配置接口，重写其方法可自定义 MVC 行为
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 上传文件存储目录，从 application.yml 的 app.upload-dir 读取
     * 默认值为 ./uploads（项目根目录下的 uploads 文件夹）
     *
     * @Value 注解：将配置文件中的值注入到字段中
     * 冒号后面的 ./uploads 是默认值，当配置文件中没有设置时使用
     */
    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    /**
     * 添加静态资源处理器
     *
     * 映射关系：
     *   URL 路径 /uploads/**  →  本地磁盘目录 file:./uploads/
     *
     * 例如：
     *   请求 GET /uploads/evidence/photo_001.jpg
     *   → 实际读取 ./uploads/evidence/photo_001.jpg 文件
     *
     * 这样无人机回传的证据文件存储到 uploads 目录后，
     * 前端可以直接通过 <img src="/uploads/xxx.jpg"> 来显示图片
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 确保路径以 / 结尾，否则 Spring 无法正确定位文件
        String location = uploadDir.endsWith("/") ? uploadDir : uploadDir + "/";
        registry.addResourceHandler("/uploads/**")          // 匹配 URL 中以 /uploads/ 开头的请求
                .addResourceLocations("file:" + location);  // 映射到本地文件系统目录
    }
}
