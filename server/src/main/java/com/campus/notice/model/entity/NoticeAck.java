package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 大屏展示回执流水表实体 (ACK)
 */
@Data
@TableName("notice_ack")
public class NoticeAck implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 对应通知ID */
    private Long noticeId;

    /** 对应教室设备ID */
    private Long classroomId;

    /** 目标班级ID */
    private Long classId;

    /** 投送状态: PENDING-投送中 / DISPLAYED-已展示 / FAILED-失败 */
    private String status;

    /** 大屏实际弹出并朗读完成时间 */
    private LocalDateTime displayedAt;

    /** 异常信息 */
    private String errorMsg;
}
