package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.service.ISysUserService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 统一用户身份认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class SysAuthController {

    private final ISysUserService userService;

    @Data
    public static class LoginParam {
        private Long schoolId;
        private String username;
        private String password;
    }

    /**
     * 获取对外公开的已入驻学校列表 (用于登录页下拉选择)
     */
    @GetMapping("/schools")
    public Result<java.util.List<Map<String, Object>>> getPublicSchools() {
        return Result.success(userService.getPublicSchools());
    }

    /**
     * 统一账号密码登录 (支持超管、校管理员、教师)
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginParam param) {
        Map<String, Object> data = userService.login(param.getSchoolId(), param.getUsername(), param.getPassword());
        return Result.success("登录成功", data);
    }

    /**
     * 个人教师自助申请免费体验账号 (若学校已入驻则拦截防重)
     */
    @PostMapping("/teacher/register")
    public Result<Map<String, Object>> registerTrialTeacher(@jakarta.validation.Valid @RequestBody com.campus.notice.model.dto.TeacherSelfRegisterDTO dto) {
        Map<String, Object> data = userService.registerTrialTeacher(dto);
        return Result.success("体验账号开通成功", data);
    }

    /**
     * 获取当前登录用户会话信息
     */
    @GetMapping("/current-user")
    public Result<SecurityUserContext.LoginUser> getCurrentUser() {
        SecurityUserContext.LoginUser user = SecurityUserContext.get();
        if (user == null) {
            return Result.error(com.campus.notice.common.ResultCode.UNAUTHORIZED.getCode(), "未登录或登录已失效");
        }
        return Result.success(user);
    }
}
