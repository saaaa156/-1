package com.oai.trafficdrone.modules.evidence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;

/**
 * 证据文件 Mapper 接口
 *
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得对 evidence_file 表的标准 CRUD 操作。
 *
 * 【使用场景】
 * - EvidenceService.upload()：上传证据后插入记录
 * - EvidenceService.list()：按条件查询证据列表（支持按taskId筛选）
 * - StatisticsService：统计证据文件总数
 * - DemoDataInitializer：初始化演示证据数据
 *
 * @author TrafficDrone
 */
public interface EvidenceFileMapper extends BaseMapper<EvidenceFile> {
    // 继承BaseMapper即可，所有查询通过 LambdaQueryWrapper 动态构建
}
