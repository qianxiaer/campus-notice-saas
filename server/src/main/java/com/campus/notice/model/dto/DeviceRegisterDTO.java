package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 大屏终端首次启动注册/握手请求
 */
@Data
public class DeviceRegisterDTO implements Serializable {

    /** 硬件唯一标识码 (MAC地址哈希或系统GUID) */
    @NotBlank(message = "设备UUID不能为空")
    private String deviceUuid;

    /** 客户端系统类型: WINDOWS / ANDROID */
    private String deviceType = "WINDOWS";

    /** 客户端软件版本号 */
    private String clientVersion = "1.0.0";
}
