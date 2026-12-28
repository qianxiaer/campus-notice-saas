package com.campus.notice.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.common.BusinessException;
import com.campus.notice.common.RedisUtil;
import com.campus.notice.common.ResultCode;
import com.campus.notice.mapper.SysClassMapper;
import com.campus.notice.mapper.SysClassroomDeviceMapper;
import com.campus.notice.mapper.SysSchoolMapper;
import com.campus.notice.mapper.SysTeacherClassMapper;
import com.campus.notice.model.dto.DevicePairDTO;
import com.campus.notice.model.dto.DeviceRegisterDTO;
import com.campus.notice.model.dto.DeviceRelocateDTO;
import com.campus.notice.model.entity.SysClass;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.entity.SysSchool;
import com.campus.notice.model.entity.SysTeacherClass;
import com.campus.notice.model.vo.DeviceInfoVO;
import com.campus.notice.service.ISysClassroomDeviceService;
import com.campus.notice.websocket.DeviceSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 物理空间与大屏设备管理服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysClassroomDeviceServiceImpl extends ServiceImpl<SysClassroomDeviceMapper, SysClassroomDevice>
        implements ISysClassroomDeviceService {

    private final SysClassMapper classMapper;
    private final SysSchoolMapper schoolMapper;
    private final SysTeacherClassMapper teacherClassMapper;
    private final DeviceSessionManager sessionManager;
    private final RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeviceInfoVO registerOrGetDevice(DeviceRegisterDTO dto) {
        String uuid = dto.getDeviceUuid();
        SysClassroomDevice device = getByDeviceUuid(uuid);

        if (device == null) {
            // 新大屏首次启动: 创建设备记录并生成6位配对码，属于未配对公共设备池 (未被任何学校认领)
            device = new SysClassroomDevice();
            device.setSchoolId(null);
            device.setRoomName("未命名物理教室");
            device.setDeviceUuid(uuid);
            device.setDeviceType(dto.getDeviceType() != null ? dto.getDeviceType() : "WINDOWS");
            device.setIsOnline(1);
            device.setLastHeartbeatAt(LocalDateTime.now());
            device.setPairCode(RandomUtil.randomNumbers(6));
            device.setPairCodeExpireAt(LocalDateTime.now().plusMinutes(10));
            save(device);
            log.info("[设备注册] 首次发现大屏设备 [UUID: {}]，生成6位配对码: {}", uuid, device.getPairCode());
        } else {
            // 已存在设备: 更新心跳
            device.setIsOnline(1);
            device.setLastHeartbeatAt(LocalDateTime.now());
            // 如果未绑定班级且配对码已过期，重新生成6位配对码
            if (device.getCurrentClassId() == null) {
                if (device.getPairCode() == null || device.getPairCodeExpireAt() == null
                        || device.getPairCodeExpireAt().isBefore(LocalDateTime.now())) {
                    device.setPairCode(RandomUtil.randomNumbers(6));
                    device.setPairCodeExpireAt(LocalDateTime.now().plusMinutes(10));
                }
            }
            updateById(device);
        }

        return convertToVO(device);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generatePairCode(String deviceUuid) {
        SysClassroomDevice device = getByDeviceUuid(deviceUuid);
        if (device == null) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND);
        }
        String pairCode = RandomUtil.randomNumbers(6);
        device.setPairCode(pairCode);
        device.setPairCodeExpireAt(LocalDateTime.now().plusMinutes(5));
        updateById(device);

        // Redis 存储 6 位动态配对码 -> deviceUuid，设置 300秒(5分钟) 自动TTL过期
        redisUtil.setEx("device:pair:code:" + pairCode, deviceUuid, 300);
        log.info("[设备配对] 大屏刷新6位配对码已写入Redis [UUID: {}, PairCode: {}, TTL: 300s]", deviceUuid, pairCode);
        return pairCode;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeviceInfoVO pairDevice(DevicePairDTO dto) {
        String pairCode = dto.getPairCode().trim();
        String redisKey = "device:pair:code:" + pairCode;

        // 优先从 Redis 极速获取关联的 deviceUuid
        String cachedUuid = redisUtil.getString(redisKey);
        SysClassroomDevice device = null;
        if (cachedUuid != null) {
            device = getByDeviceUuid(cachedUuid);
        }
        // 若 Redis 未命中，降级回查 MySQL (双轨兼容)
        if (device == null) {
            device = getOne(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getPairCode, pairCode));
        }

        if (device == null) {
            throw new BusinessException(ResultCode.PAIR_CODE_INVALID, "未找到该配对码对应的大屏设备或已失效");
        }

        if (device.getPairCodeExpireAt() != null && device.getPairCodeExpireAt().isBefore(LocalDateTime.now()) && cachedUuid == null) {
            throw new BusinessException(ResultCode.PAIR_CODE_EXPIRED, "该配对码已过期，请让大屏重新生成");
        }

        SysClass targetClass = classMapper.selectById(dto.getClassId());
        if (targetClass == null) {
            throw new BusinessException(ResultCode.CLASS_NOT_FOUND, "绑定的目标班级不存在");
        }

        // 校验教师权限：若传入操作教师ID，该教师必须任教于该班级，禁止越权认领其他班级
        if (dto.getTeacherId() != null) {
            Long teacherClassCount = teacherClassMapper.selectCount(new LambdaQueryWrapper<SysTeacherClass>()
                    .eq(SysTeacherClass::getTeacherId, dto.getTeacherId())
                    .eq(SysTeacherClass::getClassId, dto.getClassId())
                    .ne(SysTeacherClass::getStatus, "EXPIRED"));
            if (teacherClassCount == null || teacherClassCount == 0) {
                throw new BusinessException(ResultCode.FORBIDDEN, "您无权为非本人任教的班级认领大屏设备");
            }
        }

        // 校验学校大屏设备装机配额上限
        if (device.getSchoolId() == null || !device.getSchoolId().equals(dto.getSchoolId())) {
            SysSchool school = schoolMapper.selectById(dto.getSchoolId());
            int quota = (school != null && school.getMaxDeviceQuota() != null) ? school.getMaxDeviceQuota() : 50;
            long currentCount = count(new LambdaQueryWrapper<SysClassroomDevice>()
                    .eq(SysClassroomDevice::getSchoolId, dto.getSchoolId()));
            if (currentCount >= quota) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        String.format("本校大屏装机数已达授权配额上限 (%d 台)，请在后台解绑闲置设备或联系平台扩容", quota));
            }
        }

        // 完成绑定: 关联物理教室名和班级ID，清空配对码
        lambdaUpdate()
                .eq(SysClassroomDevice::getId, device.getId())
                .set(SysClassroomDevice::getSchoolId, dto.getSchoolId())
                .set(SysClassroomDevice::getRoomName, dto.getRoomName())
                .set(SysClassroomDevice::getCurrentClassId, dto.getClassId())
                .set(SysClassroomDevice::getPairCode, null)
                .set(SysClassroomDevice::getPairCodeExpireAt, null)
                .set(SysClassroomDevice::getUpdatedAt, LocalDateTime.now())
                .update();

        // 原子核销清理 Redis 配对码缓存
        redisUtil.del(redisKey);

        // 同步通知 WebSocket 映射更新
        sessionManager.updateClassMapping(dto.getClassId(), device.getDeviceUuid());

        // 向大屏下发激活成功信令
        sessionManager.sendToDevice(device.getDeviceUuid(), Map.of(
                "action", "PAIRED_SUCCESS",
                "roomName", device.getRoomName(),
                "classId", targetClass.getId(),
                "className", targetClass.getDisplayName()
        ));

        log.info("[设备配对] 配对成功！物理位置: {}, 入驻班级: {}, 设备UUID: {}",
                device.getRoomName(), targetClass.getDisplayName(), device.getDeviceUuid());

        // 若传入操作教师ID，自动建立教师与该班级的任教关联（如果尚未关联）
        if (dto.getTeacherId() != null) {
            Long count = teacherClassMapper.selectCount(new LambdaQueryWrapper<SysTeacherClass>()
                    .eq(SysTeacherClass::getTeacherId, dto.getTeacherId())
                    .eq(SysTeacherClass::getClassId, dto.getClassId()));
            if (count == null || count == 0) {
                SysTeacherClass tc = new SysTeacherClass();
                tc.setSchoolId(dto.getSchoolId());
                tc.setTeacherId(dto.getTeacherId());
                tc.setClassId(dto.getClassId());
                SysSchool school = schoolMapper.selectById(dto.getSchoolId());
                String year = (school != null && school.getCurrentAcademicYear() != null)
                        ? school.getCurrentAcademicYear() : "2026-2027";
                tc.setAcademicYear(year);
                tc.setRoleType("HEAD");
                tc.setStatus("ACTIVE");
                tc.setCreatedAt(LocalDateTime.now());
                tc.setUpdatedAt(LocalDateTime.now());
                teacherClassMapper.insert(tc);
                log.info("[设备配对] 自动为教师 [ID: {}] 绑定任教班级 [ID: {}, 名称: {}]",
                        dto.getTeacherId(), targetClass.getId(), targetClass.getDisplayName());
            }
        }

        return convertToVO(device);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeviceInfoVO relocateDevice(DeviceRelocateDTO dto) {
        String uuid = dto.getDeviceUuid().trim();
        SysClassroomDevice device = getByDeviceUuid(uuid);
        if (device == null) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND, "未找到该大屏设备");
        }

        Long targetClassId = dto.getClassId() != null ? dto.getClassId() : device.getCurrentClassId();
        SysClass targetClass = targetClassId != null ? classMapper.selectById(targetClassId) : null;
        if (dto.getClassId() != null && (targetClass == null || !targetClass.getSchoolId().equals(dto.getSchoolId()))) {
            throw new BusinessException(ResultCode.CLASS_NOT_FOUND, "目标班级不存在或不属于当前学校");
        }

        // 更新大屏信息：物理空间名、入驻班级、学校ID，清空历史配对码
        if (dto.getSchoolId() != null) {
            device.setSchoolId(dto.getSchoolId());
        }
        if (dto.getRoomName() != null && !dto.getRoomName().trim().isEmpty()) {
            device.setRoomName(dto.getRoomName().trim());
        }
        if (dto.getClassId() != null) {
            device.setCurrentClassId(dto.getClassId());
            device.setPairCode(null);
            device.setPairCodeExpireAt(null);
            // 同步更新 WebSocket 内存映射
            sessionManager.updateClassMapping(dto.getClassId(), device.getDeviceUuid());
        }
        device.setUpdatedAt(LocalDateTime.now());
        updateById(device);

        // 向大屏下发调迁更名/更新成功信令 (触发大屏本地更新班级与教室)
        java.util.Map<String, Object> syncMsg = new java.util.HashMap<>();
        syncMsg.put("action", "PAIRED_SUCCESS");
        syncMsg.put("roomName", device.getRoomName());
        syncMsg.put("classId", targetClass != null ? targetClass.getId() : 0L);
        syncMsg.put("className", targetClass != null ? targetClass.getDisplayName() : "未入驻");
        sessionManager.sendToDevice(device.getDeviceUuid(), syncMsg);

        log.info("[设备调迁/改名] 管理员维护大屏成功 [UUID: {}], 物理教室: {}, 入驻班级: {}",
                device.getDeviceUuid(), device.getRoomName(), targetClass != null ? targetClass.getDisplayName() : "未入驻");

        return convertToVO(device);
    }

    @Override
    public void updateHeartbeat(String deviceUuid, boolean isOnline) {
        lambdaUpdate()
                .eq(SysClassroomDevice::getDeviceUuid, deviceUuid)
                .set(SysClassroomDevice::getIsOnline, isOnline ? 1 : 0)
                .set(SysClassroomDevice::getLastHeartbeatAt, LocalDateTime.now())
                .update();
    }

    @Override
    public SysClassroomDevice getByDeviceUuid(String deviceUuid) {
        return getOne(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getDeviceUuid, deviceUuid));
    }

    @Override
    public SysClassroomDevice getByClassId(Long classId) {
        return getOne(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getCurrentClassId, classId));
    }

    @Override
    public List<DeviceInfoVO> getSchoolDevices(Long schoolId) {
        List<SysClassroomDevice> list = list(new LambdaQueryWrapper<SysClassroomDevice>()
                .eq(SysClassroomDevice::getSchoolId, schoolId)
                .orderByDesc(SysClassroomDevice::getLastHeartbeatAt));

        if (list.isEmpty()) {
            return List.of();
        }

        // 批量查询班级名称
        List<Long> classIds = list.stream()
                .map(SysClassroomDevice::getCurrentClassId)
                .filter(java.util.Objects::nonNull)
                .toList();

        Map<Long, String> classNameMap = classIds.isEmpty() ? Map.of() :
                classMapper.selectBatchIds(classIds).stream()
                        .collect(Collectors.toMap(SysClass::getId, SysClass::getDisplayName));

        List<DeviceInfoVO> result = new ArrayList<>();
        for (SysClassroomDevice d : list) {
            DeviceInfoVO vo = convertToVO(d);
            if (d.getCurrentClassId() != null) {
                String cName = classNameMap.get(d.getCurrentClassId());
                vo.setCurrentClassName(cName);
                vo.setClassName(cName);
            }
            // 实时以 WebSocket Session 在线状态为准
            boolean activeOnline = sessionManager.isDeviceOnline(d.getDeviceUuid());
            vo.setIsOnline(activeOnline ? 1 : d.getIsOnline());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindDevice(com.campus.notice.model.dto.DeviceUnbindDTO dto) {
        String uuid = dto.getDeviceUuid().trim();
        SysClassroomDevice device = getByDeviceUuid(uuid);
        if (device == null) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND, "未找到该大屏设备");
        }
        if (device.getSchoolId() == null || !device.getSchoolId().equals(dto.getSchoolId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该设备不属于当前学校或已被解绑");
        }

        Long oldClassId = device.getCurrentClassId();
        String oldRoomName = device.getRoomName();

        // 1. 解除学校归属与班级绑定，重置为公共池未命名状态（释放学校设备配额）
        String newPairCode = RandomUtil.randomNumbers(6);
        LocalDateTime expireAt = LocalDateTime.now().plusMinutes(10);
        LocalDateTime now = LocalDateTime.now();

        lambdaUpdate()
                .eq(SysClassroomDevice::getId, device.getId())
                .set(SysClassroomDevice::getSchoolId, null)
                .set(SysClassroomDevice::getCurrentClassId, null)
                .set(SysClassroomDevice::getRoomName, "未命名物理教室")
                .set(SysClassroomDevice::getPairCode, newPairCode)
                .set(SysClassroomDevice::getPairCodeExpireAt, expireAt)
                .set(SysClassroomDevice::getUpdatedAt, now)
                .update();

        redisUtil.setEx("device:pair:code:" + newPairCode, uuid, 600);

        // 3. 清理 WebSocket 班级长连接映射
        if (oldClassId != null) {
            sessionManager.removeClassMapping(oldClassId);
        }

        // 4. 若设备在线，下发 UNPAIRED_NOTICE 信令通知现场大屏
        java.util.Map<String, Object> unpairMsg = new java.util.HashMap<>();
        unpairMsg.put("action", "UNPAIRED_NOTICE");
        unpairMsg.put("pairCode", newPairCode);
        unpairMsg.put("message", "设备已从学校解绑并置为闲置状态");
        sessionManager.sendToDevice(uuid, unpairMsg);

        log.info("[设备解绑/置为闲置] 成功将大屏设备移出学校 [UUID: {}, 原学校ID: {}, 原教室: {}, 原班级ID: {}]，已生成新配对码: {}",
                uuid, dto.getSchoolId(), oldRoomName, oldClassId, newPairCode);
    }

    private DeviceInfoVO convertToVO(SysClassroomDevice device) {
        DeviceInfoVO vo = new DeviceInfoVO();
        BeanUtils.copyProperties(device, vo);
        vo.setIsPairing(device.getPairCode() != null && device.getCurrentClassId() == null);
        vo.setIsPaired(device.getCurrentClassId() != null);
        if (device.getCurrentClassId() != null) {
            SysClass c = classMapper.selectById(device.getCurrentClassId());
            if (c != null) {
                vo.setCurrentClassName(c.getDisplayName());
                vo.setClassName(c.getDisplayName());
            }
        }
        return vo;
    }
}
