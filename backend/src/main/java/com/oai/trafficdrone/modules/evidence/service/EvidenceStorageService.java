package com.oai.trafficdrone.modules.evidence.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 证据文件存储服务接口（策略模式）
 *
 * 定义了证据文件存储的统一接口，将存储逻辑与业务逻辑解耦。
 * 与 DroneGateway 类似，采用策略模式设计，便于切换不同的存储实现。
 *
 * 【当前实现】
 * - LocalEvidenceStorageService：本地磁盘存储，文件保存在服务器的 ./uploads/ 目录
 *
 * 【未来可扩展的实现】
 * - OssEvidenceStorageService：阿里云OSS对象存储
 * - MinioEvidenceStorageService：MinIO分布式存储
 * - S3EvidenceStorageService：AWS S3存储
 *
 * 【设计优势】
 * EvidenceService 只依赖本接口，不依赖具体存储实现。
 * 切换存储方案时只需新增实现类并添加 @Primary 注解，无需修改业务代码。
 *
 * @author TrafficDrone
 */
public interface EvidenceStorageService {

    /**
     * 存储证据文件
     *
     * 接收上传的文件，保存到存储介质中，并返回存储信息。
     *
     * @param file Spring MVC 的 MultipartFile 对象，包含上传文件的内容和元数据
     * @return 存储结果Map，包含以下键值对：
     *         - storagePath: 文件的存储路径（相对路径），如 "20240315/uuid-filename.jpg"
     *         - previewUrl: 文件的预览URL，如 "/uploads/20240315/uuid-filename.jpg"
     *         - sha256: 文件的SHA-256哈希值（64位十六进制），用于完整性校验
     */
    Map<String, String> store(MultipartFile file);
}
