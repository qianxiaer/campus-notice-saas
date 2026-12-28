package com.campus.notice.common;

import lombok.Getter;

/**
 * 统一业务状态码定义
 */
@Getter
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数异常"),
    UNAUTHORIZED(401, "未授权或登录已过期"),
    FORBIDDEN(403, "无权限访问此资源"),
    NOT_FOUND(404, "请求资源未找到"),
    INTERNAL_SERVER_ERROR(500, "系统内部繁忙，请稍后重试"),

    // 业务特有错误码
    SENSITIVE_WORD_DETECTED(1001, "通知内容包含校园敏感违禁词，已被系统安全阻断"),
    DEVICE_NOT_FOUND(2001, "大屏设备不存在或未注册"),
    PAIR_CODE_EXPIRED(2002, "配对码已失效或已过期，请大屏端刷新重试"),
    PAIR_CODE_INVALID(2003, "配对码错误，请核对大屏上显示的6位数字"),
    DEVICE_OFFLINE(2004, "目标教室大屏当前处于离线关机状态"),
    CLASS_NOT_FOUND(3001, "所选逻辑班级不存在"),
    REPEAT_SUBMIT(4001, "投送过于频繁，请稍候再试"),
    TEACHER_NOT_FOUND(5001, "教师信息不存在或已被停用");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
