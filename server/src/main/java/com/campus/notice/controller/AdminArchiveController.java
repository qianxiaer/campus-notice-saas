package com.campus.notice.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.mapper.NoticeAckMapper;
import com.campus.notice.mapper.NoticeRecordMapper;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysTeacherClassMapper;
import com.campus.notice.mapper.SysUserMapper;
import com.campus.notice.model.entity.NoticeAck;
import com.campus.notice.model.entity.NoticeRecord;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysTeacherClass;
import com.campus.notice.model.entity.SysUser;
import com.campus.notice.model.vo.ArchiveStatsVO;
import com.campus.notice.model.vo.ExpiredTeacherClassVO;
import com.campus.notice.model.vo.GraduatedClassVO;
import com.campus.notice.model.vo.NoticeDetailVO;
import com.campus.notice.service.INoticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 校级历史归档与档案查阅控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/archive")
@RequiredArgsConstructor
public class AdminArchiveController {

    private final SysClassMapper classMapper;
    private final SysTeacherClassMapper teacherClassMapper;
    private final SysUserMapper userMapper;
    private final NoticeRecordMapper noticeRecordMapper;
    private final NoticeAckMapper ackMapper;
    private final INoticeService noticeService;

    /**
     * 获取归档数据统计概览
     */
    @GetMapping("/stats")
    public Result<ArchiveStatsVO> getArchiveStats(@RequestParam(required = false) Long schoolId) {
        Long targetSchoolId = resolveSchoolId(schoolId);

        // 1. 已毕业班级总数
        Long gradCount = classMapper.selectCount(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getSchoolId, targetSchoolId)
                .eq(SysClass::getIsGraduated, 1));

