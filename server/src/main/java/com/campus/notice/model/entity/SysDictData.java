package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据字典数据项实体
 */
@Data
@TableName("sys_dict_data")
public class SysDictData implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联字典类型 (如: notice_type) */
    private String dictType;

    /** 标签名 (如: 课前准备提醒) */
    private String dictLabel;

    /** 键值 (如: PRE_CLASS) */
    private String dictValue;

    /** 排序 */
    private Integer sortOrder;

    /** UI 标签颜色样式: primary / success / warning / danger / info */
    private String cssTag;

    /** 1-正常 0-停用 */
    private Integer status;

    private LocalDateTime createdAt;
}
