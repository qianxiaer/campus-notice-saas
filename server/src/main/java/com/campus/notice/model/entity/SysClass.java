package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 逻辑班级实体 (业务层)
 */
@Data
@TableName("sys_class")
public class SysClass implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID */
    private Long schoolId;

    /** 入学年份 (如 2024级) */
    private Integer enrollmentYear;

    /** 当前年级 (1~6 或 7~9 或 10~12) */
    private Integer gradeNum;

    /** 班级序号 (1~30) */
    private Integer classNum;

    /** 班级展示名称 (如 六年级4班) */
    private String displayName;

    /** 0-在读 1-已毕业归档 */
    private Integer isGraduated;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
