package com.oai.trafficdrone.modules.evidence.controller;

import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;
import com.oai.trafficdrone.modules.evidence.service.EvidenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 证据管理控制器 — 提供多媒体证据的上传、检索、下载与删除 RESTful API
 *
 * 本控制器是前端证据中心页面（EvidenceCenterView.vue）的后端接口。
 *
 * 【API 接口清单】
 * GET    /api/evidences                — 查询证据列表（支持按taskId筛选）
 * POST   /api/evidences/upload         — 上传证据文件（需要 evidence:upload 权限）
 * GET    /api/evidences/{id}/download  — 下载证据文件
 * DELETE /api/evidences/{id}           — 删除证据文件（需要 evidence:upload 权限）
 *
 * 【权限说明】
 * - 查询/下载接口（GET）：所有已登录用户均可访问
 * - 上传/删除接口（POST/DELETE）：需要 evidence:upload 权限
 *   DRONE_OPERATOR（无人机操作员）、TRAFFIC_POLICE（交警）和 ADMIN（管理员）拥有此权限
 *
 * @author TrafficDrone
 */
@RestController
@RequestMapping("/api/evidences")
@RequiredArgsConstructor
public class EvidenceController {

    /** 证据管理服务层 */
    private final EvidenceService evidenceService;

    /**
     * 查询证据文件列表
     *
     * 支持按事故任务ID筛选，不传taskId则返回所有证据。
     * 结果按ID倒序排列，最新上传的在前。
     *
     * @param taskId 事故任务ID（可选查询参数）
     * @return 包含证据文件列表的统一响应
     */
    @GetMapping
    public ApiResponse<List<EvidenceFile>> list(@RequestParam(required = false) Long taskId) {
        return ApiResponse.ok(evidenceService.list(taskId));
    }

    /**
     * 上传证据文件
     *
     * 接收 multipart/form-data 格式的文件上传请求。
     * 支持图片（jpg/jpeg/png/gif/bmp/webp）和视频（mp4/avi/mov/wmv/flv/mkv）格式。
     * 单个文件最大 200MB（由 application.yml 配置）。
     *
     * @param taskId    事故任务ID（必填）
     * @param missionId 飞行任务ID（可选）
     * @param takenAt   拍摄时间（可选，格式 yyyy-MM-dd HH:mm:ss）
     * @param longitude 经度（可选）
     * @param latitude  纬度（可选）
     * @param file      上传的文件（必填）
     * @return 包含保存后证据文件信息的统一响应
     */
    @PostMapping("/upload")
    @PreAuthorize("hasAuthority('evidence:upload')")
    public ApiResponse<EvidenceFile> upload(@RequestParam Long taskId,
                                            @RequestParam(required = false) Long missionId,
                                            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime takenAt,
                                            @RequestParam(required = false) Double longitude,
                                            @RequestParam(required = false) Double latitude,
                                            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("上传成功", evidenceService.upload(taskId, missionId, takenAt, longitude, latitude, file));
    }

    /**
     * 下载证据文件
     *
     * 根据证据ID从磁盘读取文件并以附件形式返回。
     * 文件名使用原始文件名，支持中文文件名（URL编码）。
     *
     * @param id 证据文件ID
     * @return 文件流响应
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        EvidenceFile evidenceFile = evidenceService.getById(id);
        Resource resource = evidenceService.loadFileAsResource(evidenceFile);
        String encodedFileName = URLEncoder.encode(evidenceFile.getFileName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFileName)
                .body(resource);
    }

    /**
     * 删除证据文件
     *
     * 同时删除数据库记录和磁盘上的物理文件。
     * 需要 evidence:upload 权限。
     *
     * @param id 证据文件ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('evidence:upload')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        evidenceService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }
}
