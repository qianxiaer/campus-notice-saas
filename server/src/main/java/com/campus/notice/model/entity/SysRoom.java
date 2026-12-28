package com.campus.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物理空间教室实体 (真正三层解耦空间层)
 */
@Data
@TableName("sys_room")
public class SysRoom implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学校ID */
    private Long schoolId;

    /** 教学楼名 (如 逸夫楼、崇文楼) */
    private String buildingName;

    /** 楼层 (如 1, 2, 3) */
    private Integer floorNum;

    /** 教室门牌号 (如 302教室) */
    private String roomName;

    /** 场地类型: STANDARD-标准普通教室 / COMPUTER-微机室 / MUSIC-音乐教室等 */
    private String roomType;

    private LocalDateTime createdAt;
}
