# 校园协同大屏通知系统 - 运维部署与基础设施 (deploy)

## 1. 模块定位与职责
本模块负责统一管理生产环境与测试环境的基础设施配置、数据库初始化脚本及反向代理规则，主要包括：
1. **MySQL 数据库初始化脚本 (`init_mysql.sql`)**：包含全量数据表结构（DDL）、初始超级管理员账号及测试租户学校数据；
2. **Nginx 虚拟主机配置 (`nginx_campus.conf`)**：
   - 主域名虚拟主机配置（个人备案静态展示，符合管局巡查）；
   - 二级域名虚拟主机配置（SSL 443 + 80，全站反向代理发信端静态资源与 `/api/` 接口）；
   - WebSocket / WSS 长连接 Upgrade 支持；
3. **Docker Compose 一键容器化部署脚本 (`docker-compose.yml`)**：
   - 快速拉起 MySQL 8.0、Redis 7.0、EMQX/RabbitMQ 及后端 Java/Spring 容器；
4. **运维监控与备份脚本**：数据库定时增量备份脚本。

## 2. 规划目录结构
```text
deploy/
├── sql/
│   ├── init_mysql.sql       # MySQL 8.0 全量建表语句与初始字典数据
│   └── patch_v2.0.sql       # 后续版本升级增量脚本
├── nginx/
│   └── nginx_campus.conf    # Nginx 生产环境双域名虚拟主机配置文件
├── docker/
│   ├── docker-compose.yml   # 一键拉起基础服务 (MySQL, Redis, RabbitMQ/EMQX, Server)
│   └── Dockerfile           # 后端服务构建镜像定义
└── README.md                # 部署操作手册与上线指南
```
