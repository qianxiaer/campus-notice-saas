package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 动态系统菜单实体
 */
@Data
@TableName("sys_menu")
public class SysMenu implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父菜单ID (0-顶级) */
    private Long parentId;

    /** 菜单名称 */
    private String menuName;

    /** 路由标识 */
    private String path;

    /** 菜单图标 */
    private String icon;

    /** 可见角色域: SUPER_ADMIN / SCHOOL_ADMIN / ALL */
    private String roleScope;

    /** 排序 */
    private Integer sortOrder;

    /** 状态: 1-启用 0-停用 */
    private Integer status;

    private LocalDateTime createdAt;
}
