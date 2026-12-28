package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 教师端/管理员扫码或输入6位配对码绑定物理教室与班级
 */
@Data
public class DevicePairDTO implements Serializable {

    /** 所属学校ID */
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    /** 6位动态设备配对码 (如 729415) */
    @NotBlank(message = "配对码不能为空")
    private String pairCode;

    /** 物理教室名称 (如 逸夫楼302教室) */
    @NotBlank(message = "物理教室名称不能为空")
    private String roomName;

    /** 绑定的逻辑班级ID (如 六年级4班) */
    @NotNull(message = "请选择绑定的班级")
    private Long classId;

    /** 操作教师/认领人ID (可选，若传入则自动建立教师与该班级的任教关联) */
    private Long teacherId;
}
