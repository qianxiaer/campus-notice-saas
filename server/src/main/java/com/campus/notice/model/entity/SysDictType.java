package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据字典类型实体
 */
@Data
@TableName("sys_dict_type")
public class SysDictType implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典名称 (如: 通知业务分类) */
    private String dictName;

    /** 字典类型标识 (如: notice_type) */
    private String dictType;

    /** 1-正常 0-停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    private LocalDateTime createdAt;
}
