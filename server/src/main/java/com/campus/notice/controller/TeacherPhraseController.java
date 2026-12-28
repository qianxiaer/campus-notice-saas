package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.model.entity.SysTeacherPhrase;
import com.campus.notice.service.ISysTeacherPhraseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教师常用发信快捷短语控制器
 */
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherPhraseController {

    private final ISysTeacherPhraseService phraseService;

    /**
     * 获取当前教师的快捷短语列表
     */
    @GetMapping("/phrases")
    public Result<List<SysTeacherPhrase>> getTeacherPhrases(@RequestParam(required = false) Long teacherId,
                                                           @RequestParam(required = false) Long schoolId) {
        Long targetTeacherId = teacherId;
        Long targetSchoolId = schoolId;

        if (SecurityUserContext.get() != null) {
            if ("TEACHER".equalsIgnoreCase(SecurityUserContext.getRole()) || targetTeacherId == null) {
                targetTeacherId = SecurityUserContext.getUserId();
            }
            if (targetSchoolId == null && SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                targetSchoolId = SecurityUserContext.getSchoolId();
            }
        }

        List<SysTeacherPhrase> list = phraseService.getPhrasesByTeacher(targetTeacherId, targetSchoolId);
        return Result.success(list);
    }

    /**
     * 新增快捷短语
     */
    @PostMapping("/phrase/create")
    public Result<SysTeacherPhrase> createPhrase(@RequestBody SysTeacherPhrase phrase) {
        if (SecurityUserContext.get() != null) {
            if (phrase.getTeacherId() == null || "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
                phrase.setTeacherId(SecurityUserContext.getUserId());
            }
            if (phrase.getSchoolId() == null && SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                phrase.setSchoolId(SecurityUserContext.getSchoolId());
            }
        }
        SysTeacherPhrase saved = phraseService.createPhrase(phrase);
        return Result.success("快捷短语创建成功！", saved);
    }

    /**
     * 修改快捷短语
     */
    @PutMapping("/phrase/update")
    public Result<SysTeacherPhrase> updatePhrase(@RequestBody SysTeacherPhrase phrase) {
        SysTeacherPhrase updated = phraseService.updatePhrase(phrase);
        return Result.success("快捷短语更新成功！", updated);
    }

    /**
     * 删除快捷短语
     */
    @DeleteMapping("/phrase/{id}")
    public Result<Void> deletePhrase(@PathVariable Long id) {
        Long teacherId = SecurityUserContext.get() != null ? SecurityUserContext.getUserId() : null;
        phraseService.deletePhrase(id, teacherId);
        return Result.success("快捷短语删除成功！", null);
    }

    /**
     * 一键导入系统推荐常用短语
     */
    @PostMapping("/phrase/init-default")
    public Result<List<SysTeacherPhrase>> initDefaultPhrases(@RequestParam(required = false) Long teacherId,
                                                             @RequestParam(required = false) Long schoolId) {
        Long targetTeacherId = teacherId;
        Long targetSchoolId = schoolId;

        if (SecurityUserContext.get() != null) {
            if ("TEACHER".equalsIgnoreCase(SecurityUserContext.getRole()) || targetTeacherId == null) {
                targetTeacherId = SecurityUserContext.getUserId();
            }
            if (targetSchoolId == null && SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                targetSchoolId = SecurityUserContext.getSchoolId();
            }
        }

        List<SysTeacherPhrase> list = phraseService.initDefaultPhrases(targetTeacherId, targetSchoolId);
        return Result.success("系统常用短语导入成功！", list);
    }
}
