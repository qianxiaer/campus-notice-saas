package com.campus.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.ResultCode;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysClassroomDeviceMapper;
import com.campus.notice.mapper.SysRoomMapper;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.entity.SysRoom;
import com.campus.notice.service.ISysRoomService;
import com.campus.notice.websocket.DeviceSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物理空间教室服务实现
 */
@Service
@RequiredArgsConstructor
public class SysRoomServiceImpl extends ServiceImpl<SysRoomMapper, SysRoom> implements ISysRoomService {

    private final SysClassroomDeviceMapper deviceMapper;
    private final SysClassMapper classMapper;
    private final DeviceSessionManager sessionManager;

    @Override
    public List<Map<String, Object>> getSchoolRoomDetails(Long schoolId) {
        List<SysRoom> rooms = list(new LambdaQueryWrapper<SysRoom>()
                .eq(SysRoom::getSchoolId, schoolId)
                .orderByAsc(SysRoom::getBuildingName)
                .orderByAsc(SysRoom::getFloorNum)
                .orderByAsc(SysRoom::getRoomName));

        List<Map<String, Object>> list = new ArrayList<>();
        for (SysRoom room : rooms) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", room.getId());
            map.put("schoolId", room.getSchoolId());
            map.put("buildingName", room.getBuildingName());
            map.put("floorNum", room.getFloorNum());
            map.put("roomName", room.getRoomName());
            map.put("roomType", room.getRoomType());

            // 查找该教室是否挂载了大屏设备 (优先按 room_id，再按 room_name 兼容)
            SysClassroomDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getRoomId, room.getId()));
            if (device == null) {
                device = deviceMapper.selectOne(new LambdaQueryWrapper<SysClassroomDevice>()
                        .eq(SysClassroomDevice::getRoomName, room.getRoomName()));
            }

            if (device != null) {
                map.put("hasDevice", true);
                map.put("deviceUuid", device.getDeviceUuid());
                map.put("deviceType", device.getDeviceType());
                boolean online = sessionManager.isDeviceOnline(device.getDeviceUuid());
                map.put("isOnline", online ? 1 : device.getIsOnline());

                // 入驻班级
                if (device.getCurrentClassId() != null) {
                    SysClass c = classMapper.selectById(device.getCurrentClassId());
                    map.put("className", c != null ? c.getDisplayName() : "未知名班级");
                    map.put("classId", device.getCurrentClassId());
                } else {
                    map.put("className", "空置未入驻");
                    map.put("classId", null);
                }
            } else {
                map.put("hasDevice", false);
                map.put("isOnline", 0);
                map.put("className", "未安装大屏");
            }

            list.add(map);
        }
        return list;
    }

    @Override
    public SysRoom createRoom(SysRoom room) {
        save(room);
        return room;
    }

    @Override
    public void deleteRoom(Long roomId) {
        Long deviceCount = deviceMapper.selectCount(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getRoomId, roomId));
        if (deviceCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该物理教室正挂载有大屏硬件设备，请先解绑或调迁设备后再删除");
        }
        removeById(roomId);
    }
}
