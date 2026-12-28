# 校园协同大屏通知系统 - 核心业务后端 (server)

## 1. 模块定位与职责
本模块是整个 SaaS 平台的业务与数据中枢，主要负责：
1. **多租户与组织架构管理**：支持多学校、多校区、年级、班级与教师的层级关系；
2. **三层解耦与配对码激活**：维护【大屏硬件 UUID ↔ 物理教室 ↔ 动态班级】映射，生成并验证 6 位动态设备配对码；
3. **学年生命周期引擎**：处理每年 9 月 1 日的新学年一键全校升学轮转、历史任课归档与开学向导校验；
4. **安全过滤与消息审计**：提供校园违禁/敏感词 DFA 状态机实时过滤，保存全量发信日志备查；
5. **消息分发与展示回执 (ACK)**：接收教师发信请求，分发至对应教室大屏，并接收大屏成功弹窗与播报的 ACK 回执；
6. **设备在线监控**：维护教室大屏心跳保活与实时在线/离线状态。

## 2. 推荐技术选型
- **开发语言**：Java 17 / 21
- **核心框架**：Spring Boot 3.x
- **持久层框架**：MyBatis-Plus
- **数据库**：MySQL 8.0 (InnoDB)
- **缓存与状态**：Redis 7.x (配对码、设备在线状态、限流计数器)
- **长连接与消息通道**：Spring WebSocket / Netty / 内部 MQTT Broker (EMQX 或 RabbitMQ)

## 3. 规划目录结构
```text
server/
├── src/main/java/com/campus/notice/
│   ├── common/              # 公共工具类、通用枚举、统一响应体 (Result)、异常体系
│   ├── config/              # 安全拦截、Redis、WebSocket/MQTT 基础配置
│   ├── controller/          # RESTful 接口层 (移动端/管理端/设备端 API)
│   ├── service/             # 核心业务逻辑接口层
│   │   └── impl/            # 业务实现 (配对激活、发信、升学轮转、敏感词检测)
│   ├── mapper/              # 数据库访问层 (MyBatis-Plus)
│   ├── model/
│   │   ├── entity/          # 数据库实体类 (sys_school, sys_classroom, etc.)
│   │   ├── dto/             # 接口入参数据传输对象
│   │   └── vo/              # 前端展示视图对象
│   └── websocket/           # 大屏长连接会话管理与心跳保活
├── src/main/resources/
│   ├── mapper/              # XML SQL 映射文件 (如有复杂查询)
│   ├── sensitive_words.txt  # 校园敏感词/违规词基础字典
│   └── application.yml      # 应用配置 (数据库、Redis、端口等)
└── pom.xml                  # Maven 依赖定义
```
