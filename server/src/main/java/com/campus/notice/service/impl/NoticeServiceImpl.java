package com.campus.notice.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.RedisUtil;
import com.campus.notice.common.ResultCode;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.mapper.NoticeAckMapper;
import com.campus.notice.mapper.NoticeRecordMapper;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysClassroomDeviceMapper;
import com.campus.notice.model.dto.NoticeAckDTO;
import com.campus.notice.model.dto.NoticeSendDTO;
import com.campus.notice.model.entity.NoticeAck;
import com.campus.notice.model.entity.NoticeRecord;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.vo.NoticeDetailVO;
import com.campus.notice.service.INoticeService;
import com.campus.notice.service.ISensitiveWordService;
import com.campus.notice.websocket.DeviceSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 校园大屏通知与展示回执 (ACK) 闭环核心服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl extends ServiceImpl<NoticeRecordMapper, NoticeRecord> implements INoticeService {

    private final NoticeAckMapper ackMapper;
    private final SysClassMapper classMapper;
    private final SysClassroomDeviceMapper deviceMapper;
    private final com.campus.notice.mapper.SysUserMapper userMapper;
    private final com.campus.notice.mapper.SysTeacherClassMapper teacherClassMapper;
    private final ISensitiveWordService sensitiveWordService;
    private final DeviceSessionManager sessionManager;
    private final org.springframework.beans.factory.ObjectProvider<com.campus.notice.mq.NoticeMqProducer> mqProducerProvider;
    private final RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NoticeDetailVO sendNotice(NoticeSendDTO dto) {
        // 0.1 Redis 分布式防重幂等锁 (5秒防抖，防止教师弱网连续点击多次造成大屏重复播报)
        String lockKey;
        if (dto.getRequestId() != null && !dto.getRequestId().isBlank()) {
            lockKey = "notice:send:lock:" + dto.getRequestId().trim();
        } else {
            lockKey = "notice:send:lock:" + (dto.getTeacherId() != null ? dto.getTeacherId() : "anon") + ":" + cn.hutool.crypto.SecureUtil.md5(dto.getContent().trim());
        }
        boolean acquired = redisUtil.setNx(lockKey, "1", 5);
        if (!acquired) {
            log.warn("[发信防重拦截] 5秒内检测到重复发信请求: Key = {}", lockKey);
            throw new BusinessException(ResultCode.REPEAT_SUBMIT, "通知正在投送处理中，请勿在短时间内重复点击提交！");
        }

        // 0.2 教师实名与准入状态强校验 (已被停用/离职老师坚决阻断发信) 及 越权投送非任教班级拦截
        Long senderUserId = dto.getTeacherId();
        if (SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            senderUserId = SecurityUserContext.getUserId();
            dto.setTeacherId(senderUserId);
            dto.setTeacherName(SecurityUserContext.get().getRealName());
            if (SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                dto.setSchoolId(SecurityUserContext.getSchoolId());
            }
        }

        if (senderUserId != null) {
            com.campus.notice.model.entity.SysUser user = userMapper.selectById(senderUserId);
            if (user != null && user.getStatus() != 1) {
                log.warn("[发信拦截] 冻结教师尝试发信 [ID: {}, 姓名: {}]", user.getId(), user.getRealName());
                throw new BusinessException(ResultCode.FORBIDDEN, "您的教师账号已被学校停用，禁止发信！");
            }
            // 若发信人是教师角色，强制校验目标班级是否全为其有效任教班级
            if (user != null && "TEACHER".equalsIgnoreCase(user.getRole())) {
                List<com.campus.notice.model.entity.SysTeacherClass> relations = teacherClassMapper.selectList(
                        new LambdaQueryWrapper<com.campus.notice.model.entity.SysTeacherClass>()
                                .eq(com.campus.notice.model.entity.SysTeacherClass::getTeacherId, senderUserId)
                                .ne(com.campus.notice.model.entity.SysTeacherClass::getStatus, "EXPIRED"));
                List<Long> assignedClassIds = relations.stream()
                        .map(com.campus.notice.model.entity.SysTeacherClass::getClassId)
                        .distinct()
                        .toList();

                if (dto.getClassIds() == null || dto.getClassIds().isEmpty()) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "请选择投送目标班级");
                }

                for (Long cId : dto.getClassIds()) {
                    if (!assignedClassIds.contains(cId)) {
                        log.warn("[发信越权拦截] 教师 [ID: {}, 姓名: {}] 尝试向未任教班级 [ID: {}] 投送通知",
                                user.getId(), user.getRealName(), cId);
                        throw new BusinessException(ResultCode.FORBIDDEN, "越权拦截：您只能向自己负责的任教班级投送通知！");
                    }
                }
            }
        }

        String content = dto.getContent();

        // 1. 校园敏感词 DFA 状态机严格安全过滤
        if (sensitiveWordService.containsSensitiveWord(content)) {
            List<String> hitWords = sensitiveWordService.findSensitiveWords(content);
            log.warn("[安全审计] 教师 [ID: {}, 姓名: {}] 提交的通知内容命中敏感词: {}",
                    dto.getTeacherId(), dto.getTeacherName(), hitWords);
            throw new BusinessException(ResultCode.SENSITIVE_WORD_DETECTED,
                    "通知内容包含敏感违禁词 [" + String.join(", ", hitWords) + "]，已被系统安全阻断！");
        }

        // 2. 持久化通知主表 notice_record
        NoticeRecord record = new NoticeRecord();
        record.setSchoolId(dto.getSchoolId());
        record.setSenderId(dto.getTeacherId());
        record.setSenderName(dto.getTeacherName() != null ? dto.getTeacherName() : "任课教师");
        record.setNoticeType(dto.getNoticeType() != null ? dto.getNoticeType() : "班级通知");
        record.setDisplayMode(dto.getDisplayMode() != null ? dto.getDisplayMode() : "FULLSCREEN");
        record.setTargetType(dto.getTargetType() != null ? dto.getTargetType() : "CLASS");
        record.setTargetIdsJson(JSONUtil.toJsonStr(dto.getClassIds()));
        record.setContent(content);
        record.setTtsEnabled(dto.getTtsEnabled() != null ? dto.getTtsEnabled() : 1);
        record.setDurationSec(dto.getDurationSec() != null ? dto.getDurationSec() : 15);
        record.setIsRecalled(0);
        record.setCreatedAt(LocalDateTime.now());
        save(record);

        // 3. 构建大屏投送 WebSocket 信令包
        Map<String, Object> pushPayload = new HashMap<>();
        pushPayload.put("action", "SHOW_NOTICE");
        pushPayload.put("noticeId", record.getId());
        pushPayload.put("senderName", record.getSenderName());
        pushPayload.put("noticeType", record.getNoticeType());
        pushPayload.put("displayMode", record.getDisplayMode());
        pushPayload.put("content", record.getContent());
        pushPayload.put("ttsEnabled", record.getTtsEnabled());
        pushPayload.put("durationSec", record.getDurationSec());
        pushPayload.put("timestamp", System.currentTimeMillis());

        // 4. 为每个目标班级创建初始 PENDING 状态的回执，并下发 WebSocket 信令
        for (Long classId : dto.getClassIds()) {
            SysClassroomDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getCurrentClassId, classId));

            NoticeAck ack = new NoticeAck();
            ack.setNoticeId(record.getId());
            ack.setClassId(classId);
            ack.setClassroomId(device != null ? device.getId() : 0L);
            ack.setStatus("PENDING");
            ackMapper.insert(ack);

            if (device != null) {
                com.campus.notice.mq.NoticeMqProducer mqProducer = mqProducerProvider.getIfAvailable();
                if (mqProducer != null) {
                    // 企业级模式：投递至 RabbitMQ 广播交换机，穿透集群多节点 WebSocket
                    Map<String, Object> broadcastMsg = new HashMap<>(pushPayload);
                    broadcastMsg.put("targetDeviceUuid", device.getDeviceUuid());
                    mqProducer.publishBroadcastSignal(broadcastMsg);
                } else {
                    // 轻量单机模式：直接调用本地 WebSocket 会话下发
                    boolean pushed = sessionManager.sendToDevice(device.getDeviceUuid(), pushPayload);
                    if (!pushed) {
                        log.info("[通知投送] 大屏设备 [UUID: {}, 位置: {}] 当前离线，已存入待发回执",
                                device.getDeviceUuid(), device.getRoomName());
                    }
                }
            } else {
                log.warn("[通知投送] 班级 [ID: {}] 尚未绑定物理教室大屏设备", classId);
            }
        }

        log.info("[通知投送] 通知投送成功 [NoticeId: {}, 目标班级数: {}]", record.getId(), dto.getClassIds().size());
        return getNoticeDetail(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleAck(NoticeAckDTO ackDTO) {
        String uuid = ackDTO.getDeviceUuid();
        Long noticeId = ackDTO.getNoticeId();

        SysClassroomDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getDeviceUuid, uuid));

        if (device == null) {
            log.warn("[ACK回执] 未知设备回传 ACK [UUID: {}]", uuid);
            return;
        }

        // 更新回执状态为 DISPLAYED
        ackMapper.update(null, new LambdaUpdateWrapper<NoticeAck>()
                .eq(NoticeAck::getNoticeId, noticeId)
                .eq(NoticeAck::getClassroomId, device.getId())
                .set(NoticeAck::getStatus, ackDTO.getStatus())
                .set(NoticeAck::getDisplayedAt, LocalDateTime.now())
                .set(NoticeAck::getErrorMsg, ackDTO.getErrorMsg()));

        log.info("[ACK回执] 大屏展示回执确认成功 [NoticeId: {}, 教室: {}, 状态: {}]",
                noticeId, device.getRoomName(), ackDTO.getStatus());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recallNotice(Long noticeId, Long teacherId) {
        NoticeRecord record = getById(noticeId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        boolean isAdmin = SecurityUserContext.isSuperAdmin() || SecurityUserContext.isSchoolAdmin();
        if (!isAdmin && (teacherId == null || !record.getSenderId().equals(teacherId))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅能撤回自己发起的通知");
        }

        record.setIsRecalled(1);
        updateById(record);

        // 向所有相关大屏下发撤回关闭信令
        Map<String, Object> recallPayload = Map.of(
                "action", "RECALL_NOTICE",
                "noticeId", noticeId
        );

        List<NoticeAck> acks = ackMapper.selectList(new LambdaQueryWrapper<NoticeAck>()
                .eq(NoticeAck::getNoticeId, noticeId));

        com.campus.notice.mq.NoticeMqProducer mqProducer = mqProducerProvider.getIfAvailable();
        for (NoticeAck ack : acks) {
            SysClassroomDevice device = deviceMapper.selectById(ack.getClassroomId());
            if (device != null) {
                if (mqProducer != null) {
                    Map<String, Object> broadcastMsg = new HashMap<>(recallPayload);
                    broadcastMsg.put("targetDeviceUuid", device.getDeviceUuid());
                    mqProducer.publishBroadcastSignal(broadcastMsg);
                } else {
                    sessionManager.sendToDevice(device.getDeviceUuid(), recallPayload);
                }
            }
        }

        log.info("[通知撤回] 教师 [ID: {}] 成功撤回通知 [NoticeId: {}]", teacherId, noticeId);
    }

    @Override
    public NoticeDetailVO getNoticeDetail(Long noticeId) {
        NoticeRecord record = getById(noticeId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知记录不存在");
        }

        // 数据权限隔离：若当前登录者为教师，且非超管/校管理员，仅允许查看自己发起的通知详情与回执
        boolean isAdmin = SecurityUserContext.isSuperAdmin() || SecurityUserContext.isSchoolAdmin();
        if (!isAdmin && SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            Long currentTeacherId = SecurityUserContext.getUserId();
            if (currentTeacherId != null && !currentTeacherId.equals(record.getSenderId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权查看其他教师的通知审计回执明细");
            }
        }

        NoticeDetailVO vo = new NoticeDetailVO();
        BeanUtils.copyProperties(record, vo);

        // 获取 ACK 清单
        List<NoticeAck> acks = ackMapper.selectList(new LambdaQueryWrapper<NoticeAck>()
                .eq(NoticeAck::getNoticeId, noticeId));

        vo.setTotalAckCount(acks.size());
        vo.setDisplayedCount((int) acks.stream().filter(a -> "DISPLAYED".equalsIgnoreCase(a.getStatus())).count());

        List<NoticeDetailVO.AckItemVO> items = new ArrayList<>();
        List<String> classNames = new ArrayList<>();

        for (NoticeAck ack : acks) {
            NoticeDetailVO.AckItemVO item = new NoticeDetailVO.AckItemVO();
            item.setClassroomId(ack.getClassroomId());
            item.setStatus(ack.getStatus());
            item.setDisplayedAt(ack.getDisplayedAt());
            item.setErrorMsg(ack.getErrorMsg());

            SysClass c = classMapper.selectById(ack.getClassId());
            if (c != null) {
                String className = c.getDisplayName();
                item.setClassName(className);
                if (!classNames.contains(className)) {
                    classNames.add(className);
                }
            }

            SysClassroomDevice device = deviceMapper.selectById(ack.getClassroomId());
            if (device != null) {
                item.setRoomName(device.getRoomName());
            } else {
                item.setRoomName("未绑定设备");
            }

            items.add(item);
        }

        vo.setTargetClassNames(classNames);
        vo.setAckList(items);
        return vo;
    }

    @Override
    public List<NoticeDetailVO> getTeacherNoticeHistory(Long teacherId, Long schoolId) {
        Long targetTeacherId = teacherId;
        Long targetSchoolId = schoolId != null ? schoolId : 1L;
        if (SecurityUserContext.get() != null && "TEACHER".equalsIgnoreCase(SecurityUserContext.getRole())) {
            targetTeacherId = SecurityUserContext.getUserId();
            if (SecurityUserContext.getSchoolId() != null && SecurityUserContext.getSchoolId() > 0) {
                targetSchoolId = SecurityUserContext.getSchoolId();
            }
        }

        LambdaQueryWrapper<NoticeRecord> wrapper = new LambdaQueryWrapper<NoticeRecord>()
                .eq(NoticeRecord::getSchoolId, targetSchoolId)
                .orderByDesc(NoticeRecord::getCreatedAt)
                .last("LIMIT 100");

        if (targetTeacherId != null) {
            wrapper.eq(NoticeRecord::getSenderId, targetTeacherId);
        }

        List<NoticeRecord> records = list(wrapper);

        List<NoticeDetailVO> result = new ArrayList<>();
        for (NoticeRecord r : records) {
            result.add(getNoticeDetail(r.getId()));
        }
        return result;
    }
}
