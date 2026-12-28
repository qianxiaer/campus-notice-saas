-- ==============================================================================
-- 智慧校园大屏协同通知系统 (CampusNotice SaaS) - 企业级 RBAC 权限与字典升级补丁
-- 目标数据库: MySQL 8.4 / utf8mb4
-- ==============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 统一系统用户表 (支持平台超管、学校管理员、教师统一认证)
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    `school_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属学校ID (0-平台级超管)',
    `username` VARCHAR(64) NOT NULL UNIQUE COMMENT '登录账号',
    `password` VARCHAR(128) NOT NULL COMMENT '登录密码哈希 (SHA256)',
    `real_name` VARCHAR(32) NOT NULL COMMENT '真实姓名',
    `mobile` VARCHAR(20) COMMENT '手机号',
    `teacher_no` VARCHAR(32) COMMENT '教师工号',
    `role` VARCHAR(32) NOT NULL DEFAULT 'TEACHER' COMMENT 'SUPER_ADMIN(平台超管) / SCHOOL_ADMIN(学校管理员) / TEACHER(任课老师)',
    `subject` VARCHAR(32) COMMENT '任教学科 (如 语文、数学)',
    `status` TINYINT DEFAULT 1 COMMENT '1-正常 0-冻结停用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_school_role` (`school_id`, `role`),
    INDEX `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统统一用户表';

-- 2. 系统动态菜单权限表
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '菜单ID',
    `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父菜单ID',
    `menu_name` VARCHAR(64) NOT NULL COMMENT '菜单名称',
    `path` VARCHAR(128) COMMENT '前端路由路径/标识',
    `icon` VARCHAR(64) COMMENT '菜单图标',
    `role_scope` VARCHAR(32) NOT NULL DEFAULT 'ALL' COMMENT 'SUPER_ADMIN / SCHOOL_ADMIN / ALL',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-启用 0-停用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统菜单权限表';

-- 3. 数据字典类型表
DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `dict_name` VARCHAR(64) NOT NULL COMMENT '字典名称',
    `dict_type` VARCHAR(64) NOT NULL UNIQUE COMMENT '字典类型标识',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-正常 0-停用',
    `remark` VARCHAR(255) COMMENT '备注',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典类型表';

-- 4. 数据字典数据表
DROP TABLE IF EXISTS `sys_dict_data`;
CREATE TABLE `sys_dict_data` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `dict_type` VARCHAR(64) NOT NULL COMMENT '关联字典类型',
    `dict_label` VARCHAR(64) NOT NULL COMMENT '字典标签展示名',
    `dict_value` VARCHAR(64) NOT NULL COMMENT '字典键值',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `css_tag` VARCHAR(32) DEFAULT 'primary' COMMENT '展示标签样式',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-正常 0-停用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典数据表';

-- 5. 物理空间教室表 (物理空间与硬件设备解耦)
DROP TABLE IF EXISTS `sys_room`;
CREATE TABLE `sys_room` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '空间ID',
    `school_id` BIGINT NOT NULL COMMENT '所属学校ID',
    `building_name` VARCHAR(64) NOT NULL COMMENT '教学楼名 (如 逸夫楼、崇文楼)',
    `floor_num` INT NOT NULL DEFAULT 1 COMMENT '楼层',
    `room_name` VARCHAR(64) NOT NULL COMMENT '教室门牌 (如 302教室)',
    `room_type` VARCHAR(32) NOT NULL DEFAULT 'STANDARD' COMMENT 'STANDARD-标准普通教室 / COMPUTER-计算机房 / MUSIC-音乐教室',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_school_building` (`school_id`, `building_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物理空间教室表';

-- 6. 扩展学校租户表配额字段
ALTER TABLE `sys_school` 
    ADD COLUMN `max_device_quota` INT NOT NULL DEFAULT 50 COMMENT 'SaaS最大允许大屏设备数配额' AFTER `contact_phone`,
    ADD COLUMN `expire_at` DATETIME DEFAULT '2028-12-31 23:59:59' COMMENT 'SaaS服务授权到期时间' AFTER `max_device_quota`;

-- 7. 扩展大屏设备表关联房间ID
ALTER TABLE `sys_classroom_device`
    ADD COLUMN `room_id` BIGINT DEFAULT NULL COMMENT '挂载物理空间ID' AFTER `school_id`;

-- ==============================================================================
-- 插入基础数据与字典初始化
-- ==============================================================================

