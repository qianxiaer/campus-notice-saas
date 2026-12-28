package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.dto.TeacherLoginDTO;
import com.campus.notice.model.entity.SysTeacher;
import com.campus.notice.model.vo.ClassOptionVO;
import com.campus.notice.model.vo.TeacherInfoVO;

import java.util.List;

/**
 * 教师服务接口
 */
public interface ISysTeacherService extends IService<SysTeacher> {

    /**
     * 教师登录 (支持手机号验证、微信OpenID免密授权)
     */
    TeacherInfoVO login(TeacherLoginDTO dto);

    /**
     * 获取教师在当前学年任教的所有班级列表 (带大屏在线状态)
     */
    List<ClassOptionVO> getTeacherClasses(Long teacherId, Long schoolId);

    /**
     * 开学季教师一键确认跟随升学 (将 PENDING 状态班级变更为 ACTIVE)
     */
    void confirmFollowUpgrade(Long teacherId, Long schoolId);

    /**
     * 重新选择/添加任教班级
     */
    void bindTeacherClass(Long teacherId, Long classId, String roleType);
}
