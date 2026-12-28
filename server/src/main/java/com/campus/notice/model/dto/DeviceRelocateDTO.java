package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理员大屏物理空间调迁与班级换绑 DTO (免配对码)
 */
@Data
public class DeviceRelocateDTO implements Serializable {

    /** 所属学校ID */
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    /** 目标设备硬件UUID */
    @NotBlank(message = "设备UUID不能为空")
    private String deviceUuid;

    /** 新的物理教室名称 (如 东楼-五层-南侧-504) */
    @NotBlank(message = "物理教室名称不能为空")
    private String roomName;

    /** 换绑的目标在读逻辑班级ID (选填，若不传则保留当前班级) */
    private Long classId;
}
