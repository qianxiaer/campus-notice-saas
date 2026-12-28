package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 教师登录后的基本信息与任教状态
 */
@Data
public class TeacherInfoVO implements Serializable {

    private Long teacherId;
    private Long schoolId;
    private String schoolName;
    private String currentAcademicYear;
    private String realName;
    private String mobile;
    private String role;

    /** 是否有需要开学确认的班级 (新学年引导) */
    private Boolean hasPendingClasses = false;

    /** 任教的班级列表 */
    private List<ClassOptionVO> teachingClasses;
}
