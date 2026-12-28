package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.dto.AcademicYearUpgradeDTO;
import com.campus.notice.model.dto.BatchInitClassDTO;
import com.campus.notice.model.entity.SysClass;

import java.util.List;

/**
 * 逻辑班级服务接口
 */
public interface ISysClassService extends IService<SysClass> {

    /**
     * 获取学校所有在读班级列表
     */
    List<SysClass> getActiveClasses(Long schoolId);

    /**
     * 单个录入新增班级
     */
    SysClass createClass(SysClass sysClass);

    /**
     * 编辑更新班级
     */
    SysClass updateClass(SysClass sysClass);

    /**
     * 删除班级 (大屏绑定安全防护)
     */
    void deleteClass(Long id);

    /**
     * 智能批量初始化全校班级 (支持各年级独立班级数配置)
     */
    int batchInitClasses(BatchInitClassDTO dto);

    /**
     * 智能批量初始化全校班级 (兼容重载)
     */
    int batchInitClasses(Long schoolId, String schoolType, Integer classesPerGrade, Integer baseYear);

    /**
     * 新学年全校一键升学与逻辑班级轮转
     */
    void upgradeAcademicYear(AcademicYearUpgradeDTO dto);
}
