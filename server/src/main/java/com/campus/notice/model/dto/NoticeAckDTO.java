package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 大屏端展示完成 ACK 回执上报参数
 */
@Data
public class NoticeAckDTO implements Serializable {

    /** 硬件 UUID */
    @NotBlank(message = "设备UUID不能为空")
    private String deviceUuid;

    /** 对应通知ID */
    @NotNull(message = "通知ID不能为空")
    private Long noticeId;

    /** 状态: DISPLAYED(成功展示) / FAILED(播放异常) */
    @NotBlank(message = "ACK状态不能为空")
    private String status = "DISPLAYED";

    /** 异常详情 (若失败) */
    private String errorMsg;
}
