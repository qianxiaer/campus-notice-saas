package com.campus.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.mapper.SysSchoolMapper;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.service.ISysSchoolService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 学校租户服务实现
 */
@Service
public class SysSchoolServiceImpl extends ServiceImpl<SysSchoolMapper, SysSchool> implements ISysSchoolService {

    @Override
    public SysSchool getBySchoolCode(String schoolCode) {
        return getOne(new LambdaQueryWrapper<SysSchool>()
                .eq(SysSchool::getSchoolCode, schoolCode)
                .eq(SysSchool::getStatus, 1));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAcademicYear(Long schoolId, String newAcademicYear) {
        SysSchool school = getById(schoolId);
        if (school != null) {
            school.setCurrentAcademicYear(newAcademicYear);
            updateById(school);
        }
    }
}
