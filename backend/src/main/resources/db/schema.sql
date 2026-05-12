-- ============================================================
-- 【文件4：schema.sql — 数据库建表脚本】
--
-- 这个文件定义了系统所有数据库表的结构。
-- Spring Boot 启动时会自动执行这个脚本（由 application.yml 中的 spring.sql.init 配置控制）。
-- CREATE TABLE IF NOT EXISTS 表示：如果表不存在就创建，已存在则跳过，不会重复创建。
--
-- 系统共 10 张表，分为两类：
-- 1. 系统表（sys_ 开头）：用户、角色、权限相关，实现 RBAC 权限模型
-- 2. 业务表：事故任务、无人机、证据、报告等核心业务数据
-- ============================================================

-- ==================== 系统表：RBAC 权限模型 ====================

-- 用户表：存储所有系统用户的基本信息
-- 每个用户有唯一的用户名，密码使用 BCrypt 加密存储
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,       -- 主键ID，自增
    username VARCHAR(64) NOT NULL UNIQUE,        -- 用户名，唯一不可重复
    password VARCHAR(255) NOT NULL,              -- 密码（BCrypt 加密后的密文，如 $2a$10$xxx...）
    real_name VARCHAR(64),                       -- 真实姓名（如"张建国"）
    phone VARCHAR(32),                           -- 手机号
    status INT DEFAULT 1,                        -- 账号状态：1=启用，0=禁用
    dept_name VARCHAR(128),                      -- 所属部门（如"事故处理大队"）
    created_at DATETIME,                         -- 创建时间
    updated_at DATETIME                          -- 最后更新时间
);

-- 角色表：定义系统中的角色类型
-- 本系统有三种角色：ADMIN（管理员）、TRAFFIC_POLICE（交警）、DRONE_OPERATOR（无人机操作员）
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,       -- 主键ID
    code VARCHAR(64) NOT NULL UNIQUE,           -- 角色编码（如 ADMIN、TRAFFIC_POLICE）
    name VARCHAR(64) NOT NULL,                  -- 角色名称（如"管理员"、"交警"）
    remark VARCHAR(255)                         -- 备注说明
);

-- 权限表：定义系统中的细粒度权限
-- 例如：task:create（创建任务）、drone:control（控制无人机）、report:approve（审批报告）
CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,       -- 主键ID
    code VARCHAR(64) NOT NULL UNIQUE,           -- 权限编码（如 task:create）
    name VARCHAR(64) NOT NULL,                  -- 权限名称（如"创建事故任务"）
    http_method VARCHAR(16),                    -- 对应的 HTTP 方法（GET/POST/PUT/DELETE）
    api_path VARCHAR(255)                       -- 对应的 API 路径
);

-- 用户-角色关联表：记录每个用户拥有哪些角色（多对多关系）
-- 例如：用户"张建国"(user_id=2) 拥有"交警"角色(role_id=2)
CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,                    -- 用户ID，关联 sys_user.id
    role_id BIGINT NOT NULL,                    -- 角色ID，关联 sys_role.id
    UNIQUE KEY uk_user_role (user_id, role_id)  -- 联合唯一约束，防止重复分配
);

-- 角色-权限关联表：记录每个角色拥有哪些权限（多对多关系）
-- 例如：交警角色(role_id=2) 拥有 task:create 权限(permission_id=1)
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL,                    -- 角色ID，关联 sys_role.id
    permission_id BIGINT NOT NULL,              -- 权限ID，关联 sys_permission.id
    UNIQUE KEY uk_role_permission (role_id, permission_id)  -- 联合唯一约束
);

-- RBAC 权限查询链路：
-- 查某个用户有什么权限 → sys_user → sys_user_role → sys_role → sys_role_permission → sys_permission

-- ==================== 业务表：事故任务 ====================

-- 事故任务表：记录每一起交通事故的信息和处理状态
-- 这是系统的核心表，其他表（飞行任务、证据、报告）都关联到这张表
CREATE TABLE IF NOT EXISTS accident_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL UNIQUE,        -- 任务编号（如 AC20260328001），唯一标识
    reporter_id BIGINT,                         -- 报案人ID，关联 sys_user.id（通常是交警）
    accident_time DATETIME,                     -- 事故发生时间
    license_plate VARCHAR(32),                  -- 涉事车牌号（如"沪A12345"）
    accident_type VARCHAR(64),                  -- 事故类型：追尾、刮擦、侧翻、多车事故
    location_name VARCHAR(255),                 -- 事故地点描述（如"浦东新区世纪大道与陆家嘴环路交叉口"）
    longitude DOUBLE,                           -- 事故位置经度（用于地图标注）
    latitude DOUBLE,                            -- 事故位置纬度
    status VARCHAR(32),                         -- 任务状态：NEW(新建) → DISPATCHED(已调度) → IN_PROGRESS(进行中) → COMPLETED(已完成)
    dispatch_mode VARCHAR(32),                  -- 调度方式：AUTO(自动调度) / MANUAL(手动指派) / PENDING(待调度)
    assigned_drone_id BIGINT,                   -- 分配的无人机ID，关联 drone_info.id
    description TEXT,                           -- 事故描述详情
    created_at DATETIME,                        -- 任务创建时间
    updated_at DATETIME                         -- 最后更新时间
);

-- ==================== 业务表：无人机相关 ====================

