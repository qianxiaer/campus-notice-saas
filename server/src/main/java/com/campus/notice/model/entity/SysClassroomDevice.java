package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物理空间与大屏设备映射实体
 */
@Data
@TableName("sys_classroom_device")
public class SysClassroomDevice implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long schoolId;

    /** 关联物理空间教室ID */
    private Long roomId;

    /** 物理教室位置 (如 逸夫楼302) */
    private String roomName;

    /** 硬件唯一标识码 */
    private String deviceUuid;

    /** 终端系统类型: WINDOWS / ANDROID */
    private String deviceType;

    /** 当前待激活的6位数字配对码 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String pairCode;

    /** 配对码过期时间 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime pairCodeExpireAt;

    /** 当前入驻逻辑班级ID */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currentClassId;

    /** 0-离线 1-在线 */
    private Integer isOnline;

    /** 最后心跳保活时间 */
    private LocalDateTime lastHeartbeatAt;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
