# 棱镜安检数据智能管控系统

## 技术栈
- Frontend: HTML5 + CSS3 + JavaScript + Bootstrap 5 + ECharts
- Backend: Java 11 + Spring Boot 2.7 + Spring Security + JPA + Flyway
- Database: MySQL 8.0

## 启动指南
1. 确保 Docker Desktop 已启动。
2. 在项目根目录执行：
   ```bash
   docker compose up --build -d
   ```
3. 等待容器启动完成后访问：
- 前端: http://localhost:3000
- 后端: http://localhost:8080/api/health
- 后端接口文档: 目前提供 REST API，不单独集成 Swagger 页面

## 默认账号
- 管理员: `admin / Admin@123456`
- 操作员: `operator / Operator@123456`
- 审计员: `auditor / Auditor@123456`

## 数据库端口
- MySQL: localhost:3307（容器内仍然使用 3306）

## 说明
- 所有数据均来自 MySQL 持久化存储。
- 已包含初始化建表与演示数据种子，不依赖 Mock 数据。
- 删除操作使用单独的确认弹窗 UI。
