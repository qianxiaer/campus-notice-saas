package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 个人教师自助申请开通体验账号入参 DTO
 */
@Data
public class TeacherSelfRegisterDTO {

    /** 学校全称 */
    @NotBlank(message = "请输入学校全称")
    @Size(max = 50, message = "学校名称不能超过50个字符")
    private String schoolName;

    /** 教师真实姓名 */
    @NotBlank(message = "请输入教师姓名")
    @Size(max = 20, message = "教师姓名不能超过20个字符")
    private String realName;

    /** 手机号码 (同时作为系统登录账号) */
    @NotBlank(message = "请输入手机号码")
    private String mobile;

    /** 自定义登录密码 */
    @NotBlank(message = "请设置登录密码")
    @Size(min = 6, max = 32, message = "密码长度必须在6-32位之间")
    private String password;

    /** 任教班级名称 (如 三年级1班) */
    private String className;
}
