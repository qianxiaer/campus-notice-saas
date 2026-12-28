package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 教师登录请求入参
 */
@Data
public class TeacherLoginDTO implements Serializable {

    /** 手机号 */
    @NotBlank(message = "手机号不能为空")
    private String mobile;

    /** 密码 (可选，支持免密测试) */
    private String password;

    /** 微信 OpenID (用于小程序一键静默授权登录) */
    private String wxOpenid;
}
