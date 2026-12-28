package com.campus.notice.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 新学年一键升学与轮转请求
 */
@Data
public class AcademicYearUpgradeDTO implements Serializable {

    /** 所属学校ID */
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    /** 目标新学年 (如 2026-2027) */
    @NotBlank(message = "新学年不能为空")
    private String newAcademicYear;

    /** 最高毕业年级 (小学通常为 6，初中通常为 9，高中通常为 12) */
    private Integer graduationGrade = 6;
}
