package com.campus.notice.controller;

import cn.hutool.crypto.SecureUtil;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.Result;
import com.campus.notice.common.ResultCode;
import com.campus.notice.common.SecurityUserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysUser;
import com.campus.notice.service.ISysClassroomDeviceService;
import com.campus.notice.service.ISysSchoolService;
import com.campus.notice.service.ISysUserService;
import com.campus.notice.service.ISysMenuService;
import com.campus.notice.common.JwtUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台超级管理员专属 - 学校租户全生命周期控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/super")
@RequiredArgsConstructor
public class SuperAdminTenantController {

    private final ISysSchoolService schoolService;
    private final ISysUserService userService;
    private final ISysClassroomDeviceService deviceService;
    private final ISysMenuService menuService;

    @Data
    public static class TenantCreateDTO {
        private String schoolName;
        private String schoolCode;
        private String contactName;
        private String contactPhone;
        private Integer maxDeviceQuota;
        private String adminUsername;
        private String adminPassword;
    }

    /**
     * 获取全平台学校租户列表 (含宏观大屏装机量与在线数)
     */
    @GetMapping("/tenants")
    public Result<List<SysSchool>> getTenants() {
        checkSuperAdmin();
        List<SysSchool> schools = schoolService.list();
        for (SysSchool school : schools) {
            long active = deviceService.count(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getSchoolId, school.getId()));
            long online = deviceService.count(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getSchoolId, school.getId())
                    .eq(SysClassroomDevice::getIsOnline, 1));
            school.setActiveDeviceCount((int) active);
            school.setOnlineDeviceCount((int) online);

