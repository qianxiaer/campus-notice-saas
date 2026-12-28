package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 历史任课档案 VO
 */
@Data
public class ExpiredTeacherClassVO implements Serializable {

    private Long id;
    private Long schoolId;
    private Long teacherId;
    private String teacherName;
    private String teacherMobile;
    private Long classId;
    private String className;
    private Integer gradeNum;
    private Integer classNum;
    private String academicYear;
    private String roleType; // HEAD-班主任 / SUBJECT-科任老师
    private String status;   // EXPIRED-已归档
    private LocalDateTime createdAt;
}
