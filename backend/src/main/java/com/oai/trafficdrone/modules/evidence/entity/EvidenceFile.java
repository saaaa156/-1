package com.oai.trafficdrone.modules.evidence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 证据文件实体类
 *
 * 对应数据库表 evidence_file，存储无人机采集的多媒体证据文件信息。
 * 证据文件是交通事故取证的核心产出物，包括高清照片、视频等。
 *
 * 【设计思路】
 * 本系统采用"元数据与文件分离"的存储策略：
 * - 文件本体：存储在服务器本地磁盘（./uploads/日期/UUID-文件名）
 * - 元数据：存储在数据库中（本表），包含文件路径、大小、拍摄位置、时间等
 * 这种设计便于对证据进行检索、管理和审计，同时保持文件存储的灵活性。
 *
 * 【证据完整性保障】
 * - sha256 字段存储文件的SHA-256哈希值，用于验证证据文件未被篡改
 * - metadataJson 存储原始元数据（如EXIF信息），保留证据的原始属性
 * - takenAt + longitude + latitude 记录拍摄的时空信息，具有法律证据效力
 *
 * 【关联关系】
 * - taskId → accident_task.id：证据属于哪个事故任务
 * - missionId → drone_mission.id：证据由哪次飞行任务采集
 * 通过这两个外键，可以追溯证据的完整来源链条
 *
 * @author TrafficDrone
 */
@Data       // Lombok注解：自动生成getter/setter/toString/equals/hashCode方法
@TableName("evidence_file")  // MyBatis-Plus注解：映射到数据库的 evidence_file 表
public class EvidenceFile {

    /**
     * 主键ID，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的事故任务ID
     * 外键关联 accident_task 表，标识该证据属于哪个事故
     * 前端证据中心可按 taskId 筛选某个事故的所有证据
     */
    private Long taskId;

    /**
     * 关联的飞行任务ID
     * 外键关联 drone_mission 表，标识该证据由哪次飞行采集
     * 可为null（如手动上传的证据不关联飞行任务）
     */
    private Long missionId;

    /**
     * 文件类型
     * 可选值：IMAGE（图片）、VIDEO（视频）、FILE（其他文件）
     * 由 EvidenceService.resolveFileType() 根据 MIME 类型自动判断
     * 前端根据此字段决定使用图片预览还是视频播放器
     */
    private String fileType;

    /**
     * 原始文件名
     * 上传时的原始文件名，如 "accident_scene_001.jpg"
     * 用于前端展示和下载时的文件命名
     */
    private String fileName;

    /**
     * 文件存储路径（相对路径）
     * 格式：日期目录/UUID-原始文件名，如 "20240315/a1b2c3d4-scene.jpg"
     * 相对于 application.yml 中配置的 app.upload-dir 目录
     */
    private String storagePath;

    /**
     * 文件预览URL
     * 格式：/uploads/日期目录/UUID-原始文件名
     * 前端通过该URL直接访问文件（由 WebMvcConfig 配置的静态资源映射提供服务）
     * 支持在线预览图片和播放视频
     */
    private String previewUrl;

    /**
     * 文件大小（字节）
     * 由 MultipartFile.getSize() 获取
     * 前端可据此显示文件大小（如 "2.5 MB"）
     */
    private Long fileSize;

    /**
     * 拍摄时间
     * 证据文件的实际拍摄时间（非上传时间）
     * 如果上传时未指定，默认使用当前时间
     * 具有法律证据效力，用于还原事故时间线
     */
    private LocalDateTime takenAt;

    /**
     * 拍摄位置经度（WGS84坐标系）
     * 无人机拍摄时的GPS经度
     * 用于在地图上标注证据采集位置
     */
    private Double longitude;

    /**
     * 拍摄位置纬度（WGS84坐标系）
     * 无人机拍摄时的GPS纬度
     * 与longitude配合定位证据的精确采集位置
     */
    private Double latitude;

    /**
     * 元数据JSON
     * 存储文件的附加元数据，如 MIME 类型、EXIF 信息等
     * 格式示例：{"contentType":"image/jpeg"}
     * 可扩展存储更多信息（如相机参数、分辨率等）
     */
    private String metadataJson;

    /**
     * 文件SHA-256哈希值
     * 64位十六进制字符串，用于验证文件完整性
     * 确保证据文件在存储和传输过程中未被篡改
     * 由 LocalEvidenceStorageService.sha256() 方法计算
     */
    private String sha256;

    /**
     * 记录创建时间（上传时间）
     * 证据文件上传到系统的时间
     * 与 takenAt（拍摄时间）区分，两者可能不同
     */
    private LocalDateTime createdAt;
}
