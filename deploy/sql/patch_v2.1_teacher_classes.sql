-- 插入示例班级：五年级2班 (ID: 102)
INSERT IGNORE INTO `sys_class` (`id`, `school_id`, `enrollment_year`, `grade_num`, `class_num`, `display_name`, `is_graduated`)
VALUES (102, 1, 2022, 5, 2, '五年级2班', 0);

-- 插入教师任教关系：
-- 张老师 (ID: 3) 任教 六年级4班 (班主任 HEAD), 五年级2班 (科任教师 SUBJECT)
INSERT IGNORE INTO `sys_teacher_class` (`id`, `school_id`, `teacher_id`, `class_id`, `academic_year`, `role_type`, `status`)
VALUES 
(1, 1, 3, 101, '2026-2027', 'HEAD', 'ACTIVE'),
(2, 1, 3, 102, '2026-2027', 'SUBJECT', 'ACTIVE');

-- 李老师 (ID: 4) 任教 六年级4班 (科任教师 SUBJECT)
INSERT IGNORE INTO `sys_teacher_class` (`id`, `school_id`, `teacher_id`, `class_id`, `academic_year`, `role_type`, `status`)
VALUES 
(3, 1, 4, 101, '2026-2027', 'SUBJECT', 'ACTIVE');
