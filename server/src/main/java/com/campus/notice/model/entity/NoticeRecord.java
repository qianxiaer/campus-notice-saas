package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知历史流水主表实体
 */
@Data
@TableName("notice_record")
public class NoticeRecord implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID */
    private Long schoolId;

    /** 发送教师ID */
    private Long senderId;

    /** 发送人姓名 */
    private String senderName;

    /** 班级通知/课前提醒/事务作业/加急广播 */
    private String noticeType;

    /** 展示模式: FULLSCREEN(全屏强提醒) / BANNER(顶部滚动横幅) */
    private String displayMode;

    /** 目标范围: CLASS(指定班级) / GRADE(年级广播) / SCHOOL(全校广播) */
    private String targetType;

    /** 目标班级ID列表 (JSON 数组字符串，例如 [101, 102]) */
    private String targetIdsJson;

    /** 通知正文内容 */
    private String content;

    /** 1-开启大屏语音朗读 0-关闭 */
    private Integer ttsEnabled;

    /** 大屏弹窗停留秒数 */
    private Integer durationSec;

    /** 0-正常 1-已撤回 */
    private Integer isRecalled;

    /** 投送发起时间 */
    private LocalDateTime createdAt;
}
