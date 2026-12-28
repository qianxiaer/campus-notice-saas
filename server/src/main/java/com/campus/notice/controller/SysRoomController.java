package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.model.entity.SysRoom;
import com.campus.notice.service.ISysRoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 物理空间教室控制器
 */
@RestController
@RequestMapping("/api/room")
@RequiredArgsConstructor
public class SysRoomController {

    private final ISysRoomService roomService;

    /**
     * 获取物理教室空间列表 (含大屏挂载与入驻班级详情)
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getRooms(@RequestParam(required = false) Long schoolId) {
        Long targetSchoolId = SecurityUserContext.isSuperAdmin() ? (schoolId != null ? schoolId : 1L) : SecurityUserContext.getSchoolId();
        List<Map<String, Object>> list = roomService.getSchoolRoomDetails(targetSchoolId);
        return Result.success(list);
    }

    /**
     * 新建物理教室空间
     */
    @PostMapping("/create")
    public Result<SysRoom> createRoom(@RequestBody SysRoom room) {
        Long targetSchoolId = SecurityUserContext.isSuperAdmin() ? (room.getSchoolId() != null ? room.getSchoolId() : 1L) : SecurityUserContext.getSchoolId();
        room.setSchoolId(targetSchoolId);
        SysRoom created = roomService.createRoom(room);
        return Result.success("物理教室创建成功", created);
    }

    /**
     * 删除物理教室空间
     */
    @DeleteMapping("/{roomId}")
    public Result<Void> deleteRoom(@PathVariable Long roomId) {
        roomService.deleteRoom(roomId);
        return Result.success("物理教室已删除", null);
    }
}