-- 无人机信息表：记录系统管理的每架无人机的基本信息和实时状态
CREATE TABLE IF NOT EXISTS drone_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    drone_code VARCHAR(64) NOT NULL UNIQUE,     -- 无人机编号（如 DJI-M30-001）
    name VARCHAR(64),                           -- 无人机名称（如"取证一号"）
    model VARCHAR(64),                          -- 型号（如 Matrice 30T、Mavic 3E）
    serial_no VARCHAR(128),                     -- 序列号
    operator_id BIGINT,                         -- 负责操作员ID，关联 sys_user.id
    status VARCHAR(32),                         -- 当前状态：IDLE(空闲) / FLYING(飞行中) / MAINTENANCE(维护中)
    battery_level INT,                          -- 电量百分比（0-100）
    longitude DOUBLE,                           -- 当前经度
    latitude DOUBLE,                            -- 当前纬度
    stream_url VARCHAR(255),                    -- 视频直播流地址（RTMP 协议）
    last_heartbeat_at DATETIME,                 -- 最后心跳时间（判断无人机是否在线）
    created_at DATETIME                         -- 入库时间
);

-- 飞行任务表：记录每次无人机执行取证任务的详细信息
-- 一个事故任务(accident_task)可能对应一个或多个飞行任务(drone_mission)
CREATE TABLE IF NOT EXISTS drone_mission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT,                             -- 关联的事故任务ID
    drone_id BIGINT,                            -- 执行任务的无人机ID
    operator_id BIGINT,                         -- 操作员ID
    mission_type VARCHAR(64),                   -- 任务类型：EVIDENCE_COLLECTION(证据采集)
    route_json TEXT,                            -- 飞行路线（JSON 格式，包含经纬度和高度）
    command_json TEXT,                          -- 飞行指令参数（JSON 格式，如飞行高度、速度）
    status VARCHAR(32),                         -- 任务状态：ASSIGNED(已分配) → IN_PROGRESS(执行中) → COMPLETED(已完成)
    response_seconds INT,                       -- 响应时间（从接到任务到起飞的秒数）
    takeoff_at DATETIME,                        -- 起飞时间
    finished_at DATETIME,                       -- 完成时间
    created_at DATETIME                         -- 创建时间
);

-- 无人机遥测数据表：记录无人机飞行过程中的实时数据
-- 每隔几秒记录一条，用于回放飞行轨迹和监控飞行状态
CREATE TABLE IF NOT EXISTS drone_telemetry (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    drone_id BIGINT,                            -- 无人机ID
    mission_id BIGINT,                          -- 关联的飞行任务ID
    battery_level INT,                          -- 当时的电量
    altitude DOUBLE,                            -- 飞行高度（米）
    speed DOUBLE,                               -- 飞行速度（米/秒）
    longitude DOUBLE,                           -- 当时的经度
    latitude DOUBLE,                            -- 当时的纬度
    flight_status VARCHAR(32),                  -- 飞行状态：FLYING / HOVERING / IDLE
    collected_at DATETIME                       -- 数据采集时间
);

-- ==================== 业务表：证据管理 ====================

-- 证据文件表：存储无人机拍摄的照片、视频等证据信息
-- 每个证据文件关联到一个事故任务和一个飞行任务
CREATE TABLE IF NOT EXISTS evidence_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT,                             -- 关联的事故任务ID
    mission_id BIGINT,                          -- 关联的飞行任务ID
    file_type VARCHAR(32),                      -- 文件类型：IMAGE(图片) / VIDEO(视频)
    file_name VARCHAR(255),                     -- 文件名（如 AC20260328001_accident_overview_01.jpg）
    storage_path VARCHAR(255),                  -- 服务器存储路径
    preview_url VARCHAR(255),                   -- 预览图URL（用于前端展示缩略图）
    file_size BIGINT,                           -- 文件大小（字节）
    taken_at DATETIME,                          -- 拍摄时间
    longitude DOUBLE,                           -- 拍摄位置经度
    latitude DOUBLE,                            -- 拍摄位置纬度
    metadata_json TEXT,                         -- 元数据（JSON格式，包含分辨率、设备型号等）
    sha256 VARCHAR(128),                        -- 文件 SHA256 哈希值（用于验证文件完整性，防篡改）
    created_at DATETIME                         -- 入库时间
);

-- ==================== 业务表：事故报告与审批 ====================

-- 事故报告表：存储根据取证数据生成的电子事故报告
-- 报告内容使用 Markdown 格式存储，支持富文本展示
CREATE TABLE IF NOT EXISTS accident_report (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT,                             -- 关联的事故任务ID
    report_no VARCHAR(64) NOT NULL UNIQUE,      -- 报告编号（如 RP20260328001）
    title VARCHAR(255),                         -- 报告标题
    summary TEXT,                               -- 报告摘要
    content_md LONGTEXT,                        -- 报告正文（Markdown 格式）
    status VARCHAR(32),                         -- 报告状态：DRAFT(草稿) → SUBMITTED(已提交) → APPROVED(已通过) / REJECTED(已驳回)
    submitter_id BIGINT,                        -- 提交人ID（通常是交警）
    approver_id BIGINT,                         -- 审批人ID（通常是管理员或上级）
    submitted_at DATETIME,                      -- 提交时间
    approved_at DATETIME,                       -- 审批时间
    created_at DATETIME,                        -- 创建时间
    updated_at DATETIME                         -- 更新时间
);

-- 审批记录表：记录报告的每一次审批操作
-- 支持审批流程追踪，可以看到谁在什么时候做了什么审批操作
CREATE TABLE IF NOT EXISTS report_approval (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    report_id BIGINT,                           -- 关联的报告ID
    approver_id BIGINT,                         -- 审批人ID
    action VARCHAR(32),                         -- 审批动作：APPROVED(通过) / REJECTED(驳回)
    comment TEXT,                               -- 审批意见
    created_at DATETIME                         -- 审批时间
);
