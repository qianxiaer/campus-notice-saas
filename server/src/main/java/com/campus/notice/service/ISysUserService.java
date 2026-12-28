package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.entity.SysUser;

import java.util.List;
import java.util.Map;

/**
 * 统一用户管理服务接口
 */
public interface ISysUserService extends IService<SysUser> {

    /**
     * 统一账号密码登录
     */
    Map<String, Object> login(String username, String password);

    /**
     * 统一账号密码登录 (支持指定学校ID)
     */
    Map<String, Object> login(Long schoolId, String username, String password);

    /**
     * 获取公开的入驻学校列表 (用于登录页选择)
     */
    List<Map<String, Object>> getPublicSchools();

    /**
     * 学校管理员获取本校所有教师列表
     */
    List<SysUser> getTeacherList(Long schoolId);

    /**
     * 开通录入新教师账号
     */
    SysUser createTeacher(SysUser user);

    /**
     * 冻结 / 启用用户账号
     */
    void toggleUserStatus(Long userId, Integer status);

    /**
     * 重置密码为默认初始密码 (123456)
     */
    void resetPassword(Long userId);

    /**
     * 获取教师已分配的班级ID列表
     */
    List<Long> getTeacherClassIds(Long teacherId);

    /**
     * 为教师分配任教班级
     */
    void assignTeacherClasses(Long teacherId, List<Long> classIds);

    /**
     * 个人修改密码
     */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 个人教师自助申请体验开通新学校与教师账号
     */
    Map<String, Object> registerTrialTeacher(com.campus.notice.model.dto.TeacherSelfRegisterDTO dto);
}
