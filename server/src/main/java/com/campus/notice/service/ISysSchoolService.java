package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.entity.SysSchool;

/**
 * 学校租户服务接口
 */
public interface ISysSchoolService extends IService<SysSchool> {

    /**
     * 根据学校代码获取学校信息
     */
    SysSchool getBySchoolCode(String schoolCode);

    /**
     * 更新当前运行学年 (一键升学时调用)
     */
    void updateAcademicYear(Long schoolId, String newAcademicYear);
}
