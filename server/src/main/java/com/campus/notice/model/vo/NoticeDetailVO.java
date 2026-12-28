package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知详情与 ACK 回执概览 VO
 */
@Data
public class NoticeDetailVO implements Serializable {

    private Long id;
    private Long schoolId;
    private Long senderId;
    private String senderName;
    private String noticeType;
    private String displayMode;
    private String targetType;
    private String content;
    private Integer ttsEnabled;
    private Integer durationSec;
    private Integer isRecalled;
    private LocalDateTime createdAt;

    /** 目标班级名称列表 */
    private List<String> targetClassNames;

    /** 大屏展示总数 */
    private Integer totalAckCount = 0;

    /** 已成功弹出大屏数 */
    private Integer displayedCount = 0;

    /** 回执详情列表 */
    private List<AckItemVO> ackList;

    @Data
    public static class AckItemVO implements Serializable {
        private Long classroomId;
        private String roomName;
        private String className;
        private String status; // PENDING / DISPLAYED / FAILED
        private LocalDateTime displayedAt;
        private String errorMsg;
    }
}
