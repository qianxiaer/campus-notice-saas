package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.model.dto.DeviceRegisterDTO;
import com.campus.notice.model.dto.NoticeAckDTO;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.vo.DeviceInfoVO;
import com.campus.notice.service.INoticeService;
import com.campus.notice.service.ISysClassroomDeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 教室大屏专属终端接口控制器
 */
@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
public class DeviceApiController {

    private final ISysClassroomDeviceService deviceService;
    private final INoticeService noticeService;

    /**
     * 大屏开机注册/握手获取配置状态
     */
    @PostMapping("/register")
    public Result<DeviceInfoVO> registerDevice(@Valid @RequestBody DeviceRegisterDTO dto) {
        DeviceInfoVO vo = deviceService.registerOrGetDevice(dto);
        return Result.success("大屏注册成功", vo);
    }

    /**
     * 大屏端申请或刷新6位动态设备配对码
     */
    @PostMapping("/pair-code/refresh")
    public Result<Map<String, String>> refreshPairCode(@RequestParam String deviceUuid) {
        String pairCode = deviceService.generatePairCode(deviceUuid);
        return Result.success("配对码生成成功", Map.of("pairCode", pairCode));
    }

    /**
     * 查询大屏当前配置与状态
     */
    @GetMapping("/info")
    public Result<SysClassroomDevice> getDeviceInfo(@RequestParam String deviceUuid) {
        SysClassroomDevice device = deviceService.getByDeviceUuid(deviceUuid);
        return Result.success(device);
    }

    /**
     * 大屏展示完成上报 ACK 回执 (HTTP 通道备选)
     */
    @PostMapping("/ack")
    public Result<Void> reportAck(@Valid @RequestBody NoticeAckDTO ackDTO) {
        noticeService.handleAck(ackDTO);
        return Result.success();
    }
}