            SysUser adminUser = userService.getOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getSchoolId, school.getId())
                    .eq(SysUser::getRole, "SCHOOL_ADMIN")
                    .last("LIMIT 1"));
            if (adminUser != null) {
                school.setAdminUsername(adminUser.getUsername());
            } else {
                SysUser teacherUser = userService.getOne(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getSchoolId, school.getId())
                        .last("LIMIT 1"));
                school.setAdminUsername(teacherUser != null ? teacherUser.getUsername() + "(教师)" : "-");
            }
        }
        return Result.success(schools);
    }

    /**
     * 超级管理员开通新学校租户 (并初始化首位校级管理员)
     */
    @PostMapping("/tenant/create")
    @Transactional(rollbackFor = Exception.class)
    public Result<SysSchool> createTenant(@RequestBody TenantCreateDTO dto) {
        checkSuperAdmin();

        SysSchool exist = schoolService.getBySchoolCode(dto.getSchoolCode());
        if (exist != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该学校代号已存在");
        }

        SysSchool school = new SysSchool();
        school.setSchoolName(dto.getSchoolName());
        school.setSchoolCode(dto.getSchoolCode().trim());
        school.setCurrentAcademicYear("2026-2027");
        school.setContactName(dto.getContactName());
        school.setContactPhone(dto.getContactPhone());
        school.setMaxDeviceQuota(dto.getMaxDeviceQuota() != null ? dto.getMaxDeviceQuota() : 50);
        school.setExpireAt(LocalDateTime.now().plusYears(2));
        school.setStatus(1);
        schoolService.save(school);

        // 初始化校级管理员账号
        String adminUser = dto.getAdminUsername() != null && !dto.getAdminUsername().isBlank() 
                ? dto.getAdminUsername() : "admin_" + dto.getSchoolCode();
        String adminPass = dto.getAdminPassword() != null && !dto.getAdminPassword().isBlank() 
                ? dto.getAdminPassword() : "123456";

        SysUser user = new SysUser();
        user.setSchoolId(school.getId());
        user.setUsername(adminUser);
        user.setPassword(SecureUtil.sha256(adminPass));
        user.setRealName(dto.getContactName() + "(管理员)");
        user.setMobile(dto.getContactPhone());
        user.setRole("SCHOOL_ADMIN");
        user.setStatus(1);
        userService.save(user);

        log.info("[超管开户] 成功开通学校租户 [{}]，并生成管理员账号: {}", school.getSchoolName(), adminUser);
        return Result.success("学校租户开通成功", school);
    }

    /**
     * 调整学校大屏配额上限
     */
    @PostMapping("/tenant/{schoolId}/quota")
    public Result<Void> updateQuota(@PathVariable Long schoolId, @RequestParam Integer quota) {
        checkSuperAdmin();
        schoolService.lambdaUpdate()
                .eq(SysSchool::getId, schoolId)
                .set(SysSchool::getMaxDeviceQuota, quota)
                .update();
        return Result.success("配额修改成功", null);
    }

    /**
     * 切换租户启用/停用状态
     */
    @PostMapping("/tenant/{schoolId}/status")
    public Result<Void> toggleSchoolStatus(@PathVariable Long schoolId, @RequestParam Integer status) {
        checkSuperAdmin();
        schoolService.lambdaUpdate()
                .eq(SysSchool::getId, schoolId)
                .set(SysSchool::getStatus, status)
                .update();
        return Result.success(status == 1 ? "学校租户已启用" : "学校租户已停用", null);
    }

    @Data
    public static class TenantRenewDTO {
        private Integer years;
        private LocalDateTime expireAt;
    }

    /**
     * 超级管理员为学校租户续费授权
     */
    @PostMapping("/tenant/{schoolId}/renew")
    public Result<SysSchool> renewTenant(@PathVariable Long schoolId, @RequestBody TenantRenewDTO dto) {
        checkSuperAdmin();
        SysSchool school = schoolService.getById(schoolId);
        if (school == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学校租户不存在");
        }

        LocalDateTime base = school.getExpireAt() != null && school.getExpireAt().isAfter(LocalDateTime.now())
                ? school.getExpireAt() : LocalDateTime.now();

        if (dto.getYears() != null && dto.getYears() > 0) {
            school.setExpireAt(base.plusYears(dto.getYears()));
        } else if (dto.getExpireAt() != null) {
            school.setExpireAt(dto.getExpireAt());
        } else {
            school.setExpireAt(base.plusYears(1));
        }

        school.setStatus(1);
        schoolService.updateById(school);
        log.info("[超管续费] 学校租户 [{}] 续费成功，新授权截止时间: {}", school.getSchoolName(), school.getExpireAt());
        return Result.success("续费成功", school);
    }

    /**
     * 平台超级管理员一键穿透代管指定学校 (生成该校的代管管理会话)
     */
    @PostMapping("/tenant/{schoolId}/impersonate")
    public Result<Map<String, Object>> impersonateTenant(@PathVariable Long schoolId) {
        checkSuperAdmin();
        SysSchool school = schoolService.getById(schoolId);
        if (school == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学校租户不存在");
        }

        // 查询该学校的校级管理员账号
        SysUser adminUser = userService.getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getSchoolId, schoolId)
                .eq(SysUser::getRole, "SCHOOL_ADMIN")
                .last("LIMIT 1"));

        // 若历史学校暂未生成校管账号，现场为该校自动补充初始化一个管理员账号
        if (adminUser == null) {
            String contactMobile = school.getContactPhone() != null && !school.getContactPhone().isBlank()
                    ? school.getContactPhone().trim() : school.getSchoolCode();
            String autoUsername = "admin_" + contactMobile;

            // 查重保护
            SysUser existU = userService.getOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, autoUsername));
            if (existU != null) {
                autoUsername = "admin_" + school.getId() + "_" + cn.hutool.core.util.RandomUtil.randomString(4).toLowerCase();
            }

            adminUser = new SysUser();
            adminUser.setSchoolId(school.getId());
            adminUser.setUsername(autoUsername);
            adminUser.setPassword(SecureUtil.sha256("123456"));
            adminUser.setRealName((school.getContactName() != null ? school.getContactName() : "学校负责人") + "(校管)");
            adminUser.setMobile(school.getContactPhone());
            adminUser.setRole("SCHOOL_ADMIN");
            adminUser.setStatus(1);
            adminUser.setCreatedAt(LocalDateTime.now());
            adminUser.setUpdatedAt(LocalDateTime.now());
            userService.save(adminUser);
            log.info("[超管穿透] 自动为学校【{}】补充初始化校级管理员账号: {}", school.getSchoolName(), autoUsername);
        }

        // 构建代管会话并签发 Token
        SecurityUserContext.LoginUser loginUser = SecurityUserContext.LoginUser.builder()
                .userId(adminUser.getId())
                .schoolId(school.getId())
                .username(adminUser.getUsername())
                .realName("👑超管代管·" + school.getSchoolName())
                .role("SCHOOL_ADMIN")
                .build();

        String token = JwtUtil.createToken(loginUser);
        List<?> menus = menuService.getMenusByRole("SCHOOL_ADMIN");

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", adminUser.getId());
        result.put("username", adminUser.getUsername());
        result.put("realName", "👑超管代管·" + school.getSchoolName());
        result.put("role", "SCHOOL_ADMIN");
        result.put("schoolId", school.getId());
        result.put("schoolName", school.getSchoolName());
        result.put("expireAt", school.getExpireAt());
        result.put("currentAcademicYear", school.getCurrentAcademicYear());
        result.put("maxDeviceQuota", school.getMaxDeviceQuota());
        result.put("menus", menus);
        result.put("isImpersonated", true);

        log.info("[超管穿透代管] 超级管理员一键进入学校【{} (ID: {})】控制台进行代管", school.getSchoolName(), school.getId());
        return Result.success("已成功进入【" + school.getSchoolName() + "】管理控制台", result);
    }

    private void checkSuperAdmin() {
        if (!SecurityUserContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅平台超级管理员有权执行此操作");
        }
    }
}
