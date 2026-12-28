package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.model.dto.DevicePairDTO;
import com.campus.notice.model.dto.NoticeSendDTO;
import com.campus.notice.model.vo.ClassOptionVO;
import com.campus.notice.model.vo.DeviceInfoVO;
import com.campus.notice.model.vo.NoticeDetailVO;
import com.campus.notice.service.INoticeService;
import com.campus.notice.service.ISysClassroomDeviceService;
import com.campus.notice.service.ISysTeacherService;
import com.campus.notice.common.SecurityUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教师移动端/小程序核心发信控制台
 */
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherNoticeController {

    private final ISysTeacherService teacherService;
    private final ISysClassroomDeviceService deviceService;
    private final INoticeService noticeService;

    /**
     * 获取教师任教的班级列表 (含大屏在线状态)
     */
    @GetMapping("/classes")
    public Result<List<ClassOptionVO>> getTeacherClasses(@RequestParam(required = false) Long teacherId,
                                                         @RequestParam(required = false) Long schoolId) {
        Long targetTeacherId = teacherId;
        Long targetSchoolId = schoolId != null ? schoolId : 1L;

        // 若当前登录者是教师，强制以登录态身份为准，防止横向越权探测他人班级
        if (SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            targetTeacherId = SecurityUserContext.getUserId();
            if (SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                targetSchoolId = SecurityUserContext.getSchoolId();
            }
        } else if (targetTeacherId == null && SecurityUserContext.get() != null) {
            targetTeacherId = SecurityUserContext.getUserId();
        }

        if (targetTeacherId == null) {
            return Result.success(List.of());
        }

        List<ClassOptionVO> list = teacherService.getTeacherClasses(targetTeacherId, targetSchoolId);
        return Result.success(list);
    }

    /**
     * 扫码或输入6位配对码认领大屏并绑定班级
     */
    @PostMapping("/device/pair")
    public Result<DeviceInfoVO> pairDevice(@Valid @RequestBody DevicePairDTO dto) {
        DeviceInfoVO vo = deviceService.pairDevice(dto);
        return Result.success("大屏激活认领成功！", vo);
    }

    /**
     * 新学年一键跟随升学向导确认
     */
    @PostMapping("/academic/confirm-follow")
    public Result<Void> confirmFollowUpgrade(@RequestParam Long teacherId,
                                            @RequestParam(defaultValue = "1") Long schoolId) {
        teacherService.confirmFollowUpgrade(teacherId, schoolId);
        return Result.success("学年任教班级确认成功！", null);
    }

    /**
     * 发起通知投送 (DFA敏感词过滤、入库并 WebSocket 推送大屏)
     */
    @PostMapping("/notice/send")
    public Result<NoticeDetailVO> sendNotice(@Valid @RequestBody NoticeSendDTO dto) {
        if (SecurityUserContext.get() != null) {
            if (dto.getTeacherId() == null || "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
                dto.setTeacherId(SecurityUserContext.getUserId());
                dto.setTeacherName(SecurityUserContext.get().getRealName());
            }
            if (dto.getSchoolId() == null || (SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0)) {
                dto.setSchoolId(SecurityUserContext.getSchoolId());
            }
        }
        NoticeDetailVO vo = noticeService.sendNotice(dto);
        return Result.success("通知投送成功！", vo);
    }

    /**
     * 撤回通知 (发信人或管理员均可执行撤回)
     */
    @PostMapping("/notice/{noticeId}/recall")
    public Result<Void> recallNotice(@PathVariable Long noticeId, @RequestParam(required = false) Long teacherId) {
        Long operatorTeacherId = teacherId;
        if (SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            operatorTeacherId = SecurityUserContext.getUserId();
        }
        noticeService.recallNotice(noticeId, operatorTeacherId);
        return Result.success("通知已成功撤回！", null);
    }

    /**
     * 获取指定通知详情与展示回执 (ACK)
     */
    @GetMapping("/notice/{noticeId}")
    public Result<NoticeDetailVO> getNoticeDetail(@PathVariable Long noticeId) {
        NoticeDetailVO vo = noticeService.getNoticeDetail(noticeId);
        return Result.success(vo);
    }

    /**
     * 获取通知历史流水 (教师仅查个人，管理员可查全校)
     */
    @GetMapping("/notice/history")
    public Result<List<NoticeDetailVO>> getTeacherNoticeHistory(@RequestParam(required = false) Long teacherId,
                                                               @RequestParam(defaultValue = "1") Long schoolId) {
        Long targetTeacherId = teacherId;
        Long targetSchoolId = schoolId;
        if (SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            targetTeacherId = SecurityUserContext.getUserId();
            if (SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                targetSchoolId = SecurityUserContext.getSchoolId();
            }
        }
        List<NoticeDetailVO> history = noticeService.getTeacherNoticeHistory(targetTeacherId, targetSchoolId);
        return Result.success(history);
    }
}
