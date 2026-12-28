package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 毕业班级档案 VO
 */
@Data
public class GraduatedClassVO implements Serializable {

    private Long id;
    private Long schoolId;
    private Integer gradeNum;
    private Integer classNum;
    private String displayName;
    private Integer enrollmentYear;
    /** 毕业年份 (由入学年份 + 学制推导，或归档年份) */
    private Integer graduatedYear;
    private LocalDateTime archivedAt;
}
