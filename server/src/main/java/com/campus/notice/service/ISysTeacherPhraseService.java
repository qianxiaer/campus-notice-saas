package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.entity.SysTeacherPhrase;

import java.util.List;

/**
 * 教师快捷短语业务接口
 */
public interface ISysTeacherPhraseService extends IService<SysTeacherPhrase> {

    /**
     * 查询指定教师的快捷短语列表
     */
    List<SysTeacherPhrase> getPhrasesByTeacher(Long teacherId, Long schoolId);

    /**
     * 新增快捷短语
     */
    SysTeacherPhrase createPhrase(SysTeacherPhrase phrase);

    /**
     * 更新快捷短语
     */
    SysTeacherPhrase updatePhrase(SysTeacherPhrase phrase);

    /**
     * 删除快捷短语
     */
    void deletePhrase(Long id, Long teacherId);

    /**
     * 一键导入/初始化系统推荐常用短语
     */
    List<SysTeacherPhrase> initDefaultPhrases(Long teacherId, Long schoolId);
}
