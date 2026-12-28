package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.dto.DevicePairDTO;
import com.campus.notice.model.dto.DeviceRegisterDTO;
import com.campus.notice.model.dto.DeviceRelocateDTO;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.model.vo.DeviceInfoVO;

import java.util.List;

/**
 * 物理空间与大屏设备管理服务
 */
public interface ISysClassroomDeviceService extends IService<SysClassroomDevice> {

    /**
     * 大屏首次握手启动注册或获取当前状态
     */
    DeviceInfoVO registerOrGetDevice(DeviceRegisterDTO dto);

    /**
     * 大屏端主动申请/刷新6位动态配对码
     */
    String generatePairCode(String deviceUuid);

    /**
     * 教师端扫码/输入6位配对码认领班级并绑定物理教室
     */
    DeviceInfoVO pairDevice(DevicePairDTO dto);

    /**
     * 管理员在后台直接调迁大屏物理教室并换绑班级 (免配对码)
     */
    DeviceInfoVO relocateDevice(DeviceRelocateDTO dto);

    /**
     * 更新大屏心跳在线状态
     */
    void updateHeartbeat(String deviceUuid, boolean isOnline);

    /**
     * 根据设备 UUID 获取设备实体
     */
    SysClassroomDevice getByDeviceUuid(String deviceUuid);

    /**
     * 根据班级ID获取对应的物理教室大屏
     */
    SysClassroomDevice getByClassId(Long classId);

    /**
     * 获取全校所有大屏列表与实时在线监控数据
     */
    List<DeviceInfoVO> getSchoolDevices(Long schoolId);

    /**
     * 管理员在后台解绑大屏设备（脱离学校归属，释放学校装机配额回公海池）
     */
    void unbindDevice(com.campus.notice.model.dto.DeviceUnbindDTO dto);
}
