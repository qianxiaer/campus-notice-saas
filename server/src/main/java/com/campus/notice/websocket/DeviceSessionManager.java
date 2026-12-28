package com.campus.notice.websocket;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 教室大屏 WebSocket 会话长连接管理器
 */
@Slf4j
@Component
public class DeviceSessionManager {

    /** key: deviceUuid, value: WebSocketSession */
    private static final Map<String, WebSocketSession> DEVICE_SESSION_MAP = new ConcurrentHashMap<>();

    /** key: sessionId, value: deviceUuid */
    private static final Map<String, String> SESSION_DEVICE_MAP = new ConcurrentHashMap<>();

    /** key: classId, value: deviceUuid (单班级通常对应单物理大屏) */
    private static final Map<Long, String> CLASS_DEVICE_MAP = new ConcurrentHashMap<>();

    /**
     * 注册大屏长连接会话
     */
    public void register(String deviceUuid, Long classId, WebSocketSession session) {
        DEVICE_SESSION_MAP.put(deviceUuid, session);
        SESSION_DEVICE_MAP.put(session.getId(), deviceUuid);
        if (classId != null) {
            CLASS_DEVICE_MAP.put(classId, deviceUuid);
        }
        log.info("[WebSocket] 教室大屏连接注册成功 [UUID: {}, ClassId: {}, SessionId: {}]", deviceUuid, classId, session.getId());
    }

    /**
     * 移除断开的大屏会话
     */
    public String unregister(WebSocketSession session) {
        String deviceUuid = SESSION_DEVICE_MAP.remove(session.getId());
        if (deviceUuid != null) {
            DEVICE_SESSION_MAP.remove(deviceUuid);
            // 清理班级绑定缓存
            CLASS_DEVICE_MAP.values().removeIf(uuid -> uuid.equals(deviceUuid));
            log.info("[WebSocket] 教室大屏断开连接 [UUID: {}, SessionId: {}]", deviceUuid, session.getId());
        }
        return deviceUuid;
    }

    /**
     * 动态更新班级与设备的长连接映射 (配对激活或升学轮转时)
     */
    public void updateClassMapping(Long classId, String deviceUuid) {
        if (classId != null && deviceUuid != null) {
            CLASS_DEVICE_MAP.put(classId, deviceUuid);
        }
    }

    /**
     * 清理指定班级的长连接绑定映射 (解绑时使用)
     */
    public void removeClassMapping(Long classId) {
        if (classId != null) {
            CLASS_DEVICE_MAP.remove(classId);
        }
    }

    /**
     * 判断设备是否在线
     */
    public boolean isDeviceOnline(String deviceUuid) {
        WebSocketSession session = DEVICE_SESSION_MAP.get(deviceUuid);
        return session != null && session.isOpen();
    }

    /**
     * 针对指定设备 UUID 发送信令/消息
     */
    public boolean sendToDevice(String deviceUuid, Object messagePayload) {
        WebSocketSession session = DEVICE_SESSION_MAP.get(deviceUuid);
        if (session != null && session.isOpen()) {
            try {
                String jsonStr = JSONUtil.toJsonStr(messagePayload);
                synchronized (session) {
                    session.sendMessage(new TextMessage(jsonStr));
                }
                log.info("[WebSocket] 成功推送消息至大屏 [UUID: {}]", deviceUuid);
                return true;
            } catch (IOException e) {
                log.error("[WebSocket] 推送消息至大屏异常 [UUID: {}]: {}", deviceUuid, e.getMessage());
            }
        } else {
            log.warn("[WebSocket] 目标大屏不在线，跳过推送 [UUID: {}]", deviceUuid);
        }
        return false;
    }

    /**
     * 针对指定班级 ID 发送消息
     */
    public boolean sendToClass(Long classId, Object messagePayload) {
        String deviceUuid = CLASS_DEVICE_MAP.get(classId);
        if (deviceUuid != null) {
            return sendToDevice(deviceUuid, messagePayload);
        }
        log.warn("[WebSocket] 班级未找到在线大屏映射 [ClassId: {}]", classId);
        return false;
    }

    /**
     * 向所有在线大屏广播 (全校广播)
     */
    public int broadcastAll(Object messagePayload) {
        String jsonStr = JSONUtil.toJsonStr(messagePayload);
        int successCount = 0;
        for (Map.Entry<String, WebSocketSession> entry : DEVICE_SESSION_MAP.entrySet()) {
            WebSocketSession session = entry.getValue();
            if (session != null && session.isOpen()) {
                try {
                    synchronized (session) {
                        session.sendMessage(new TextMessage(jsonStr));
                    }
                    successCount++;
                } catch (IOException e) {
                    log.error("[WebSocket] 广播推送至大屏失败 [UUID: {}]: {}", entry.getKey(), e.getMessage());
                }
            }
        }
        return successCount;
    }

    /**
     * 获取当前所有在线的设备 UUID 列表
     */
    public Collection<String> getOnlineDeviceUuids() {
        return DEVICE_SESSION_MAP.keySet();
    }

    /**
     * 获取当前在线大屏数量
     */
    public int getOnlineCount() {
        return DEVICE_SESSION_MAP.size();
    }
}
