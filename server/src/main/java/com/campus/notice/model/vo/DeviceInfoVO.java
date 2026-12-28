package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 大屏终端信息展示 VO
 */
@Data
public class DeviceInfoVO implements Serializable {

    private Long id;
    private Long schoolId;
    private String roomName;
    private String deviceUuid;
    private String deviceType;
    private String pairCode;
    private LocalDateTime pairCodeExpireAt;
    private Long currentClassId;
    private String currentClassName;

    /** 班级展示名称 (别名兼容) */
    private String className;

    private Integer isOnline;
    private LocalDateTime lastHeartbeatAt;

    /** 是否处于配对中 */
    private Boolean isPairing = false;

    /** 是否已绑定配对 */
    private Boolean isPaired = false;
}
