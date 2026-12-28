package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 大屏设备解除学校绑定与退役闲置入参
 */
@Data
public class DeviceUnbindDTO {

    /** 学校ID */
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    /** 硬件设备唯一标识 */
    @NotBlank(message = "设备UUID不能为空")
    private String deviceUuid;
}
