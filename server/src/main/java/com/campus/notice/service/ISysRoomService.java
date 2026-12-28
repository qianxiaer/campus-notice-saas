package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.entity.SysRoom;

import java.util.List;
import java.util.Map;

/**
 * 物理空间教室服务接口
 */
public interface ISysRoomService extends IService<SysRoom> {

    /**
     * 获取学校物理空间列表 (含挂载的大屏设备与入驻班级详情)
     */
    List<Map<String, Object>> getSchoolRoomDetails(Long schoolId);

    /**
     * 新建物理空间教室
     */
    SysRoom createRoom(SysRoom room);

    /**
     * 删除物理空间 (检查是否挂载大屏)
     */
    void deleteRoom(Long roomId);
}
