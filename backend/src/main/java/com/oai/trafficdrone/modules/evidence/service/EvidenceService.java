package com.oai.trafficdrone.modules.evidence.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;
import com.oai.trafficdrone.modules.evidence.mapper.EvidenceFileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 证据管理服务层 — 多媒体证据的上传与检索
 *
 * 本类负责证据文件的业务逻辑处理，是证据模块的核心服务。
 * 主要功能：
 * 1. 证据上传：接收文件 → 存储到磁盘 → 记录元数据到数据库
 * 2. 证据检索：支持按事故任务ID筛选，按时间倒序排列
 *
 * 【业务流程】
 * 无人机完成飞行任务后，操作员通过前端证据中心页面上传采集的照片/视频。
 * 上传时需要关联事故任务ID，可选填拍摄时间、GPS坐标等信息。
 * 系统自动完成文件存储、哈希计算、元数据记录等操作。
 *
 * 【分层设计】
 * - EvidenceService（本类）：处理业务逻辑（参数组装、类型判断、数据库操作）
 * - EvidenceStorageService：处理文件存储（磁盘写入、哈希计算）
 * 两者通过接口解耦，存储实现可替换。
 *
 * @author TrafficDrone
 */
@Service
@RequiredArgsConstructor
public class EvidenceService {

    /** 证据文件存储服务（策略模式接口），当前注入的是 LocalEvidenceStorageService */
    private final EvidenceStorageService evidenceStorageService;

    /** 证据文件Mapper，操作 evidence_file 表 */
    private final EvidenceFileMapper evidenceFileMapper;

