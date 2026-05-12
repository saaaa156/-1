# 车辆交通事故无人机取证管理系统（可运行 MVP）

这是一个按照你给出的需求实现的前后端分离可运行项目，包含：

- 前端：Vue 3 + Vite + Element Plus + Pinia + ECharts
- 后端：Spring Boot + Spring Security + JWT + MyBatis-Plus
- 数据库：MySQL 8
- 缓存：Redis 7
- 地图：高德地图 JS API（未配置 Key 时自动降级为坐标输入模式）
- 无人机控制：提供 `MockDroneGateway` 模拟起飞、悬停、环绕、返航等指令流程，便于直接演示

## 已实现的主流程

1. 账号登录 / 注册 / JWT 鉴权
2. RBAC 权限控制（管理员 / 交警 / 无人机操作员）
3. 事故任务创建、自动调度、手动指派
4. 无人机列表、指令下发、状态查看
5. 证据文件上传、预览、按任务筛选
6. 报告自动生成、编辑、提交、审批
7. 统计概览、趋势图、事故类型分布

## 一键启动

确保本机已安装 Docker 和 Docker Compose，然后在项目根目录执行：

```bash
docker compose up --build
```

启动后访问：

- 前端：http://localhost:5173
- 后端：http://localhost:8080/api

## 默认演示账号

- 管理员：admin / admin123
- 交警：police / police123
- 操作员：operator / operator123

## 高德地图 Key 配置

如果你有高德地图 Key，可以修改 `frontend/.env.production` 和 `frontend/.env.development`：

```env
VITE_AMAP_KEY=你的高德地图Key
```

未配置时，任务创建页面仍然可以直接填写经纬度运行演示流程。

## 项目结构

```text
traffic-drone-system
├── backend                 # Spring Boot 后端
├── frontend                # Vue 前端
├── data/uploads            # 上传的证据文件（运行时生成）
└── docker-compose.yml
```

## 备注

- 当前无人机控制为可运行的模拟实现，真实接入大疆时只需要替换 `backend/integration/drone/MockDroneGateway.java`
- 文件本体走本地目录存储，元数据保存到 MySQL，便于后续替换为 MinIO / OSS
- Redis 当前用于缓存任务状态与无人机状态
