package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 班级选项 VO
 */
@Data
public class ClassOptionVO implements Serializable {

    private Long classId;
    private Integer gradeNum;
    private Integer classNum;
    private String displayName;

    /** HEAD-班主任 / SUBJECT-科任教师 */
    private String roleType;

    /** ACTIVE-正常 / PENDING-待开学确认 */
    private String status;

    /** 关联的物理教室名 (如 逸夫楼302教室) */
    private String roomName;

    /** 该教室大屏当前是否在线: 1-在线 0-离线 */
    private Integer isDeviceOnline = 0;

    public Long getId() {
        return classId;
    }
}
