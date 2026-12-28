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
import com.campus.notice.model.dto.AcademicYearUpgradeDTO;
import com.campus.notice.model.dto.BatchInitClassDTO;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysTeacherClass;
import com.campus.notice.service.ISysClassService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 逻辑班级与新学年一键升学轮转服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysClassServiceImpl extends ServiceImpl<SysClassMapper, SysClass> implements ISysClassService {

    private final SysSchoolMapper schoolMapper;
    private final SysTeacherClassMapper teacherClassMapper;
    private final SysClassroomDeviceMapper deviceMapper;

    @Override
    public List<SysClass> getActiveClasses(Long schoolId) {
        return list(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getSchoolId, schoolId)
                .eq(SysClass::getIsGraduated, 0)
                .orderByAsc(SysClass::getGradeNum)
                .orderByAsc(SysClass::getClassNum));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upgradeAcademicYear(AcademicYearUpgradeDTO dto) {
        Long schoolId = dto.getSchoolId();
        SysSchool school = schoolMapper.selectById(schoolId);
        if (school == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学校租户不存在");
        }

        log.info("[学年轮转] 开始为学校 [{}] 执行新学年一键升学: 当前学年 -> {}", school.getSchoolName(), dto.getNewAcademicYear());

        // 1. 查询所有在读未毕业班级
        List<SysClass> activeClasses = list(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getSchoolId, schoolId)
                .eq(SysClass::getIsGraduated, 0));

        int maxGrade = dto.getGraduationGrade() != null ? dto.getGraduationGrade() : 6;

        String archiveYear = (school.getCurrentAcademicYear() != null && !school.getCurrentAcademicYear().isBlank())
                ? school.getCurrentAcademicYear() : "2026-2027";

        for (SysClass c : activeClasses) {
            int currentGrade = c.getGradeNum();
            if (currentGrade >= maxGrade) {
                // 毕业年级: 标记归档毕业，按规范打上 "{学年}-归档-{年级班名}" 标识
                c.setIsGraduated(1);
                c.setDisplayName(archiveYear + "-归档-" + formatGradeName(currentGrade) + c.getClassNum() + "班");
                updateById(c);

                // 解除大屏设备与已毕业班级的绑定
                deviceMapper.update(null, new LambdaUpdateWrapper<SysClassroomDevice>()
                        .eq(SysClassroomDevice::getCurrentClassId, c.getId())
                        .set(SysClassroomDevice::getCurrentClassId, null));
                log.info("[学年轮转] 班级 [{}] 已达到毕业年级，已自动归档并释放教室大屏", c.getDisplayName());
            } else {
                // 升级至下一年级
                int nextGrade = currentGrade + 1;
                c.setGradeNum(nextGrade);
                c.setDisplayName(formatGradeName(nextGrade) + c.getClassNum() + "班");
                updateById(c);
                log.info("[学年轮转] 班级升学: 原 {} 年级 -> 升至 {}", currentGrade, c.getDisplayName());
            }
        }

        // 2. 将全校教师的历史任教关系置为 EXPIRED (旧学年任课关系自动归档封存，新学年重新配置)
        teacherClassMapper.update(null, new LambdaUpdateWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getSchoolId, schoolId)
                .eq(SysTeacherClass::getStatus, "ACTIVE")
                .set(SysTeacherClass::getStatus, "EXPIRED"));

        // 3. 更新学校当前运行学年
        school.setCurrentAcademicYear(dto.getNewAcademicYear());
        schoolMapper.updateById(school);

        log.info("[学年轮转] 学校 [{}] 新学年升学轮转全部完成！", school.getSchoolName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysClass createClass(SysClass sysClass) {
        if (sysClass.getSchoolId() == null || sysClass.getSchoolId() <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所属学校不能为空");
        }
        if (sysClass.getGradeNum() == null || sysClass.getClassNum() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "年级与班级序号不能为空");
        }

        // 检查同一学校下在读班级是否重复
        long exist = count(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getSchoolId, sysClass.getSchoolId())
                .eq(SysClass::getGradeNum, sysClass.getGradeNum())
                .eq(SysClass::getClassNum, sysClass.getClassNum())
                .eq(SysClass::getIsGraduated, 0));
        if (exist > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "该学校已存在 " + formatGradeName(sysClass.getGradeNum()) + sysClass.getClassNum() + "班");
        }

        if (sysClass.getDisplayName() == null || sysClass.getDisplayName().isBlank()) {
            sysClass.setDisplayName(formatGradeName(sysClass.getGradeNum()) + sysClass.getClassNum() + "班");
        }
        if (sysClass.getEnrollmentYear() == null) {
            sysClass.setEnrollmentYear(java.time.LocalDate.now().getYear());
        }
        sysClass.setIsGraduated(0);
        save(sysClass);
        log.info("[班级创建] 学校 [ID: {}] 成功创建班级: {}", sysClass.getSchoolId(), sysClass.getDisplayName());
        return sysClass;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysClass updateClass(SysClass sysClass) {
        if (sysClass.getId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "班级ID不能为空");
        }
        SysClass old = getById(sysClass.getId());
        if (old == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "班级不存在");
        }

        // 若修改了年级或班号，检查是否冲突
        if (sysClass.getGradeNum() != null && sysClass.getClassNum() != null) {
            long exist = count(new LambdaQueryWrapper<SysClass>()
                    .eq(SysClass::getSchoolId, old.getSchoolId())
                    .eq(SysClass::getGradeNum, sysClass.getGradeNum())
                    .eq(SysClass::getClassNum, sysClass.getClassNum())
                    .eq(SysClass::getIsGraduated, 0)
                    .ne(SysClass::getId, sysClass.getId()));
            if (exist > 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "已存在相同年级与序号的在读班级");
            }
        }

        updateById(sysClass);
        log.info("[班级修改] 班级 [ID: {}] 更新完成", sysClass.getId());
        return getById(sysClass.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long id) {
        SysClass sysClass = getById(id);
        if (sysClass == null) {
            return;
        }

        // 检查是否有大屏设备正在绑定此班级
        Long bindCount = deviceMapper.selectCount(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getCurrentClassId, id));
        if (bindCount != null && bindCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "【" + sysClass.getDisplayName() + "】当前已与教室大屏绑定入驻，请先在空间/大屏管理中解绑后再删除");
        }

        // 解除与老师的历史任教关联
        teacherClassMapper.delete(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getClassId, id));

        removeById(id);
        log.info("[班级删除] 成功删除班级 [ID: {}, 名称: {}]", id, sysClass.getDisplayName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchInitClasses(BatchInitClassDTO dto) {
        if (dto == null || dto.getSchoolId() == null || dto.getSchoolId() <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所属学校不能为空");
        }
        Long schoolId = dto.getSchoolId();
        int curYear = dto.getBaseYear() != null ? dto.getBaseYear() : java.time.LocalDate.now().getYear();

        // 1. 若前端传入了个性化年级班级数明细 (gradeConfigs)
        if (dto.getGradeConfigs() != null && !dto.getGradeConfigs().isEmpty()) {
            int createdCount = 0;
            for (BatchInitClassDTO.GradeClassItemDTO item : dto.getGradeConfigs()) {
                if (item.getGradeNum() == null || item.getClassCount() == null || item.getClassCount() <= 0) {
                    continue;
                }
                int grade = item.getGradeNum();
                int count = Math.min(item.getClassCount(), 30); // 单年级上限 30 个班
                for (int classNum = 1; classNum <= count; classNum++) {
                    SysClass existClass = getOne(new LambdaQueryWrapper<SysClass>()
                            .eq(SysClass::getSchoolId, schoolId)
                            .eq(SysClass::getGradeNum, grade)
                            .eq(SysClass::getClassNum, classNum)
                            .eq(SysClass::getIsGraduated, 0));
                    if (existClass == null) {
                        SysClass c = new SysClass();
                        c.setSchoolId(schoolId);
                        c.setGradeNum(grade);
                        c.setClassNum(classNum);
                        c.setEnrollmentYear(curYear);
                        c.setDisplayName(formatGradeName(grade) + classNum + "班");
                        c.setIsGraduated(0);
                        save(c);
                        createdCount++;
                    } else {
                        existClass.setDisplayName(formatGradeName(grade) + classNum + "班");
                        existClass.setEnrollmentYear(curYear);
                        updateById(existClass);
                    }
                }
            }
            log.info("[批量初始化班级] 学校 [ID: {}] 按年级明细成功批量生成/校准班级: {} 个", schoolId, createdCount);
            return createdCount;
        }

        // 2. 兼容旧模式：按学制统一班级数生成
        return batchInitClasses(schoolId, dto.getSchoolType(), dto.getClassesPerGrade(), dto.getBaseYear());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchInitClasses(Long schoolId, String schoolType, Integer classesPerGrade, Integer baseYear) {
        if (schoolId == null || schoolId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所属学校不能为空");
        }
        int count = classesPerGrade != null && classesPerGrade > 0 ? classesPerGrade : 4;
        int curYear = baseYear != null ? baseYear : java.time.LocalDate.now().getYear();

        int startGrade = 1;
        int endGrade = 6;
        if ("JUNIOR".equalsIgnoreCase(schoolType)) {
            startGrade = 7;
            endGrade = 9;
        } else if ("SENIOR".equalsIgnoreCase(schoolType)) {
            startGrade = 10;
            endGrade = 12;
        }

        int createdCount = 0;
        for (int grade = startGrade; grade <= endGrade; grade++) {
            for (int classNum = 1; classNum <= count; classNum++) {
                SysClass existClass = getOne(new LambdaQueryWrapper<SysClass>()
                        .eq(SysClass::getSchoolId, schoolId)
                        .eq(SysClass::getGradeNum, grade)
                        .eq(SysClass::getClassNum, classNum)
                        .eq(SysClass::getIsGraduated, 0));
                if (existClass == null) {
                    SysClass c = new SysClass();
                    c.setSchoolId(schoolId);
                    c.setGradeNum(grade);
                    c.setClassNum(classNum);
                    c.setEnrollmentYear(curYear);
                    c.setDisplayName(formatGradeName(grade) + classNum + "班");
                    c.setIsGraduated(0);
                    save(c);
                    createdCount++;
                } else {
                    // 若已存在在读班级，自动规范其显示名称与年份，消除历史脏数据
                    existClass.setDisplayName(formatGradeName(grade) + classNum + "班");
                    existClass.setEnrollmentYear(curYear);
                    updateById(existClass);
                }
            }
        }

        log.info("[批量初始化班级] 学校 [ID: {}] 成功批量生成/校准班级", schoolId);
        return createdCount;
    }

    public static String formatGradeName(Integer grade) {
        if (grade == null) return "";
        return switch (grade) {
            case 1 -> "一年级";
            case 2 -> "二年级";
            case 3 -> "三年级";
            case 4 -> "四年级";
            case 5 -> "五年级";
            case 6 -> "六年级";
            case 7 -> "七年级";
            case 8 -> "八年级";
            case 9 -> "九年级";
            case 10 -> "高一年级";
            case 11 -> "高二年级";
            case 12 -> "高三年级";
            default -> grade + "年级";
        };
    }

    /**
     * 系统自愈：校准已毕业归档班级显示名称，确保统一具备 "{学年}-归档-{年级班名}" 规范标识
     */
    @jakarta.annotation.PostConstruct
    public void cleanLegacyGraduatedClassNames() {
        try {
            List<SysClass> classes = list(new LambdaQueryWrapper<SysClass>()
                    .eq(SysClass::getIsGraduated, 1));
            for (SysClass c : classes) {
                if (c.getGradeNum() != null && c.getClassNum() != null) {
                    String baseName = formatGradeName(c.getGradeNum()) + c.getClassNum() + "班";
                    // 若当前名称不包含 "-归档-"，补齐规范学年归档名称
                    if (c.getDisplayName() == null || !c.getDisplayName().contains("-归档-")) {
                        int gradYear = c.getUpdatedAt() != null ? c.getUpdatedAt().getYear()
                                : (c.getEnrollmentYear() != null ? c.getEnrollmentYear() + 6 : 2026);
                        String archiveYear = gradYear + "-" + (gradYear + 1);
                        String cleanName = archiveYear + "-归档-" + baseName;
                        c.setDisplayName(cleanName);
                        updateById(c);
                        log.info("[数据自愈] 成功校准历史毕业班级名称: 班级ID [{}] -> {}", c.getId(), cleanName);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[数据自愈] 校准历史毕业班级名称异常: {}", e.getMessage());
        }
    }
}
