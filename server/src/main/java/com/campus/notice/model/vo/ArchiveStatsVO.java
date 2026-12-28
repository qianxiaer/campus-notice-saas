package com.campus.notice.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 历史归档总体统计概览 VO
 */
@Data
public class ArchiveStatsVO implements Serializable {

    /** 累计毕业归档班级数 */
    private Integer graduatedClassCount;

    /** 历任教师任教封存档案数 */
    private Integer expiredTeacherRelationCount;

    /** 涵盖的历史学年数量 */
    private Integer academicYearCount;

    /** 历史发信留痕归档总数 */
    private Integer archivedNoticeCount;
}
