package com.oai.trafficdrone.modules.evidence.service;

import com.oai.trafficdrone.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 本地磁盘证据文件存储服务实现类
 *
 * EvidenceStorageService 接口的本地存储实现。
 * 将上传的证据文件保存到服务器本地磁盘，并计算文件的SHA-256哈希值。
 *
 * 【存储策略】
 * 文件按日期分目录存储，文件名使用UUID前缀防止重名：
 * uploads/20240315/a1b2c3d4-accident_scene.jpg
 * uploads/20240316/e5f6g7h8-video_001.mp4
 *
 * 【文件访问】
 * 存储的文件通过 WebMvcConfig 配置的静态资源映射对外提供访问：
 * 物理路径：./uploads/20240315/uuid-filename.jpg
 * 访问URL：http://localhost:8080/uploads/20240315/uuid-filename.jpg
 *
 * 【安全性】
 * - UUID前缀防止文件名冲突和猜测
 * - SHA-256哈希值确保文件完整性，防止证据被篡改
 *
 * @author TrafficDrone
 */
@Service    // Spring注解：注册为Spring Bean
public class LocalEvidenceStorageService implements EvidenceStorageService {

    /**
     * 文件上传根目录
     * 从 application.yml 的 app.upload-dir 配置项读取，默认值为 ./uploads
     */
    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    /**
     * 存储证据文件到本地磁盘
     *
     * 【执行流程】
     * 1. 获取原始文件名（空值保护）
     * 2. 生成日期目录名（yyyyMMdd格式）
     * 3. 创建目录（不存在则递归创建）
     * 4. 生成唯一文件名（UUID + 原始文件名）
     * 5. 将文件流写入磁盘
     * 6. 计算SHA-256哈希值
     * 7. 返回存储路径、预览URL和哈希值
     *
     * @param file 上传的文件
     * @return 包含 storagePath、previewUrl、sha256 的Map
     * @throws BusinessException 文件保存失败时抛出
     */
    @Override
    public Map<String, String> store(MultipartFile file) {
        try {
            // 获取原始文件名，空值保护
            String originalFilename = StringUtils.hasText(file.getOriginalFilename())
                    ? file.getOriginalFilename() : "unknown.bin";

            // 生成日期目录名（如 "20240315"）
            String dateDir = LocalDate.now().toString().replace("-", "");

            // 创建存储目录（如 ./uploads/20240315/）
            Path dirPath = Paths.get(uploadDir, dateDir);
            Files.createDirectories(dirPath);

            // 生成唯一文件名：UUID前缀 + 原始文件名
            String targetName = UUID.randomUUID() + "-" + originalFilename;
            Path targetPath = dirPath.resolve(targetName);

            // 将上传文件流复制到目标路径（try-with-resources自动关闭流）
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }

            // 构建返回结果
            Map<String, String> result = new HashMap<>();
            result.put("storagePath", dateDir + "/" + targetName);           // 相对存储路径
            result.put("previewUrl", "/uploads/" + dateDir + "/" + targetName); // 预览URL
            result.put("sha256", sha256(targetPath));                        // 文件哈希值
            return result;
        } catch (IOException ex) {
            throw new BusinessException("证据文件保存失败");
        }
    }

    /**
     * 计算文件的 SHA-256 哈希值
     *
     * SHA-256 是密码学安全的哈希算法，生成256位（32字节）的摘要。
     * 任何微小的文件修改都会导致哈希值完全不同，用于证据完整性校验。
     *
     * 【实现步骤】
     * 1. 获取 SHA-256 算法的 MessageDigest 实例
     * 2. 读取文件全部字节
     * 3. 计算哈希摘要
     * 4. 将字节数组转换为64位十六进制字符串
     *
     * @param path 文件路径
     * @return 64位十六进制的SHA-256哈希字符串
     * @throws BusinessException 计算失败时抛出
     */
    private String sha256(Path path) {
        try {
            // 获取SHA-256算法实例
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // 读取文件全部字节并计算哈希
            byte[] bytes = Files.readAllBytes(path);
            byte[] hash = digest.digest(bytes);
            // 将字节数组转换为十六进制字符串（每个字节2位十六进制）
            StringBuilder builder = new StringBuilder();
            for (byte b : hash) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new BusinessException("文件摘要计算失败");
        }
    }
}
