-- ==============================================================================
-- 智慧校园大屏协同通知系统 (CampusNotice SaaS)
-- 数据库初始化脚本 (MySQL 8.0 / utf8mb4)
-- 生成时间: 2026-09-30
-- ==============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 学校租户表
DROP TABLE IF EXISTS `sys_school`;
CREATE TABLE `sys_school` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '学校ID',
    `school_name` VARCHAR(100) NOT NULL COMMENT '学校全称',
    `school_code` VARCHAR(32) NOT NULL UNIQUE COMMENT '学校代号/拼音缩写',
    `current_academic_year` VARCHAR(16) NOT NULL DEFAULT '2026-2027' COMMENT '当前运行学年',
    `contact_name` VARCHAR(32) COMMENT '管理员姓名',
    `contact_phone` VARCHAR(20) COMMENT '管理员电话',
    `status` TINYINT DEFAULT 1 COMMENT '1-正常 0-停用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学校租户表';

-- 2. 物理空间与大屏设备映射表 (物理层)
DROP TABLE IF EXISTS `sys_classroom_device`;
CREATE TABLE `sys_classroom_device` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `school_id` BIGINT NOT NULL COMMENT '所属学校ID',
    `room_name` VARCHAR(64) NOT NULL COMMENT '物理教室位置 (如 逸夫楼302)',
    `device_uuid` VARCHAR(64) NOT NULL UNIQUE COMMENT '硬件唯一标识码',
    `device_type` VARCHAR(16) NOT NULL DEFAULT 'WINDOWS' COMMENT 'WINDOWS / ANDROID',
    `pair_code` VARCHAR(8) COMMENT '当前待激活的6位配对码',
    `pair_code_expire_at` DATETIME COMMENT '配对码过期时间',
    `current_class_id` BIGINT COMMENT '当前入驻逻辑班级ID',
    `is_online` TINYINT DEFAULT 0 COMMENT '0-离线 1-在线',
    `last_heartbeat_at` DATETIME COMMENT '最后心跳时间',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_school_room` (`school_id`, `room_name`),
    INDEX `idx_device_uuid` (`device_uuid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物理空间与大屏设备映射表';

-- 3. 逻辑班级表 (业务层)
DROP TABLE IF EXISTS `sys_class`;
CREATE TABLE `sys_class` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '班级ID',
    `school_id` BIGINT NOT NULL COMMENT '所属学校ID',
    `enrollment_year` INT NOT NULL COMMENT '入学年份 (如 2024级)',
    `grade_num` INT NOT NULL COMMENT '当前年级 (1~6/7~9/10~12)',
    `class_num` INT NOT NULL COMMENT '班级序号 (1~30)',
    `display_name` VARCHAR(64) NOT NULL COMMENT '显示名称 (如 六年级4班)',
    `is_graduated` TINYINT DEFAULT 0 COMMENT '0-在读 1-已毕业归档',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_school_grade` (`school_id`, `grade_num`, `class_num`),
    INDEX `idx_graduated` (`is_graduated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑班级表';

-- 4. 教师账号表
DROP TABLE IF EXISTS `sys_teacher`;
CREATE TABLE `sys_teacher` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '教师ID',
    `school_id` BIGINT NOT NULL COMMENT '所属学校ID',
    `real_name` VARCHAR(32) NOT NULL COMMENT '真实姓名',
    `mobile` VARCHAR(20) NOT NULL COMMENT '手机号',
    `wx_openid` VARCHAR(64) COMMENT '微信小程序 OpenID',
    `password_hash` VARCHAR(128) COMMENT '登录密码哈希 (可选手机号验证码免密)',
    `role` VARCHAR(32) NOT NULL DEFAULT 'TEACHER' COMMENT 'ADMIN(校管理员) / GRADE_LEADER(年级组长) / TEACHER(任课老师)',
    `status` TINYINT DEFAULT 1 COMMENT '1-正常 0-冻结',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_school_mobile` (`school_id`, `mobile`),
    INDEX `idx_wx_openid` (`wx_openid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师账号表';

