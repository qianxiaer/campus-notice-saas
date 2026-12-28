package com.campus.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.ResultCode;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysClassroomDeviceMapper;
import com.campus.notice.mapper.SysSchoolMapper;
import com.campus.notice.mapper.SysTeacherClassMapper;
import com.campus.notice.mapper.SysTeacherMapper;
import com.campus.notice.model.dto.TeacherLoginDTO;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysTeacher;
import com.campus.notice.model.entity.SysTeacherClass;
import com.campus.notice.model.vo.ClassOptionVO;
import com.campus.notice.model.vo.TeacherInfoVO;
import com.campus.notice.service.ISysTeacherService;
import com.campus.notice.websocket.DeviceSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 教师服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysTeacherServiceImpl extends ServiceImpl<SysTeacherMapper, SysTeacher> implements ISysTeacherService {

    private final SysSchoolMapper schoolMapper;
    private final SysClassMapper classMapper;
    private final SysTeacherClassMapper teacherClassMapper;
    private final SysClassroomDeviceMapper deviceMapper;
    private final DeviceSessionManager sessionManager;

    @Override
    public TeacherInfoVO login(TeacherLoginDTO dto) {
        SysTeacher teacher = null;

        if (dto.getWxOpenid() != null && !dto.getWxOpenid().isBlank()) {
            teacher = getOne(new LambdaQueryWrapper<SysTeacher>()
                    .eq(SysTeacher::getWxOpenid, dto.getWxOpenid()));
        }

        if (teacher == null && dto.getMobile() != null && !dto.getMobile().isBlank()) {
            teacher = getOne(new LambdaQueryWrapper<SysTeacher>()
                    .eq(SysTeacher::getMobile, dto.getMobile()));
        }

        if (teacher == null) {
            // 如果为初次测试，自动生成演示教师账号 (阳光实验示范小学 - 张老师)
            teacher = new SysTeacher();
            teacher.setSchoolId(1L);
            teacher.setRealName("张老师");
            teacher.setMobile(dto.getMobile());
            teacher.setWxOpenid(dto.getWxOpenid());
            teacher.setRole("TEACHER");
            teacher.setStatus(1);
            save(teacher);

            // 默认关联六年级4班 (id: 101)
            SysTeacherClass tc = new SysTeacherClass();
            tc.setSchoolId(1L);
            tc.setTeacherId(teacher.getId());
            tc.setClassId(101L);
            tc.setAcademicYear("2026-2027");
            tc.setRoleType("HEAD");
            tc.setStatus("ACTIVE");
            teacherClassMapper.insert(tc);

            log.info("[教师登录] 初次自动注册测试教师账号 [手机: {}, 姓名: {}]", teacher.getMobile(), teacher.getRealName());
        }

        if (teacher.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该教师账号已被冻结或停用");
        }

        SysSchool school = schoolMapper.selectById(teacher.getSchoolId());

        TeacherInfoVO vo = new TeacherInfoVO();
        vo.setTeacherId(teacher.getId());
        vo.setSchoolId(teacher.getSchoolId());
        vo.setSchoolName(school != null ? school.getSchoolName() : "智慧示范小学");
        vo.setCurrentAcademicYear(school != null ? school.getCurrentAcademicYear() : "2026-2027");
        vo.setRealName(teacher.getRealName());
        vo.setMobile(teacher.getMobile());
        vo.setRole(teacher.getRole());

        // 获取任教班级
        List<ClassOptionVO> classList = getTeacherClasses(teacher.getId(), teacher.getSchoolId());
        vo.setTeachingClasses(classList);

        // 检查是否有待确认班级
        boolean hasPending = classList.stream().anyMatch(c -> "PENDING".equalsIgnoreCase(c.getStatus()));
        vo.setHasPendingClasses(hasPending);

        return vo;
    }

    @Override
    public List<ClassOptionVO> getTeacherClasses(Long teacherId, Long schoolId) {
        List<SysTeacherClass> relations = teacherClassMapper.selectList(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getTeacherId, teacherId)
                .ne(SysTeacherClass::getStatus, "EXPIRED"));

        if (relations.isEmpty()) {
            return List.of();
        }

        List<Long> classIds = relations.stream().map(SysTeacherClass::getClassId).toList();
        Map<Long, SysClass> classMap = classMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(SysClass::getId, c -> c));

        // 查询大屏设备及在线状态
        List<SysClassroomDevice> devices = deviceMapper.selectList(new LambdaQueryWrapper<SysClassroomDevice>()
                .in(SysClassroomDevice::getCurrentClassId, classIds));
        Map<Long, SysClassroomDevice> deviceMap = devices.stream()
                .collect(Collectors.toMap(SysClassroomDevice::getCurrentClassId, d -> d, (k1, k2) -> k1));

        List<ClassOptionVO> list = new ArrayList<>();
        for (SysTeacherClass tc : relations) {
            SysClass c = classMap.get(tc.getClassId());
            if (c != null && c.getIsGraduated() == 0) {
                ClassOptionVO vo = new ClassOptionVO();
                vo.setClassId(c.getId());
                vo.setGradeNum(c.getGradeNum());
                vo.setClassNum(c.getClassNum());
                vo.setDisplayName(c.getDisplayName());
                vo.setRoleType(tc.getRoleType());
                vo.setStatus(tc.getStatus());

                SysClassroomDevice dev = deviceMap.get(c.getId());
                if (dev != null) {
                    vo.setRoomName(dev.getRoomName());
                    boolean online = sessionManager.isDeviceOnline(dev.getDeviceUuid());
                    vo.setIsDeviceOnline(online ? 1 : dev.getIsOnline());
                } else {
                    vo.setRoomName("未绑定物理教室");
                    vo.setIsDeviceOnline(0);
                }
                list.add(vo);
            }
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmFollowUpgrade(Long teacherId, Long schoolId) {
        log.info("[开学向导] 教师 [ID: {}] 确认跟随升学，更新班级关系为 ACTIVE", teacherId);
        teacherClassMapper.update(null, new LambdaUpdateWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getTeacherId, teacherId)
                .eq(SysTeacherClass::getStatus, "PENDING")
                .set(SysTeacherClass::getStatus, "ACTIVE"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTeacherClass(Long teacherId, Long classId, String roleType) {
        SysTeacher teacher = getById(teacherId);
        if (teacher == null) {
            throw new BusinessException(ResultCode.TEACHER_NOT_FOUND);
        }
        SysClass c = classMapper.selectById(classId);
        if (c == null) {
            throw new BusinessException(ResultCode.CLASS_NOT_FOUND);
        }
        SysSchool school = schoolMapper.selectById(teacher.getSchoolId());

        SysTeacherClass exist = teacherClassMapper.selectOne(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getTeacherId, teacherId)
                .eq(SysTeacherClass::getClassId, classId));

        if (exist == null) {
            SysTeacherClass tc = new SysTeacherClass();
            tc.setSchoolId(teacher.getSchoolId());
            tc.setTeacherId(teacherId);
            tc.setClassId(classId);
            tc.setAcademicYear(school != null ? school.getCurrentAcademicYear() : "2026-2027");
            tc.setRoleType(roleType != null ? roleType : "SUBJECT");
            tc.setStatus("ACTIVE");
            teacherClassMapper.insert(tc);
        } else {
            exist.setStatus("ACTIVE");
            if (roleType != null) {
                exist.setRoleType(roleType);
            }
            teacherClassMapper.updateById(exist);
        }
    }
}
