-- ==============================================================================
-- 智慧校园大屏协同通知系统 - 业务数据彻底清理与重置脚本
-- 目标：仅保留超级管理员 (superadmin) 与基础系统菜单字典，所有租户、教师、班级、设备和发信记录全清
-- ==============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- 1. 清空所有通知流水、回执与快捷短语
TRUNCATE TABLE `notice_ack`;
TRUNCATE TABLE `notice_record`;
TRUNCATE TABLE `sys_teacher_phrase`;

-- 2. 清空空间、班级与终端设备
TRUNCATE TABLE `sys_teacher_class`;
TRUNCATE TABLE `sys_classroom_device`;
TRUNCATE TABLE `sys_room`;
TRUNCATE TABLE `sys_class`;
TRUNCATE TABLE `sys_school`;
DELETE FROM `sys_teacher`;

-- 3. 用户表仅保留平台超管 superadmin (ID: 1) 并重置密码为 admin888
DELETE FROM `sys_user` WHERE `id` != 1 AND `username` != 'superadmin';
UPDATE `sys_user` SET `password` = 'aaffebecec560fec66e75f24062224ffa4e07696d2ae9a1fee3707c3f8fd9373', `status` = 1 WHERE `id` = 1;

SET FOREIGN_KEY_CHECKS = 1;
