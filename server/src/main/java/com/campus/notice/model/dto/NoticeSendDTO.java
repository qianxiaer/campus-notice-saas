package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 教师发信投送入参
 */
@Data
public class NoticeSendDTO implements Serializable {

    /** 客户端防重幂等请求标识 */
    private String requestId;

    /** 所属学校ID (可缺省，默认由登录态自动填充) */
    private Long schoolId;

    /** 发送教师ID (可缺省，默认由登录态自动填充) */
    private Long teacherId;

    /** 发送人姓名 */
    private String teacherName;

    /** 通知类型: 班级通知/课前提醒/事务作业/加急广播 */
    private String noticeType = "班级通知";

    /** 展示模式: FULLSCREEN(全屏强提醒) / BANNER(顶部滚动横幅) */
    private String displayMode = "FULLSCREEN";

    /** 目标范围: CLASS(指定班级) / GRADE(年级广播) / SCHOOL(全校广播) */
    private String targetType = "CLASS";

    /** 目标逻辑班级ID列表 */
    @NotEmpty(message = "请至少选择一个接收班级")
    private List<Long> classIds;

    /** 通知正文内容 */
    @NotBlank(message = "通知正文内容不能为空")
    private String content;

    /** 是否开启大屏语音朗读: 1-开启 0-关闭 */
    private Integer ttsEnabled = 1;

    /** 大屏弹窗停留秒数 (默认 15 秒) */
    private Integer durationSec = 15;
}
