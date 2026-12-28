package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.model.dto.TeacherLoginDTO;
import com.campus.notice.model.vo.TeacherInfoVO;
import com.campus.notice.service.ISysTeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 教师与身份认证接口控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final ISysTeacherService teacherService;

    /**
     * 教师登录 / 微信小程序授权登录
     */
    @PostMapping("/teacher/login")
    public Result<TeacherInfoVO> login(@Valid @RequestBody TeacherLoginDTO dto) {
        TeacherInfoVO vo = teacherService.login(dto);
        return Result.success("登录成功", vo);
    }

    /**
     * 获取教师基础信息与任教状态
     */
    @GetMapping("/teacher/info")
    public Result<TeacherInfoVO> getTeacherInfo(@RequestParam Long teacherId, @RequestParam(defaultValue = "1") Long schoolId) {
        TeacherLoginDTO dto = new TeacherLoginDTO();
        TeacherInfoVO vo = teacherService.login(dto);
        return Result.success(vo);
    }
}
