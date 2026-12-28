package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.model.entity.SysUser;
import com.campus.notice.service.ISysUserService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教师与系统用户管理控制器
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class SysUserController {

    private final ISysUserService userService;

    /**
     * 获取本校教师账号列表 (校管理员专属)
     */
    @GetMapping("/teachers")
    public Result<List<SysUser>> getTeachers(@RequestParam(required = false) Long schoolId) {
        Long targetSchoolId = SecurityUserContext.isSuperAdmin() ? (schoolId != null ? schoolId : 1L) : SecurityUserContext.getSchoolId();
        List<SysUser> teachers = userService.getTeacherList(targetSchoolId);
        return Result.success(teachers);
    }

    /**
     * 学校管理员开通新教师账号
     */
    @PostMapping("/teacher/create")
    public Result<SysUser> createTeacher(@RequestBody SysUser user) {
        Long targetSchoolId = SecurityUserContext.isSuperAdmin() ? (user.getSchoolId() != null ? user.getSchoolId() : 1L) : SecurityUserContext.getSchoolId();
        user.setSchoolId(targetSchoolId);
        SysUser created = userService.createTeacher(user);
        return Result.success("教师账号开通成功，初始密码为 123456", created);
    }

    /**
     * 冻结 / 启用用户
     */
    @PostMapping("/{userId}/status")
    public Result<Void> toggleStatus(@PathVariable Long userId, @RequestParam Integer status) {
        userService.toggleUserStatus(userId, status);
        return Result.success(status == 1 ? "账号已成功启用" : "账号已成功冻结", null);
    }

    /**
     * 重置密码为 123456
     */
    @PostMapping("/{userId}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long userId) {
        userService.resetPassword(userId);
        return Result.success("密码已成功重置为 123456", null);
    }

    /**
     * 获取教师当前已分配的班级ID列表
     */
    @GetMapping("/teacher/{userId}/classes")
    public Result<List<Long>> getTeacherClassIds(@PathVariable Long userId) {
        return Result.success(userService.getTeacherClassIds(userId));
    }

    /**
     * 为教师分配任教班级
     */
    @PostMapping("/teacher/{userId}/classes")
    public Result<Void> assignTeacherClasses(@PathVariable Long userId, @RequestBody List<Long> classIds) {
        userService.assignTeacherClasses(userId, classIds);
        return Result.success("教师任教班级分配成功！", null);
    }

    @Data
    public static class ChangePasswordDTO {
        private String oldPassword;
        private String newPassword;
    }

    /**
     * 当前登录用户修改个人密码
     */
    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody ChangePasswordDTO dto) {
        Long currentUserId = SecurityUserContext.get().getUserId();
        userService.changePassword(currentUserId, dto.getOldPassword(), dto.getNewPassword());
        return Result.success("密码修改成功，请使用新密码重新登录", null);
    }
}
