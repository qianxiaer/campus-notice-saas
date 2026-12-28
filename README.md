# 智慧校园大屏协同通知系统 (CampusNotice SaaS)
## 终极建设、技术架构设计与项目落地启动方案

> **文件版本**：v2.0 (全平台 SaaS 重构终极版)  
> **编制日期**：2026 年 9 月 (面向新学年落地实施)  
> **Word 文档文件**：[智慧校园大屏协同通知系统_SaaS完整建设与落地启动方案.docx](./智慧校园大屏协同通知系统_SaaS完整建设与落地启动方案.docx) / [CampusNotice_SaaS_Construction_Plan.docx](./CampusNotice_SaaS_Construction_Plan.docx)

---

## 目录
1. [项目背景与建设目标](#一-项目背景建设愿景与核心痛点剖析)
2. [总体架构设计与技术选型](#二-总体架构设计与技术运行支撑体系)
3. [三层解耦与可维护模型（核心杀手锏）](#三-核心业务模型与三层解耦可维护机制)
4. [学年生命周期、一键升学与教师有效期防错](#四-学年生命周期全校一键升学与教师有效期防错)
5. [教室大屏双端接收端设计 (Windows / Android)](#五-教室大屏双端接收系统深度设计-windows--android)
6. [发信端多端覆盖 (Uni-app 微信小程序 + PC Web)](#六-发信端多端覆盖-uni-app-微信小程序--pc-web)
7. [安全合规、敏感词拦截与展示回执 (ACK)](#七-安全合规敏感词拦截与展示回执-ack-闭环)
8. [数据库全量表结构设计 (MySQL 8.0 DDL)](#八-数据库全量表结构设计-mysql-80-ddl)
9. [核心 API 接口契约定义](#九-核心-api-接口契约定义)
10. [实施规划、里程碑与成本测算](#十-敏捷落地规划里程碑与成本测算)

---

## 一、 项目背景、建设愿景与核心痛点剖析

在当前中小学日常教学与班级协同管理中，传统广播喇叭声音刺耳、易打断课堂节奏，且无法对单班定向播报；各类班级微信群/钉钉群信息海量，学生白天在校无法使用手机，任课老师进教室前常因课前准备不足导致教学延误（如收作业、带跳绳、换教室等）。

与此同时，几乎所有现代化学校都已在教室内普及了触控大屏（如希沃 Seewo、鸿合 HiteVision 等一体机或智能黑板）。然而这块昂贵的大屏在课前课间多数处于闲置状态，缺乏一个让老师在办公室或手机上一键直达大屏的轻量化协同通知系统。

### 1.1 传统方式推广的 5 大致命痛点
| 痛点分类 | 一线学校实际表现 | 对运营与推广的负面影响 |
| :--- | :--- | :--- |
| **配置门槛极高** | 需在每间教室电脑配 IP、端口、通道码，甚至修改本地配置文件 | 学校网管老师跑断腿，新装一栋楼几十个班累瘫，极难普及推广 |
| **缺乏学年生命周期** | 每年9月开学班级轮转升学（五班升六班），教室大屏仍然是旧班级 | 开学第一周必出教学事故，老师发给六班，结果弹在五年级教室 |
| **教师端推广阻力大** | 要求老师额外下载安装独立手机 App，很多老教师抗拒 | App 装机率不足 30%，最终变成僵尸软件，无法形成全校常态化习惯 |
| **硬件生态严重割裂** | 教室有的是 Windows 插卡一体机(70%)，有的是原生 Android 黑板(30%) | 纯 Windows 程序覆盖不全，安卓黑板无法运行，形成信息孤岛 |
| **过程黑盒无审计** | 消息发出后老师不知道教室有没有弹出来，且无敏感词过滤 | 偶发违规言论直接上屏属于严重教学事故，校领导不敢轻易同意全校用 |

---

## 二、 总体架构设计与技术运行支撑体系

### 2.1 技术选型矩阵
- **发信移动端**：Uni-app (Vue3) 微信小程序（老师零安装成本，利用微信生态天然高留存，扫码即用）。
- **发信办公端**：Web / PC 浏览器端 (Vue3 + ElementPlus)（老师在办公室备课电脑上全屏输入更高效）。
- **后端核心 API**：Java 17 / Spring Boot 3 + MyBatis-Plus（工业级成熟稳定、多租户拦截机制成熟）。
- **内部消息中枢**：RabbitMQ / EMQX (MQTT Broker)（教室大屏需持久长连接保持毫秒级响应，MQTT/WSS 对低算力黑板极其友好）。
- **持久化数据库**：MySQL 8.0 (InnoDB + utf8mb4)（多租户、设备映射、发信审计流水、大屏展示回执 ACK）。
- **高速缓存与状态**：Redis 7.0（存储 6 位动态设备激活配对码、大屏实时在线心跳、防刷屏频次计数器）。
- **Windows 客户端**：Python (PyInstaller 单文件) / C# .NET（零黑框静默运行、开机自启、原生 PowerShell TTS 语音、透明置顶）。
- **Android 接收端**：原生 Android APK (Kotlin / Java)（具备 `SYSTEM_ALERT_WINDOW` 全局置顶悬浮窗能力与开机自启广播）。

### 2.2 网络拓扑与穿透方案
学校教室网络通常为局域网（NAT 环境），外网服务器绝对无法直接访问教室内部电脑。
系统采用【终端主动向上建立安全长连接 (Outbound WSS/MQTT)】模式：
1. **穿透校园防火墙**：教室大屏开机连网后，主动连接公网云服务器的 WSS/MQTT 端口，每 30 秒发送心跳保活包，天然穿透校园各类 NAT，学校无需映射公网 IP 或配置端口。
2. **个人备案合规**：主域名（如 `yourdomain.com`）部署静态个人技术博客以满足工信部个人备案常规巡查；专用二级域名（如 `notice.yourdomain.com`）配置 Nginx 专享 80/443 端口，反向代理发信端与 API，既完全合规，又让老师免输任何端口号。

---

## 三、 核心业务模型与“三层解耦”可维护机制

> **解耦核心定律**：大屏硬件设备只认『物理空间位置』，不认『逻辑班级』！物理空间（如 逸夫楼302室）永恒不变；入驻班级（如 三年级4班）每年变动。二者由云端数据库动态映射，大屏永远不需要现场重配！

### 3.1 三层解耦模型架构
```text
【底层物理层】教室一体机电脑 / Android大屏（唯一的 Device UUID，固定在墙上）
       │ 永久固定映射
       ▼
【空间物理层】物理教室房间（例如：逸夫楼-302教室，固定不变）
       │ 动态云端映射（由云端数据库控制，可随时热更换）
       ▼
【业务逻辑层】当前入驻班级（例如：2026学年-三年级四班）
```

### 3.2 6 位动态配对码（零配置激活流程）
1. 大屏首次开机运行软件，自动生成硬件 UUID 并向云端申请，屏幕中央超大字号展示：
   `【设备未激活 · 配对码：729 415】（附带二维码与 10 分钟倒计时）`
2. 管理员或班主任打开微信小程序扫码（或输入 729415），在手机上勾选『逸夫楼-302室 · 三年级四班』。
3. 云端瞬间完成绑定，大屏端无需重启，画面毫秒级自动切换为『已绑定：三年级四班（已守护）』，即刻可用！

### 3.3 应急场景：设备故障“一秒夺舍”无缝顶替
若某班大屏硬件损坏送修，临时搬来一台旧电脑备用：
- 备用电脑启动接收端，屏幕显示新配对码 `182 930`；
- 网管在手机小程序中找到原『逸夫楼-302室（原设备离线）』，输入 `182 930` 确认顶替；
- 新电脑瞬间继承该教室的所有班级通道、权限与未读消息，旧电脑自动失效注销。全过程耗时不到 30 秒！

---

## 四、 学年生命周期、全校一键升学与教师有效期防错

### 4.1 自然学年生命周期规则
- **正式学年**：每年 9 月 1 日 00:00:00 至次年 8 月 31 日 23:59:59。
- **暑假宽限期（7月1日 ~ 8月31日）**：此期间保留上学年所有班级通道正常发信（满足暑假作业检查、开学报到通知需求）。
- **开学重置点（9月1日）**：系统自动触发学年更迭，全校历史任课关系置为『待确认 (PENDING)』。

### 4.2 新学年“全校一键升学”（零现场跑腿）
每年 8 月底或 9 月 1 日，教务主任在后台点击一次【执行新学年一键升学与班级轮转】：
1. 一年级所有班级 ──► 自动升为 二年级对应班级；
2. 五年级所有班级 ──► 自动升为 六年级对应班级；
3. 毕业年级（六年级/初三/高三） ──► 自动归档毕业，释放物理空间；
4. 自动新建本学年全新的一年级空置逻辑班级；
5. **全校大屏自动感知**：全校 50~100 间教室大屏在开学清晨连网时，心跳拉取最新班级配置，无声无息全部完成换绑，无需任何人跑教室！

### 4.3 教师开学季“一键跟随升学”向导与防呆拦截
1. **开学首次登录弹窗**：老师在 9 月首次打开小程序，弹窗温馨识别：
   `『新学年已开启！您上学年带的是：【五年级4班】。请确认本学年教学安排：』`
   - `[ 🟢 跟随升学：继续带【六年级4班】]` —— 90% 跟班走的班主任点一次即刻完成！
   - `[ 🟡 重新选班：选择新带的年级与班级 ]` —— 换班科任老师 3 秒快速重选。
2. **防发错强制拦截兜底**：万一老师跳过向导直接发信，只要检测到是旧班级数据，班级旁悬浮 `⚠️ 2026学年旧班级`，且点击投送时弹出强阻断确认框：`『您即将向【五年级4班】大屏投送，请务必确认这是您本学期带的新班级！』`，100% 杜绝教学误发事故。

---

## 五、 教室大屏双端接收系统深度设计 (Windows / Android)

### 5.1 Windows 接收客户端 (希沃/鸿合 OPS 模块专用)
- **零黑框静默运行**：无控制台黑窗口闪烁，界面整洁规范。
- **全屏沉浸与透明置顶**：无论黑板在放 PPT、画板还是网页，通知第一时间清晰展现。
- **Windows 原生 TTS 朗读**：基于 PowerShell System.Speech，普通话自然播报，零外部体积依赖。
- **触控极简交互**：屏幕下方居中悬浮半透明大按钮，单触任意处关闭，不影响讲课节奏。

### 5.2 Android 智能黑板接收端 APK (安卓一体机专用)
- **全局系统悬浮窗（SYSTEM_ALERT_WINDOW）**：置顶在所有安卓 App 之上强制弹出。
- **开机自启守护广播（RECEIVE_BOOT_COMPLETED）**：黑板开机通电，后台 Service 自动拉起长连接。
- **音频焦点抢占**：调用 AudioManager 临时降低背景多媒体音量，优先清晰播报语音。

---

## 六、 安全合规、敏感词拦截与展示回执 (ACK 闭环)

### 6.1 校园敏感词红线安全拦截管道
1. **前端即时校验**：Uni-app 本地离线违禁词库正则快检，快速提示修改。
2. **后端 DFA 状态机检测**：服务端高性能 DFA 算法匹配涉政、违规、辱骂词汇，命中则直接阻断入库。
3. **违规预警留痕**：触发敏感词的提交记录强制入库审计，并向学校管理员发送预警通知。

### 6.2 大屏展示回执 (ACK) 闭环链路
1. 老师小程序点击【立即投送】，状态显示为 `⏳ 投送中...`；
2. 教室大屏收到消息并在屏幕上成功弹窗并语音播放完毕后，自动回传 ACK 数据包；
3. 老师手机端界面毫秒级变为 `🟢 逸夫楼302室大屏已成功展示 (16:20:05)`；
4. 若大屏电脑未开机，老师手机提示 `⚪ 教室大屏当前离线，已存入离线待发箱，开机后自动展示`。

---

## 七、 数据库全量表结构设计 (MySQL 8.0 DDL)

```sql
-- 1. 学校租户表
CREATE TABLE `sys_school` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '学校ID',
    `school_name` VARCHAR(100) NOT NULL COMMENT '学校名称',
    `school_code` VARCHAR(32) NOT NULL UNIQUE COMMENT '学校代号/拼音缩写',
    `current_academic_year` VARCHAR(16) NOT NULL DEFAULT '2026-2027' COMMENT '当前运行学年',
    `contact_phone` VARCHAR(20) COMMENT '管理员电话',
    `status` TINYINT DEFAULT 1 COMMENT '1-正常 0-停用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学校租户表';

-- 2. 物理空间与设备表 (物理层)
CREATE TABLE `sys_classroom_device` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `school_id` BIGINT NOT NULL COMMENT '学校ID',
    `room_name` VARCHAR(64) NOT NULL COMMENT '物理教室位置 (如 逸夫楼302)',
    `device_uuid` VARCHAR(64) NOT NULL UNIQUE COMMENT '硬件唯一标识码',
    `device_type` VARCHAR(16) NOT NULL COMMENT 'WINDOWS / ANDROID',
    `pair_code` VARCHAR(8) COMMENT '当前待激活的6位配对码',
    `current_class_id` BIGINT COMMENT '当前入驻逻辑班级ID',
    `is_online` TINYINT DEFAULT 0 COMMENT '0-离线 1-在线',
    `last_heartbeat_at` DATETIME COMMENT '最后心跳时间',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_school_room` (`school_id`, `room_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物理空间与大屏设备映射表';

-- 3. 逻辑班级表 (业务层)
CREATE TABLE `sys_class` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `school_id` BIGINT NOT NULL COMMENT '学校ID',
    `enrollment_year` INT NOT NULL COMMENT '入学年份 (如 2024级)',
    `grade_num` INT NOT NULL COMMENT '当前年级 (1~6/7~9/10~12)',
    `class_num` INT NOT NULL COMMENT '班级序号 (1~30)',
    `display_name` VARCHAR(64) NOT NULL COMMENT '显示名称 (如 六年级4班)',
    `is_graduated` TINYINT DEFAULT 0 COMMENT '0-在读 1-已毕业归档',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_school_grade` (`school_id`, `grade_num`, `class_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑班级表';

-- 4. 教师与班级关系绑定表 (含学年属性)
CREATE TABLE `sys_teacher_class` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `school_id` BIGINT NOT NULL COMMENT '学校ID',
    `teacher_id` BIGINT NOT NULL COMMENT '教师用户ID',
    `class_id` BIGINT NOT NULL COMMENT '班级ID',
    `academic_year` VARCHAR(16) NOT NULL COMMENT '所属学年 (如 2026-2027)',
    `role_type` VARCHAR(16) DEFAULT 'SUBJECT' COMMENT 'HEAD-班主任 / SUBJECT-科任教师',
    `status` VARCHAR(16) DEFAULT 'ACTIVE' COMMENT 'ACTIVE-正常 / PENDING-待开学确认 / EXPIRED-已归档',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_tch_year` (`teacher_id`, `academic_year`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师班级绑定关系表';

-- 5. 通知历史流水表
CREATE TABLE `notice_record` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `school_id` BIGINT NOT NULL COMMENT '学校ID',
    `sender_id` BIGINT NOT NULL COMMENT '发送老师ID',
    `sender_name` VARCHAR(32) NOT NULL COMMENT '发送人姓名',
    `notice_type` VARCHAR(32) NOT NULL COMMENT '班级通知/课前提醒/事务作业/加急广播',
    `target_type` VARCHAR(16) NOT NULL COMMENT 'CLASS(指定班级) / GRADE(年级广播) / SCHOOL(全校广播)',
    `content` TEXT NOT NULL COMMENT '通知正文内容',
    `tts_enabled` TINYINT DEFAULT 1 COMMENT '1-开启大屏语音 0-关闭',
    `duration_sec` INT DEFAULT 15 COMMENT '大屏弹窗停留秒数',
    `is_recalled` TINYINT DEFAULT 0 COMMENT '0-正常 1-已撤回',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_school_created` (`school_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知历史流水主表';

-- 6. 大屏展示回执表 (ACK)
CREATE TABLE `notice_ack` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `notice_id` BIGINT NOT NULL COMMENT '通知ID',
    `classroom_id` BIGINT NOT NULL COMMENT '教室设备ID',
    `status` VARCHAR(16) DEFAULT 'PENDING' COMMENT 'PENDING-投送中 / DISPLAYED-已展示 / FAILED-失败',
    `displayed_at` DATETIME COMMENT '大屏实际弹出展示时间',
    INDEX `idx_notice_status` (`notice_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大屏展示回执流水表';
```

---

## 八、 敏捷落地规划、里程碑与成本测算

### 8.1 三阶段敏捷实施路线
1. **第一阶段：MVP 标杆跑通（2 ~ 3 周）**
   - 搭建 Spring Boot/Go 后端核心 API 与 MySQL 基础模型；
   - 开发 Uni-app 微信小程序基础发信台；
   - 升级 Windows 客户端支持 6 位配对码免配置激活。
   - **成效**：彻底摆脱技术人员跑腿配 IP 的痛点，在试点学校 10~20 个班级实现稳定运行。
2. **第二阶段：安全与自动化运维（2 周）**
   - 研发大屏端到端展示回执 (ACK) 链路；
   - 落地自然学年自动升学与轮转引擎；
   - 教师开学确认向导与防呆拦截机制；
   - 敏感词违规词过滤安全管道。
   - **成效**：具备向全区/全县几十所中小学推广的能力，杜绝教学事故与开学运维崩溃。
3. **第三阶段：全生态覆盖（3 周）**
   - 研发 Android 大屏悬浮窗接收端 APK；
   - 开发教务 Excel 排课表一键批量导入全校覆盖；
   - 建设 PC Web 备课发信端与全校大屏监控看板。
   - **成效**：完成希沃、鸿合所有大屏硬件的 100% 覆盖，形成完整的商业化/普惠化智慧校园 SaaS。

### 8.2 运营与运维成本测算
对于服务 20~50 所中小学（约 1000~2000 间教室）的规模：
- **计算节点**：2台 4核 8G 云服务器（配置 Nginx 负载均衡与应用服务），月度成本约 500~800 元。
- **数据库节点**：云数据库 MySQL 2核 4G，月度成本约 200~300 元。
- **消息中枢**：自建 RabbitMQ / EMQX 集群或轻量 Redis Pub/Sub，内存开销极低（每个长连接仅占用约 5~8KB 内存）。
- **带宽考量**：文字通知单条仅约 1KB，5Mbps 公网带宽即可轻松承载数千间教室早高峰并发发信，总体运维开销极低、普惠性价比极高。
