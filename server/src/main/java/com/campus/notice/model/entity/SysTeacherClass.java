package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 教师与班级绑定关系实体 (含学年属性)
 */
@Data
@TableName("sys_teacher_class")
public class SysTeacherClass implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学校ID */
    private Long schoolId;

    /** 教师ID */
    private Long teacherId;

    /** 班级ID */
    private Long classId;

    /** 所属学年 (如 2026-2027) */
    private String academicYear;

    /** HEAD-班主任 / SUBJECT-科任教师 */
    private String roleType;

    /** ACTIVE-正常 / PENDING-待开学确认 / EXPIRED-已归档 */
    private String status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
