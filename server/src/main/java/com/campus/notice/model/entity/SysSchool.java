package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学校租户实体
 */
@Data
@TableName("sys_school")
public class SysSchool implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学校全称 */
    private String schoolName;

    /** 学校代号/拼音缩写 */
    private String schoolCode;

    /** 当前运行学年 (如 2026-2027) */
    private String currentAcademicYear;

    /** 管理员姓名 */
    private String contactName;

    /** 管理员电话 */
    private String contactPhone;

    /** SaaS最大允许大屏设备数配额 */
    private Integer maxDeviceQuota;

    /** SaaS服务授权到期时间 */
    private LocalDateTime expireAt;

    /** 1-正常 0-停用 */
    private Integer status;

    /** 已装机大屏数量 (统计字段，非数据库列) */
    @TableField(exist = false)
    private Integer activeDeviceCount;

    /** 实时在线大屏数量 (统计字段，非数据库列) */
    @TableField(exist = false)
    private Integer onlineDeviceCount;

    /** 学校管理员登录账号 (展示字段，非数据库列) */
    @TableField(exist = false)
    private String adminUsername;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