-- 5. 教师班级绑定关系表 (含学年属性)
DROP TABLE IF EXISTS `sys_teacher_class`;
CREATE TABLE `sys_teacher_class` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `school_id` BIGINT NOT NULL COMMENT '学校ID',
    `teacher_id` BIGINT NOT NULL COMMENT '教师ID',
    `class_id` BIGINT NOT NULL COMMENT '班级ID',
    `academic_year` VARCHAR(16) NOT NULL COMMENT '所属学年 (如 2026-2027)',
    `role_type` VARCHAR(16) DEFAULT 'SUBJECT' COMMENT 'HEAD-班主任 / SUBJECT-科任教师',
    `status` VARCHAR(16) DEFAULT 'ACTIVE' COMMENT 'ACTIVE-正常 / PENDING-待开学确认 / EXPIRED-已归档',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_tch_year` (`teacher_id`, `academic_year`, `status`),
    INDEX `idx_class_year` (`class_id`, `academic_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师班级绑定关系表';

-- 6. 通知历史流水主表
DROP TABLE IF EXISTS `notice_record`;
CREATE TABLE `notice_record` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '通知流水ID',
    `school_id` BIGINT NOT NULL COMMENT '所属学校ID',
    `sender_id` BIGINT NOT NULL COMMENT '发送教师ID',
    `sender_name` VARCHAR(32) NOT NULL COMMENT '发送人姓名',
    `notice_type` VARCHAR(32) NOT NULL DEFAULT '班级通知' COMMENT '班级通知/课前提醒/事务作业/加急广播',
    `target_type` VARCHAR(16) NOT NULL DEFAULT 'CLASS' COMMENT 'CLASS(指定班级) / GRADE(年级广播) / SCHOOL(全校广播)',
    `target_ids_json` TEXT NOT NULL COMMENT '目标班级ID列表 (JSON数组格式)',
    `content` TEXT NOT NULL COMMENT '通知正文内容',
    `tts_enabled` TINYINT DEFAULT 1 COMMENT '1-开启大屏语音朗读 0-关闭',
    `duration_sec` INT DEFAULT 15 COMMENT '大屏弹窗停留秒数',
    `is_recalled` TINYINT DEFAULT 0 COMMENT '0-正常 1-已撤回',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '投送发起时间',
    INDEX `idx_school_created` (`school_id`, `created_at`),
    INDEX `idx_sender` (`sender_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知历史流水主表';

-- 7. 大屏展示回执表 (ACK)
DROP TABLE IF EXISTS `notice_ack`;
CREATE TABLE `notice_ack` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `notice_id` BIGINT NOT NULL COMMENT '对应通知ID',
    `classroom_id` BIGINT NOT NULL COMMENT '对应教室设备ID',
    `class_id` BIGINT NOT NULL COMMENT '目标班级ID',
    `status` VARCHAR(16) DEFAULT 'PENDING' COMMENT 'PENDING-投送中 / DISPLAYED-已展示 / FAILED-失败',
    `displayed_at` DATETIME COMMENT '大屏实际弹出并朗读完成时间',
    `error_msg` VARCHAR(255) COMMENT '异常信息',
    INDEX `idx_notice_status` (`notice_id`, `status`),
    INDEX `idx_classroom` (`classroom_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大屏展示回执流水表';

-- ==============================================================================
-- 插入初始示例测试数据 (实验小学)
-- ==============================================================================
INSERT INTO `sys_school` (`id`, `school_name`, `school_code`, `current_academic_year`, `contact_name`, `contact_phone`, `status`)
VALUES (1, '阳光实验示范小学', 'sunshine_primary', '2026-2027', '教务处张主任', '13800000001', 1);

-- 插入六年级4班逻辑班级
INSERT INTO `sys_class` (`id`, `school_id`, `enrollment_year`, `grade_num`, `class_num`, `display_name`, `is_graduated`)
VALUES (101, 1, 2021, 6, 4, '六年级4班', 0);

-- 插入物理教室与设备 (逸夫楼302)
INSERT INTO `sys_classroom_device` (`id`, `school_id`, `room_name`, `device_uuid`, `device_type`, `current_class_id`, `is_online`)
VALUES (1, 1, '逸夫楼302教室', 'DEVICE-DEMO-UUID-6-4', 'WINDOWS', 101, 1);

SET FOREIGN_KEY_CHECKS = 1;
