package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一系统用户实体 (支持超管、校管理员、任课教师)
 */
@Data
@TableName("sys_user")
public class SysUser implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID (0-平台超级管理员) */
    private Long schoolId;

    /** 登录账号 */
    private String username;

    /** 密码哈希 (SHA256) */
    private String password;

    /** 真实姓名 */
    private String realName;

    /** 手机号 */
    private String mobile;

    /** 教师工号 */
    private String teacherNo;

    /** 角色: SUPER_ADMIN / SCHOOL_ADMIN / TEACHER */
    private String role;

    /** 任教学科 (如 语文、数学、英语) */
    private String subject;

    /** 状态: 1-正常 0-冻结停用 */
    private Integer status;

    /** 教师当前已关联的班级名称列表 (用于前端回显展示) */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.util.List<String> assignedClassNames;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