        // 2. 封存任教关系总数
        Long expiredTcCount = teacherClassMapper.selectCount(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getSchoolId, targetSchoolId)
                .eq(SysTeacherClass::getStatus, "EXPIRED"));

        // 3. 涵盖历史学年数
        List<SysTeacherClass> list = teacherClassMapper.selectList(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getSchoolId, targetSchoolId)
                .select(SysTeacherClass::getAcademicYear));
        long yearsCount = list.stream()
                .map(SysTeacherClass::getAcademicYear)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        // 4. 历史发信留痕总数
        Long noticeCount = noticeRecordMapper.selectCount(new LambdaQueryWrapper<NoticeRecord>()
                .eq(NoticeRecord::getSchoolId, targetSchoolId));

        ArchiveStatsVO vo = new ArchiveStatsVO();
        vo.setGraduatedClassCount(gradCount != null ? gradCount.intValue() : 0);
        vo.setExpiredTeacherRelationCount(expiredTcCount != null ? expiredTcCount.intValue() : 0);
        vo.setAcademicYearCount((int) yearsCount);
        vo.setArchivedNoticeCount(noticeCount != null ? noticeCount.intValue() : 0);

        return Result.success(vo);
    }

    /**
     * 查询历届已毕业归档班级名录
     */
    @GetMapping("/classes")
    public Result<List<GraduatedClassVO>> getArchivedClasses(
            @RequestParam(required = false) Long schoolId,
            @RequestParam(required = false) Integer enrollmentYear,
            @RequestParam(required = false) String keyword) {

        Long targetSchoolId = resolveSchoolId(schoolId);

        LambdaQueryWrapper<SysClass> query = new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getSchoolId, targetSchoolId)
                .eq(SysClass::getIsGraduated, 1)
                .orderByDesc(SysClass::getUpdatedAt)
                .orderByDesc(SysClass::getEnrollmentYear);

        if (enrollmentYear != null && enrollmentYear > 0) {
            query.eq(SysClass::getEnrollmentYear, enrollmentYear);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.like(SysClass::getDisplayName, keyword.trim());
        }

        List<SysClass> classes = classMapper.selectList(query);
        List<GraduatedClassVO> voList = classes.stream().map(c -> {
            GraduatedClassVO vo = new GraduatedClassVO();
            vo.setId(c.getId());
            vo.setSchoolId(c.getSchoolId());
            vo.setGradeNum(c.getGradeNum());
            vo.setClassNum(c.getClassNum());
            vo.setDisplayName(c.getDisplayName());
            vo.setEnrollmentYear(c.getEnrollmentYear());
            // 推导毕业年份 (通常小学为入学+6，初中+3，若更新时间存在以更新年份为准)
            int gradYear = c.getUpdatedAt() != null ? c.getUpdatedAt().getYear()
                    : (c.getEnrollmentYear() != null ? c.getEnrollmentYear() + 6 : 2026);
            vo.setGraduatedYear(gradYear);
            vo.setArchivedAt(c.getUpdatedAt() != null ? c.getUpdatedAt() : c.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());

        return Result.success(voList);
    }

    /**
     * 查询历任教师任课归档档案
     */
    @GetMapping("/teachers")
    public Result<List<ExpiredTeacherClassVO>> getArchivedTeachers(
            @RequestParam(required = false) Long schoolId,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String keyword) {

        Long targetSchoolId = resolveSchoolId(schoolId);

        LambdaQueryWrapper<SysTeacherClass> query = new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getSchoolId, targetSchoolId)
                .eq(SysTeacherClass::getStatus, "EXPIRED")
                .orderByDesc(SysTeacherClass::getAcademicYear)
                .orderByDesc(SysTeacherClass::getId);

        if (academicYear != null && !academicYear.isBlank() && !"ALL".equalsIgnoreCase(academicYear)) {
            query.eq(SysTeacherClass::getAcademicYear, academicYear.trim());
        }

        List<SysTeacherClass> relations = teacherClassMapper.selectList(query);
        if (relations.isEmpty()) {
            return Result.success(List.of());
        }

        // 批量查询教师用户信息
        List<Long> teacherIds = relations.stream().map(SysTeacherClass::getTeacherId).distinct().toList();
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (k1, k2) -> k1));

        // 批量查询班级名称
        List<Long> classIds = relations.stream().map(SysTeacherClass::getClassId).distinct().toList();
        Map<Long, SysClass> classMap = classMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(SysClass::getId, c -> c, (k1, k2) -> k1));

        List<ExpiredTeacherClassVO> voList = new ArrayList<>();
        String kw = keyword != null ? keyword.trim().toLowerCase() : "";

        for (SysTeacherClass r : relations) {
            SysUser u = userMap.get(r.getTeacherId());
            SysClass c = classMap.get(r.getClassId());

            String teacherName = u != null ? u.getRealName() : "原任课教师";
            String teacherMobile = u != null ? u.getMobile() : "-";
            String className = c != null ? c.getDisplayName() : "已归档班级";

            if (!kw.isEmpty()) {
                boolean matchName = teacherName.toLowerCase().contains(kw);
                boolean matchClass = className.toLowerCase().contains(kw);
                boolean matchMobile = teacherMobile.contains(kw);
                if (!matchName && !matchClass && !matchMobile) {
                    continue;
                }
            }

            ExpiredTeacherClassVO vo = new ExpiredTeacherClassVO();
            vo.setId(r.getId());
            vo.setSchoolId(r.getSchoolId());
            vo.setTeacherId(r.getTeacherId());
            vo.setTeacherName(teacherName);
            vo.setTeacherMobile(teacherMobile);
            vo.setClassId(r.getClassId());
            vo.setClassName(className);
            vo.setGradeNum(c != null ? c.getGradeNum() : null);
            vo.setClassNum(c != null ? c.getClassNum() : null);
            vo.setAcademicYear(r.getAcademicYear() != null ? r.getAcademicYear() : "历史学年");
            vo.setRoleType(r.getRoleType());
            vo.setStatus(r.getStatus());
            vo.setCreatedAt(r.getCreatedAt());

            voList.add(vo);
        }

        return Result.success(voList);
    }

    /**
     * 获取历史归档学年下拉选项列表
     */
    @GetMapping("/academic-years")
    public Result<List<String>> getArchivedAcademicYears(@RequestParam(required = false) Long schoolId) {
        Long targetSchoolId = resolveSchoolId(schoolId);
        List<SysTeacherClass> list = teacherClassMapper.selectList(new LambdaQueryWrapper<SysTeacherClass>()
                .eq(SysTeacherClass::getSchoolId, targetSchoolId)
                .select(SysTeacherClass::getAcademicYear));

        Set<String> years = list.stream()
                .map(SysTeacherClass::getAcademicYear)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(TreeSet::new));

        // 补充常见历史学年方便快速检索
        if (years.isEmpty()) {
            years.add("2026-2027");
        }

        return Result.success(new ArrayList<>(years));
    }

    /**
     * 查询历史归档发信留痕档案 (支持按教师、班级、学年、关键字组合检索)
     */
    @GetMapping("/notices")
    public Result<List<NoticeDetailVO>> getArchivedNotices(
            @RequestParam(required = false) Long schoolId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String keyword) {

        Long targetSchoolId = resolveSchoolId(schoolId);

        LambdaQueryWrapper<NoticeRecord> query = new LambdaQueryWrapper<NoticeRecord>()
                .eq(NoticeRecord::getSchoolId, targetSchoolId)
                .orderByDesc(NoticeRecord::getCreatedAt);

        if (teacherId != null && teacherId > 0) {
            query.eq(NoticeRecord::getSenderId, teacherId);
        }

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            query.and(q -> q.like(NoticeRecord::getContent, kw)
                    .or().like(NoticeRecord::getSenderName, kw));
        }

        // 按学年范围过滤 (如 "2026-2027")
        if (academicYear != null && !academicYear.isBlank() && !"ALL".equalsIgnoreCase(academicYear)) {
            String[] parts = academicYear.split("-");
            if (parts.length == 2) {
                try {
                    int startYear = Integer.parseInt(parts[0].trim());
                    int endYear = Integer.parseInt(parts[1].trim());
                    LocalDateTime start = LocalDateTime.of(startYear, 8, 1, 0, 0, 0);
                    LocalDateTime end = LocalDateTime.of(endYear, 9, 1, 0, 0, 0);
                    query.ge(NoticeRecord::getCreatedAt, start)
                            .lt(NoticeRecord::getCreatedAt, end);
                } catch (Exception ignored) {}
            }
        }

        // 若指定了目标班级 classId，通过 notice_ack 联查
        if (classId != null && classId > 0) {
            List<NoticeAck> acks = ackMapper.selectList(new LambdaQueryWrapper<NoticeAck>()
                    .eq(NoticeAck::getClassId, classId)
                    .select(NoticeAck::getNoticeId));
            if (acks.isEmpty()) {
                return Result.success(List.of());
            }
            List<Long> noticeIds = acks.stream().map(NoticeAck::getNoticeId).distinct().toList();
            query.in(NoticeRecord::getId, noticeIds);
        }

        query.last("LIMIT 200");

        List<NoticeRecord> records = noticeRecordMapper.selectList(query);
        List<NoticeDetailVO> voList = records.stream()
                .map(r -> noticeService.getNoticeDetail(r.getId()))
                .filter(Objects::nonNull)
                .toList();

        return Result.success(voList);
    }

    /**
     * 解析租户 schoolId
     */
    private Long resolveSchoolId(Long paramSchoolId) {
        String role = SecurityUserContext.getRole();
        Long userSchoolId = SecurityUserContext.getSchoolId();
        if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
            return paramSchoolId != null && paramSchoolId > 0 ? paramSchoolId : (userSchoolId != null ? userSchoolId : 1L);
        }
        return userSchoolId != null && userSchoolId > 0 ? userSchoolId : 1L;
    }
}
