package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量快速初始化全校班级 DTO
 */
@Data
public class BatchInitClassDTO {

    /** 所属学校ID */
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    /** 学制类型: PRIMARY(小学 1~6年级) / JUNIOR(初中 7~9年级) / SENIOR(高中 10~12年级) */
    private String schoolType = "PRIMARY";

    /** 统一每个年级班级数量 (如 4 则生成 1~4 班，兼容旧模式) */
    private Integer classesPerGrade;

    /** 基准学年年份 (如 2026) */
    private Integer baseYear = 2026;

    /** 各年级指定班级数量明细配置 (若传入则优先按此精准生成) */
    private List<GradeClassItemDTO> gradeConfigs;

    @Data
    public static class GradeClassItemDTO {
        /** 年级数值 (1~12) */
        private Integer gradeNum;
        /** 该年级生成班级数 (如 6 表示生成 1~6 班；0 表示不生成该年级) */
        private Integer classCount;
    }
}
