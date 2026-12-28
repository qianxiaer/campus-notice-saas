package com.campus.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.ResultCode;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.mapper.SysTeacherPhraseMapper;
import com.campus.notice.model.entity.SysTeacherPhrase;
import com.campus.notice.service.ISysTeacherPhraseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 教师快捷短语业务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysTeacherPhraseServiceImpl extends ServiceImpl<SysTeacherPhraseMapper, SysTeacherPhrase>
        implements ISysTeacherPhraseService {

    @Override
    public List<SysTeacherPhrase> getPhrasesByTeacher(Long teacherId, Long schoolId) {
        if (teacherId == null) {
            return List.of();
        }
        LambdaQueryWrapper<SysTeacherPhrase> wrapper = new LambdaQueryWrapper<SysTeacherPhrase>()
                .eq(SysTeacherPhrase::getTeacherId, teacherId)
                .orderByAsc(SysTeacherPhrase::getSortOrder)
                .orderByAsc(SysTeacherPhrase::getId);

        if (schoolId != null && schoolId > 0) {
            wrapper.eq(SysTeacherPhrase::getSchoolId, schoolId);
        }
        return list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysTeacherPhrase createPhrase(SysTeacherPhrase phrase) {
        if (phrase.getContent() == null || phrase.getContent().trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "短语正文内容不能为空");
        }
        if (phrase.getPhraseTitle() == null || phrase.getPhraseTitle().trim().isEmpty()) {
            phrase.setPhraseTitle("常用提醒");
        }
        if (phrase.getIcon() == null || phrase.getIcon().trim().isEmpty()) {
            phrase.setIcon("⚡");
        }
        if (phrase.getSortOrder() == null) {
            phrase.setSortOrder(0);
        }
        phrase.setCreatedAt(LocalDateTime.now());
        phrase.setUpdatedAt(LocalDateTime.now());
        save(phrase);
        log.info("[快捷短语] 教师 [ID: {}] 成功创建快捷短语 [ID: {}, 标题: {}]",
                phrase.getTeacherId(), phrase.getId(), phrase.getPhraseTitle());
        return phrase;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysTeacherPhrase updatePhrase(SysTeacherPhrase phrase) {
        if (phrase.getId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "短语ID不能为空");
        }
        SysTeacherPhrase exist = getById(phrase.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "快捷短语不存在");
        }

        // 权限校验：若为教师角色，仅允许修改属于本人的短语
        boolean isAdmin = SecurityUserContext.isSuperAdmin() || SecurityUserContext.isSchoolAdmin();
        if (!isAdmin && SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            if (!SecurityUserContext.getUserId().equals(exist.getTeacherId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权修改其他教师的快捷短语");
            }
        }

        if (phrase.getPhraseTitle() != null && !phrase.getPhraseTitle().trim().isEmpty()) {
            exist.setPhraseTitle(phrase.getPhraseTitle().trim());
        }
        if (phrase.getContent() != null && !phrase.getContent().trim().isEmpty()) {
            exist.setContent(phrase.getContent().trim());
        }
        if (phrase.getIcon() != null && !phrase.getIcon().trim().isEmpty()) {
            exist.setIcon(phrase.getIcon().trim());
        }
        if (phrase.getSortOrder() != null) {
            exist.setSortOrder(phrase.getSortOrder());
        }
        exist.setUpdatedAt(LocalDateTime.now());
        updateById(exist);
        log.info("[快捷短语] 成功更新快捷短语 [ID: {}, 标题: {}]", exist.getId(), exist.getPhraseTitle());
        return exist;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePhrase(Long id, Long teacherId) {
        SysTeacherPhrase exist = getById(id);
        if (exist == null) {
            return;
        }

        boolean isAdmin = SecurityUserContext.isSuperAdmin() || SecurityUserContext.isSchoolAdmin();
        if (!isAdmin && teacherId != null && !teacherId.equals(exist.getTeacherId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除其他教师的快捷短语");
        }

        removeById(id);
        log.info("[快捷短语] 成功删除快捷短语 [ID: {}]", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<SysTeacherPhrase> initDefaultPhrases(Long teacherId, Long schoolId) {
        if (teacherId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "教师ID不能为空");
        }

        // 默认预设 4 条经典校园短语模板
        List<SysTeacherPhrase> defaultTemplates = List.of(
                createTemplate(schoolId, teacherId, "收作业", "请各组长收齐各学科练习册，放学前送交教师办公室。", "📚", 1),
                createTemplate(schoolId, teacherId, "操场集合", "下节体育课在操场集合，请同学们带好水杯并穿好运动鞋！", "🏃", 2),
                createTemplate(schoolId, teacherId, "离校关电", "放学离校前，请值日生关好门窗、日光灯和多媒体电闸。", "🔌", 3),
                createTemplate(schoolId, teacherId, "课室调换", "下节课改至逸夫楼计算机一室上课，请大家提前两分钟排队前往。", "📋", 4)
        );

        saveBatch(defaultTemplates);
        log.info("[快捷短语] 教师 [ID: {}] 成功一键导入系统推荐常用短语 {} 条", teacherId, defaultTemplates.size());
        return getPhrasesByTeacher(teacherId, schoolId);
    }

    private SysTeacherPhrase createTemplate(Long schoolId, Long teacherId, String title, String content, String icon, int sort) {
        SysTeacherPhrase p = new SysTeacherPhrase();
        p.setSchoolId(schoolId != null ? schoolId : 1L);
        p.setTeacherId(teacherId);
        p.setPhraseTitle(title);
        p.setContent(content);
        p.setIcon(icon);
        p.setSortOrder(sort);
        p.setCreatedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        return p;
    }
}
