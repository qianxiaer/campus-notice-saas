package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 教师账号实体
 */
@Data
@TableName("sys_teacher")
public class SysTeacher implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID */
    private Long schoolId;

    /** 真实姓名 */
    private String realName;

    /** 手机号 */
    private String mobile;

    /** 微信小程序 OpenID */
    private String wxOpenid;

    /** 登录密码哈希 */
    private String passwordHash;

    /** 角色: ADMIN(校管理员) / GRADE_LEADER(年级组长) / TEACHER(任课老师) */
    private String role;

    /** 1-正常 0-冻结 */
    private Integer status;

    private LocalDateTime createdAt;
}