-- 初始管理员账号 (使用安全的密码哈希，默认 123456 哈希: 8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92)
-- 超级管理员账号: superadmin / 密码: admin888 (哈希: 7c32707297e6e22f28e9374fb47e1b51e3609d52a604699013a26156444bd569)
INSERT INTO `sys_user` (`id`, `school_id`, `username`, `password`, `real_name`, `mobile`, `teacher_no`, `role`, `subject`, `status`) VALUES
(1, 0, 'superadmin', '7c32707297e6e22f28e9374fb47e1b51e3609d52a604699013a26156444bd569', '平台超级管理员', '13900000000', 'ROOT001', 'SUPER_ADMIN', '全域管理', 1),
(2, 1, 'admin_sunshine', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '张主任(校管理员)', '13800000001', 'T202601', 'SCHOOL_ADMIN', '教务管理', 1),
(3, 1, 'tea_zhang', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '张建国老师', '13800000002', 'T202602', 'TEACHER', '语文', 1),
(4, 1, 'tea_li', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '李晓华老师', '13800000003', 'T202603', 'TEACHER', '数学', 1);

-- 初始物理教室
INSERT INTO `sys_room` (`id`, `school_id`, `building_name`, `floor_num`, `room_name`, `room_type`) VALUES
(1, 1, '逸夫楼', 3, '逸夫楼302教室', 'STANDARD'),
(2, 1, '逸夫楼', 3, '逸夫楼303教室', 'STANDARD'),
(3, 1, '崇文楼', 2, '崇文楼201微机室', 'COMPUTER');

UPDATE `sys_classroom_device` SET `room_id` = 1 WHERE `id` = 1;

-- 初始化动态菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `icon`, `role_scope`, `sort_order`, `status`) VALUES
-- 平台超管菜单
(10, 0, '学校租户管理', 'tenant', 'School', 'SUPER_ADMIN', 1, 1),
(11, 0, '全网大屏监控', 'dashboard', 'Monitor', 'SUPER_ADMIN', 2, 0),
(12, 0, '数据字典配置', 'dict', 'Management', 'SUPER_ADMIN', 3, 1),

-- 学校管理员菜单
(20, 0, '全校大屏大盘', 'dashboard', 'Monitor', 'SCHOOL_ADMIN', 1, 1),
(21, 0, '物理空间管理', 'room', 'OfficeBuilding', 'SCHOOL_ADMIN', 2, 1),
(22, 0, '教师团队管理', 'teacher', 'User', 'SCHOOL_ADMIN', 3, 1),
(23, 0, '学年升学引擎', 'academic', 'Histogram', 'SCHOOL_ADMIN', 4, 1),
(24, 0, '通知投送审计', 'notice', 'Bell', 'SCHOOL_ADMIN', 5, 1);

-- 初始化数据字典类型
INSERT INTO `sys_dict_type` (`id`, `dict_name`, `dict_type`, `status`, `remark`) VALUES
(1, '通知业务分类', 'notice_type', 1, '教师发信时的通知分类'),
(2, '教师任教学科', 'teacher_subject', 1, '教师所教课程'),
(3, '场地教室分类', 'room_type', 1, '物理空间的用途分类');

-- 初始化数据字典项
INSERT INTO `sys_dict_data` (`dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_tag`, `status`) VALUES
('notice_type', '班级日常通知', 'CLASS_NOTICE', 1, 'primary', 1),
('notice_type', '课前准备提醒', 'PRE_CLASS', 2, 'warning', 1),
('notice_type', '事务作业收缴', 'HOMEWORK', 3, 'info', 1),
('notice_type', '紧急加急广播', 'URGENT', 4, 'danger', 1),
('notice_type', '放学离校叮嘱', 'DISMISSAL', 5, 'success', 1),

('teacher_subject', '语文', 'CHINESE', 1, 'primary', 1),
('teacher_subject', '数学', 'MATH', 2, 'primary', 1),
('teacher_subject', '英语', 'ENGLISH', 3, 'primary', 1),
('teacher_subject', '物理/科学', 'SCIENCE', 4, 'primary', 1),
('teacher_subject', '体育与健康', 'PE', 5, 'success', 1),
('teacher_subject', '音乐/美术', 'ART', 6, 'warning', 1),

('room_type', '标准普通教室', 'STANDARD', 1, 'primary', 1),
('room_type', '计算机信息机房', 'COMPUTER', 2, 'warning', 1),
('room_type', '音乐美术功能室', 'ART', 3, 'success', 1),
('room_type', '阶梯多功能教室', 'LECTURE', 4, 'info', 1);

SET FOREIGN_KEY_CHECKS = 1;
