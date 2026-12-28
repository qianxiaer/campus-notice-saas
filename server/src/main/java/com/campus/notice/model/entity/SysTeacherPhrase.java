package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 教师自定义常用快捷短语实体
 */
@Data
@TableName("sys_teacher_phrase")
public class SysTeacherPhrase implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学校ID */
    private Long schoolId;

    /** 教师用户ID (sys_user.id) */
    private Long teacherId;

    /** 短语标题/分类标签 (如: 收作业、操场集合) */
    private String phraseTitle;

    /** 短语正文内容 */
    private String content;

    /** 展示Emoji图标 (如: 📚, 🏃, 🔌, 📋, ⚡) */
    private String icon;

    /** 排序序号 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
