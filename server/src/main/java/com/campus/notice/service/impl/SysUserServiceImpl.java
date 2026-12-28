package com.campus.notice.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.JwtUtil;
import com.campus.notice.common.ResultCode;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysSchoolMapper;
import com.campus.notice.mapper.SysTeacherClassMapper;
import com.campus.notice.mapper.SysUserMapper;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysTeacherClass;
import com.campus.notice.model.entity.SysUser;
import com.campus.notice.service.ISysMenuService;
import com.campus.notice.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统一用户管理服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {

    private final SysSchoolMapper schoolMapper;
    private final ISysMenuService menuService;
    private final SysTeacherClassMapper teacherClassMapper;
    private final SysClassMapper classMapper;

    @Override
    public List<Map<String, Object>> getPublicSchools() {
        return schoolMapper.selectList(new LambdaQueryWrapper<SysSchool>()
                .eq(SysSchool::getStatus, 1)
                .orderByAsc(SysSchool::getId))
                .stream()
                .map(s -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", s.getId());
                    map.put("schoolName", s.getSchoolName());
                    map.put("schoolCode", s.getSchoolCode());
                    map.put("currentAcademicYear", s.getCurrentAcademicYear() != null ? s.getCurrentAcademicYear() : "2026-2027");
                    map.put("maxDeviceQuota", s.getMaxDeviceQuota());
                    map.put("expireAt", s.getExpireAt());
                    return map;
                })
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> login(String username, String password) {
        return login(null, username, password);
    }

    @Override
    public Map<String, Object> login(Long schoolId, String username, String password) {
        if (username == null || username.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请输入登录账号");
        }
        String cleanUsername = username.trim();

        SysUser user = null;
        // 1. 若是 superadmin 或明确选了“平台运营总台” (schoolId = 0)
        if ("superadmin".equalsIgnoreCase(cleanUsername) || (schoolId != null && schoolId == 0L)) {
            user = getOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, cleanUsername)
                    .eq(SysUser::getSchoolId, 0L));
            if (user == null && "superadmin".equalsIgnoreCase(cleanUsername)) {
                user = getOne(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, cleanUsername));
            }
        } else if (schoolId != null && schoolId > 0) {
            // 2. 指定了具体学校：租户精准匹配
            user = getOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getSchoolId, schoolId)
                    .eq(SysUser::getUsername, cleanUsername));
        } else {
            // 3. 前端未指定学校：自动识别是否全局唯一，若有同名则提示选校
            List<SysUser> matchedUsers = list(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, cleanUsername));
            if (matchedUsers.isEmpty()) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "账号不存在");
            } else if (matchedUsers.size() == 1) {
                user = matchedUsers.get(0);
            } else {
                throw new BusinessException(ResultCode.BAD_REQUEST, "检测到多个学校存在同名账号，请在上方选择所属学校后重试");
            }
        }

        if (user == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账号不存在或学校选择错误");
        }

        // 校验密码
        String pwdHash = SecureUtil.sha256(password.trim());
        if (!pwdHash.equalsIgnoreCase(user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "密码错误，请重新输入");
        }

        if (user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该账号已被冻结停用，请联系管理员");
        }

        // 构建 LoginUser 并生成 JWT
        SecurityUserContext.LoginUser loginUser = SecurityUserContext.LoginUser.builder()
                .userId(user.getId())
                .schoolId(user.getSchoolId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .build();

        String token = JwtUtil.createToken(loginUser);

        // 获取学校信息
        String schoolName = "平台运营总台";
        LocalDateTime expireAt = null;
        String currentAcademicYear = "2026-2027";
        Integer maxDeviceQuota = 50;
        if (user.getSchoolId() != null && user.getSchoolId() > 0) {
            SysSchool school = schoolMapper.selectById(user.getSchoolId());
            if (school != null) {
                schoolName = school.getSchoolName();
                expireAt = school.getExpireAt();
                if (school.getCurrentAcademicYear() != null) {
                    currentAcademicYear = school.getCurrentAcademicYear();
                }
                if (school.getMaxDeviceQuota() != null) {
                    maxDeviceQuota = school.getMaxDeviceQuota();
                }
            }
        }

        // 查询该角色拥有的动态菜单
        List<?> menus = menuService.getMenusByRole(user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        result.put("schoolId", user.getSchoolId());
        result.put("schoolName", schoolName);
        result.put("expireAt", expireAt);
        result.put("currentAcademicYear", currentAcademicYear);
        result.put("maxDeviceQuota", maxDeviceQuota);
        result.put("menus", menus);

        log.info("[用户登录] 用户 [{}] 登录成功，角色: {}, 学校: {} (ID: {})",
                user.getUsername(), user.getRole(), schoolName, user.getSchoolId());
        return result;
    }

    @Override
    public List<SysUser> getTeacherList(Long schoolId) {
        List<SysUser> teachers = list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getSchoolId, schoolId)
                .eq(SysUser::getRole, "TEACHER")
                .orderByDesc(SysUser::getCreatedAt));
        if (teachers.isEmpty()) {
            return teachers;
        }

        List<Long> teacherIds = teachers.stream().map(SysUser::getId).toList();
        List<SysTeacherClass> relations = teacherClassMapper.selectList(new LambdaQueryWrapper<SysTeacherClass>()
                .in(SysTeacherClass::getTeacherId, teacherIds)
                .ne(SysTeacherClass::getStatus, "EXPIRED"));

        if (!relations.isEmpty()) {
            List<Long> classIds = relations.stream().map(SysTeacherClass::getClassId).distinct().toList();
            // 只查询在读（未毕业）的有效当前班级
            List<SysClass> activeClasses = classMapper.selectList(new LambdaQueryWrapper<SysClass>()
                    .in(SysClass::getId, classIds)
                    .eq(SysClass::getIsGraduated, 0));
            Map<Long, String> classNameMap = activeClasses.stream()
                    .collect(Collectors.toMap(SysClass::getId, SysClass::getDisplayName, (k1, k2) -> k1));

            Map<Long, List<String>> teacherClassesMap = new HashMap<>();
            for (SysTeacherClass r : relations) {
                String cName = classNameMap.get(r.getClassId());
                if (cName != null) {
                    teacherClassesMap.computeIfAbsent(r.getTeacherId(), k -> new ArrayList<>()).add(cName);
                }
            }
            for (SysUser t : teachers) {
                t.setAssignedClassNames(teacherClassesMap.getOrDefault(t.getId(), new ArrayList<>()));
            }
        }
        return teachers;
    }

    @Override
    public List<Long> getTeacherClassIds(Long teacherId) {
        List<SysTeacherClass> relations = teacherClassMapper.selectList(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getTeacherId, teacherId)
                .ne(SysTeacherClass::getStatus, "EXPIRED"));
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> classIds = relations.stream().map(SysTeacherClass::getClassId).distinct().toList();
        return classMapper.selectList(new LambdaQueryWrapper<SysClass>()
                .in(SysClass::getId, classIds)
                .eq(SysClass::getIsGraduated, 0))
                .stream()
                .map(SysClass::getId)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignTeacherClasses(Long teacherId, List<Long> classIds) {
        SysUser teacher = getById(teacherId);
        if (teacher == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "教师不存在");
        }

        // 删除历史分配关系
        teacherClassMapper.delete(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getTeacherId, teacherId));

        if (classIds != null && !classIds.isEmpty()) {
            SysSchool school = schoolMapper.selectById(teacher.getSchoolId());
            String year = school != null ? school.getCurrentAcademicYear() : "2026-2027";
            for (Long cId : classIds) {
                SysTeacherClass tc = new SysTeacherClass();
                tc.setSchoolId(teacher.getSchoolId());
                tc.setTeacherId(teacherId);
                tc.setClassId(cId);
                tc.setAcademicYear(year);
                tc.setRoleType("SUBJECT");
                tc.setStatus("ACTIVE");
                teacherClassMapper.insert(tc);
            }
        }
        log.info("[教师分班] 成功为教师 [ID: {}, 姓名: {}] 分配班级数量: {}",
                teacherId, teacher.getRealName(), classIds != null ? classIds.size() : 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser createTeacher(SysUser user) {
        // 检查用户名在当前学校租户下的唯一性
        SysUser exist = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getSchoolId, user.getSchoolId())
                .eq(SysUser::getUsername, user.getUsername()));
        if (exist != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "本校已存在相同登录账号，请更换账号名称");
        }

        // 默认密码: 123456
        user.setPassword(SecureUtil.sha256("123456"));
        user.setRole("TEACHER");
        user.setStatus(1);
        save(user);

        log.info("[教师开户] 成功为学校 [ID: {}] 开通教师账号 [账号: {}, 姓名: {}, 工号: {}]",
                user.getSchoolId(), user.getUsername(), user.getRealName(), user.getTeacherNo());
        return user;
    }

    @Override
    public void toggleUserStatus(Long userId, Integer status) {
        lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getStatus, status)
                .update();
        log.info("[账号状态] 用户 [ID: {}] 状态切换为: {}", userId, status == 1 ? "正常" : "冻结");
    }

    @Override
    public void resetPassword(Long userId) {
        lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getPassword, SecureUtil.sha256("123456"))
                .update();
        log.info("[重置密码] 用户 [ID: {}] 密码已重置为初始密码 123456", userId);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        if (oldPassword == null || oldPassword.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请输入原密码");
        }
        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码长度不能少于6位");
        }
        SysUser user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }

        String oldHash = SecureUtil.sha256(oldPassword.trim());
        if (!oldHash.equalsIgnoreCase(user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码输入不正确，请重新输入");
        }

        String newHash = SecureUtil.sha256(newPassword.trim());
        if (oldHash.equalsIgnoreCase(newHash)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码不能与原密码相同");
        }

        user.setPassword(newHash);
        updateById(user);
        log.info("[修改密码] 用户 [ID: {}, 账号: {}] 成功修改个人密码", userId, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> registerTrialTeacher(com.campus.notice.model.dto.TeacherSelfRegisterDTO dto) {
        String cleanSchoolName = dto.getSchoolName().trim();
        String mobile = dto.getMobile().trim();
        String realName = dto.getRealName().trim();
        String password = dto.getPassword().trim();

        // 1. 核心安全防重校验：若系统中已存在同名学校，严格拦截并提示联系校管
        SysSchool existSchool = schoolMapper.selectOne(new LambdaQueryWrapper<SysSchool>()
                .eq(SysSchool::getSchoolName, cleanSchoolName));
        if (existSchool != null) {
            String tip = String.format("【%s】已在系统中入驻开通！为避免学校数据混乱，请直接联系本校系统管理员为您分配教师账号", cleanSchoolName);
            if (existSchool.getContactPhone() != null && !existSchool.getContactPhone().isBlank()) {
                tip += String.format("（本校联系电话：%s）", existSchool.getContactPhone());
            }
            throw new BusinessException(ResultCode.BAD_REQUEST, tip);
        }

        // 2. 账号/手机号全局查重
        SysUser existUser = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, mobile));
        if (existUser != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该手机号已在系统中注册过，请直接使用该手机号登录");
        }

        // 3. 自动创建新学校租户 (SysSchool)
        SysSchool school = new SysSchool();
        school.setSchoolName(cleanSchoolName);
        String schoolCode = "TRIAL-" + cn.hutool.core.util.RandomUtil.randomString(6).toUpperCase();
        school.setSchoolCode(schoolCode);
        school.setCurrentAcademicYear("2026-2027");
        school.setContactName(realName);
        school.setContactPhone(mobile);
        school.setMaxDeviceQuota(5); // 赠送 5 台大屏免费体验额度
        school.setExpireAt(LocalDateTime.now().plusYears(1)); // 赠送 1 年体验期
        school.setStatus(1);
        school.setCreatedAt(LocalDateTime.now());
        school.setUpdatedAt(LocalDateTime.now());
        schoolMapper.insert(school);

        // 4. 自动创建首位教师账号 (SysUser)
        SysUser teacherUser = new SysUser();
        teacherUser.setSchoolId(school.getId());
        teacherUser.setUsername(mobile);
        teacherUser.setRealName(realName);
        teacherUser.setPassword(SecureUtil.sha256(password));
        teacherUser.setRole("TEACHER");
        teacherUser.setMobile(mobile);
        teacherUser.setTeacherNo("T001");
        teacherUser.setStatus(1);
        teacherUser.setCreatedAt(LocalDateTime.now());
        teacherUser.setUpdatedAt(LocalDateTime.now());
        save(teacherUser);

        // 4.2 同步自动创建该学校的校级管理员账号 (SCHOOL_ADMIN，供管理后台登录/超管代管备用)
        String adminUsername = "admin_" + mobile;
        SysUser existAdmin = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, adminUsername));
        if (existAdmin == null) {
            SysUser adminUser = new SysUser();
            adminUser.setSchoolId(school.getId());
            adminUser.setUsername(adminUsername);
            adminUser.setRealName(realName + "(校管)");
            adminUser.setPassword(SecureUtil.sha256(password));
            adminUser.setRole("SCHOOL_ADMIN");
            adminUser.setMobile(mobile);
            adminUser.setStatus(1);
            adminUser.setCreatedAt(LocalDateTime.now());
            adminUser.setUpdatedAt(LocalDateTime.now());
            save(adminUser);
            log.info("[个人教师自助体验注册] 同步创建校级管理员账号【{}】，密码与教师密码一致", adminUsername);
        }

        // 5. 自动为新学校初始化体验班级并关联至该教师
        String className = (dto.getClassName() != null && !dto.getClassName().isBlank()) ? dto.getClassName().trim() : "三年级1班";
        SysClass sysClass = new SysClass();
        sysClass.setSchoolId(school.getId());
        int gradeNum = 3;
        int classNum = 1;
        if (className.contains("一年级") || className.startsWith("1")) gradeNum = 1;
        else if (className.contains("二年级") || className.startsWith("2")) gradeNum = 2;
        else if (className.contains("三年级") || className.startsWith("3")) gradeNum = 3;
        else if (className.contains("四年级") || className.startsWith("4")) gradeNum = 4;
        else if (className.contains("五年级") || className.startsWith("5")) gradeNum = 5;
        else if (className.contains("六年级") || className.startsWith("6")) gradeNum = 6;
        sysClass.setEnrollmentYear(2026 - gradeNum + 1);
        sysClass.setGradeNum(gradeNum);
        sysClass.setClassNum(classNum);
        sysClass.setDisplayName(className);
        sysClass.setIsGraduated(0);
        sysClass.setCreatedAt(LocalDateTime.now());
        sysClass.setUpdatedAt(LocalDateTime.now());
        classMapper.insert(sysClass);

        SysTeacherClass tc = new SysTeacherClass();
        tc.setSchoolId(school.getId());
        tc.setTeacherId(teacherUser.getId());
        tc.setClassId(sysClass.getId());
        tc.setAcademicYear("2026-2027");
        tc.setRoleType("HEAD");
        tc.setStatus("ACTIVE");
        tc.setCreatedAt(LocalDateTime.now());
        tc.setUpdatedAt(LocalDateTime.now());
        teacherClassMapper.insert(tc);

        log.info("[个人教师自助体验注册] 成功为学校【{}】开通教师账号【{} (手机: {})】，绑定班级【{}】",
                cleanSchoolName, realName, mobile, className);

        Map<String, Object> result = new HashMap<>();
        result.put("schoolId", school.getId());
        result.put("schoolName", school.getSchoolName());
        result.put("username", teacherUser.getUsername());
        result.put("realName", teacherUser.getRealName());
        result.put("className", sysClass.getDisplayName());
        return result;
    }
}
