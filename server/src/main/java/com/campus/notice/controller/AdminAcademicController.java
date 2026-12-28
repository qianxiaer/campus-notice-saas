package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.model.dto.AcademicYearUpgradeDTO;
import com.campus.notice.model.dto.BatchInitClassDTO;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.vo.DeviceInfoVO;
import com.campus.notice.service.ISysClassService;
import com.campus.notice.service.ISysClassroomDeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 校级教务与学年生命周期管理控制器
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAcademicController {

    private final ISysClassroomDeviceService deviceService;
    private final ISysClassService classService;

    /**
     * 全校大屏设备列表与实时在线监控看板
     */
    @GetMapping("/devices")
    public Result<List<DeviceInfoVO>> getSchoolDevices(@RequestParam(defaultValue = "1") Long schoolId) {
        List<DeviceInfoVO> list = deviceService.getSchoolDevices(schoolId);
        return Result.success(list);
    }

    /**
     * 管理员在后台直接调迁大屏物理教室并换绑班级 (免配对码)
     */
    @PostMapping("/device/relocate")
    public Result<DeviceInfoVO> relocateDevice(@Valid @RequestBody com.campus.notice.model.dto.DeviceRelocateDTO dto) {
        DeviceInfoVO vo = deviceService.relocateDevice(dto);
        return Result.success("大屏设备调迁换绑成功", vo);
    }

    /**
     * 管理员在后台解绑大屏设备（脱离学校归属，释放学校装机配额回公海池）
     */
    @PostMapping("/device/unbind")
    public Result<Void> unbindDevice(@Valid @RequestBody com.campus.notice.model.dto.DeviceUnbindDTO dto) {
        deviceService.unbindDevice(dto);
        return Result.success("大屏设备已成功解绑并释放学校配额", null);
    }

    /**
     * 全校在读逻辑班级列表
     */
    @GetMapping("/classes")
    public Result<List<SysClass>> getSchoolClasses(@RequestParam(defaultValue = "1") Long schoolId) {
        List<SysClass> list = classService.getActiveClasses(schoolId);
        return Result.success(list);
    }

    /**
     * 单个录入新增班级
     */
    @PostMapping("/class/create")
    public Result<SysClass> createClass(@Valid @RequestBody SysClass sysClass) {
        return Result.success("班级创建成功", classService.createClass(sysClass));
    }

    /**
     * 编辑更新班级
     */
    @PutMapping("/class/update")
    public Result<SysClass> updateClass(@Valid @RequestBody SysClass sysClass) {
        return Result.success("班级更新成功", classService.updateClass(sysClass));
    }

    /**
     * 删除班级
     */
    @DeleteMapping("/class/{id}")
    public Result<Void> deleteClass(@PathVariable Long id) {
        classService.deleteClass(id);
        return Result.success("班级删除成功", null);
    }

    /**
     * 智能批量初始化全校班级
     */
    @PostMapping("/class/batch-init")
    public Result<Integer> batchInitClasses(@Valid @RequestBody BatchInitClassDTO dto) {
        int count = classService.batchInitClasses(dto);
        return Result.success("批量初始化班级成功，共生成/校准 " + count + " 个在读班级", count);
    }

    /**
     * 新学年全校一键升学与逻辑班级轮转 (开学季教务处专属)
     */
    @PostMapping("/academic/upgrade")
    public Result<Void> upgradeAcademicYear(@Valid @RequestBody AcademicYearUpgradeDTO dto) {
        classService.upgradeAcademicYear(dto);
        return Result.success("新学年全校一键升学与轮转执行成功！", null);
    }
}