    /** 文件上传根目录 */
    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    /** 允许上传的图片MIME类型 */
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/bmp", "image/webp"
    );

    /** 允许上传的视频MIME类型 */
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
            "video/mp4", "video/avi", "video/quicktime", "video/x-ms-wmv",
            "video/x-flv", "video/x-matroska"
    );

    /**
     * 上传证据文件
     *
     * 接收前端上传的文件和元数据，完成存储和数据库记录。
     * 使用 @Transactional 确保文件记录和数据库操作的一致性。
     *
     * 【完整执行流程】
     * 1. 调用 EvidenceStorageService.store() 将文件保存到磁盘
     *    返回 storagePath（存储路径）、previewUrl（预览URL）、sha256（哈希值）
     * 2. 构建 EvidenceFile 实体，填充所有字段
     * 3. 根据文件MIME类型自动判断文件类型（IMAGE/VIDEO/FILE）
     * 4. 插入数据库记录
     * 5. 返回完整的证据文件实体（包含自增ID）
     *
     * 【对应接口】POST /api/evidences/upload（multipart/form-data）
     *
     * @param taskId    关联的事故任务ID（必填）
     * @param missionId 关联的飞行任务ID（可选）
     * @param takenAt   拍摄时间（可选，默认当前时间）
     * @param longitude 拍摄位置经度（可选）
     * @param latitude  拍摄位置纬度（可选）
     * @param file      上传的文件（MultipartFile）
     * @return 保存后的证据文件实体（包含自增ID和所有元数据）
     */
    @Transactional(rollbackFor = Exception.class)
    public EvidenceFile upload(Long taskId,
                               Long missionId,
                               LocalDateTime takenAt,
                               Double longitude,
                               Double latitude,
                               MultipartFile file) {
        // 第0步：校验文件
        validateFile(file);

        // 第1步：将文件存储到磁盘，获取存储信息
        Map<String, String> storeInfo = evidenceStorageService.store(file);

        // 第2步：构建证据文件实体
        EvidenceFile evidenceFile = new EvidenceFile();
        evidenceFile.setTaskId(taskId);                                      // 关联事故任务
        evidenceFile.setMissionId(missionId);                                // 关联飞行任务（可选）
        evidenceFile.setFileType(resolveFileType(file.getContentType()));    // 自动判断文件类型
        evidenceFile.setFileName(file.getOriginalFilename());                // 原始文件名
        evidenceFile.setStoragePath(storeInfo.get("storagePath"));           // 磁盘存储路径
        evidenceFile.setPreviewUrl(storeInfo.get("previewUrl"));             // 预览URL
        evidenceFile.setFileSize(file.getSize());                            // 文件大小（字节）
        evidenceFile.setTakenAt(takenAt != null ? takenAt : LocalDateTime.now()); // 拍摄时间
        evidenceFile.setLongitude(longitude);                                // GPS经度
        evidenceFile.setLatitude(latitude);                                  // GPS纬度
        // 存储MIME类型作为元数据（可扩展更多信息）
        evidenceFile.setMetadataJson("{\"contentType\":\"" + file.getContentType() + "\"}");
        evidenceFile.setSha256(storeInfo.get("sha256"));                     // SHA-256哈希值
        evidenceFile.setCreatedAt(LocalDateTime.now());                      // 上传时间

        // 第3步：插入数据库
        evidenceFileMapper.insert(evidenceFile);
        return evidenceFile;
    }

    /**
     * 查询证据文件列表
     *
     * 支持按事故任务ID筛选，按ID倒序排列（最新的在前）。
     * 如果 taskId 为 null，则返回所有证据文件。
     *
     * 【对应接口】GET /api/evidences?taskId=xxx
     *
     * @param taskId 事故任务ID（可选，为null时查询全部）
     * @return 证据文件列表
     */
    public List<EvidenceFile> list(Long taskId) {
        // 构建查询条件：按ID倒序
        LambdaQueryWrapper<EvidenceFile> wrapper = new LambdaQueryWrapper<EvidenceFile>()
                .orderByDesc(EvidenceFile::getId);
        // 如果指定了taskId，添加过滤条件
        if (taskId != null) {
            wrapper.eq(EvidenceFile::getTaskId, taskId);
        }
        return evidenceFileMapper.selectList(wrapper);
    }

    /**
     * 根据ID查询证据文件
     *
     * @param id 证据文件ID
     * @return 证据文件实体
     * @throws BusinessException 证据不存在时抛出
     */
    public EvidenceFile getById(Long id) {
        EvidenceFile evidenceFile = evidenceFileMapper.selectById(id);
        if (evidenceFile == null) {
            throw new BusinessException("证据文件不存在");
        }
        return evidenceFile;
    }

    /**
     * 加载证据文件为可下载的 Resource
     *
     * 根据证据记录中的 storagePath 定位磁盘文件，返回 Spring Resource 对象。
     *
     * @param evidenceFile 证据文件实体
     * @return 文件 Resource
     * @throws BusinessException 文件不存在或不可读时抛出
     */
    public Resource loadFileAsResource(EvidenceFile evidenceFile) {
        try {
            Path filePath = Paths.get(uploadDir).resolve(evidenceFile.getStoragePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new BusinessException("证据文件不存在或不可读: " + evidenceFile.getFileName());
        } catch (IOException ex) {
            throw new BusinessException("证据文件读取失败: " + evidenceFile.getFileName());
        }
    }

    /**
     * 删除证据文件
     *
     * 同时删除数据库记录和磁盘上的物理文件。
     * 如果物理文件已不存在（如手动删除），仍然删除数据库记录。
     *
     * @param id 证据文件ID
     * @throws BusinessException 证据不存在时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        EvidenceFile evidenceFile = getById(id);

        // 删除磁盘文件（忽略文件不存在的情况）
        try {
            Path filePath = Paths.get(uploadDir).resolve(evidenceFile.getStoragePath()).normalize();
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            // 物理文件删除失败不影响数据库记录删除
        }

        // 删除数据库记录
        evidenceFileMapper.deleteById(id);
    }

    /**
     * 校验上传文件的合法性
     *
     * 检查文件是否为空、文件类型是否在允许范围内。
     * 支持的类型：图片（jpg/png/gif/bmp/webp）、视频（mp4/avi/mov/wmv/flv/mkv）
     *
     * @param file 上传的文件
     * @throws BusinessException 校验不通过时抛出
     */
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String contentType = file.getContentType();
        if (contentType != null
                && !ALLOWED_IMAGE_TYPES.contains(contentType)
                && !ALLOWED_VIDEO_TYPES.contains(contentType)) {
            throw new BusinessException("不支持的文件类型: " + contentType + "，仅支持图片(jpg/png/gif/bmp/webp)和视频(mp4/avi/mov/wmv/flv/mkv)");
        }
    }

    /**
     * 根据MIME类型判断文件类型
     *
     * @param contentType HTTP的Content-Type头
     * @return 文件类型标识：IMAGE、VIDEO 或 FILE
     */
    private String resolveFileType(String contentType) {
        if (contentType == null) {
            return "FILE";
        }
        if (contentType.startsWith("image/")) {
            return "IMAGE";
        }
        if (contentType.startsWith("video/")) {
            return "VIDEO";
        }
        return "FILE";
    }
}
