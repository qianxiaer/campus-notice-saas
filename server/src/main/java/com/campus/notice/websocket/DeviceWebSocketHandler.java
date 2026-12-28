package com.campus.notice.websocket;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.campus.notice.model.dto.NoticeAckDTO;
import com.campus.notice.model.entity.SysClassroomDevice;
import com.campus.notice.mq.NoticeMqProducer;
import com.campus.notice.service.INoticeService;
import com.campus.notice.service.ISysClassroomDeviceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;

/**
 * 教室大屏专属 WebSocket 全双工通道处理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceWebSocketHandler extends TextWebSocketHandler {

    private final DeviceSessionManager sessionManager;
    private final ISysClassroomDeviceService deviceService;
    private final INoticeService noticeService;
    private final com.campus.notice.mapper.SysClassMapper classMapper;
    private final ObjectProvider<NoticeMqProducer> mqProducerProvider;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("[WebSocket] 收到大屏客户端建立连接请求 [SessionId: {}]", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if (payload == null || payload.isBlank()) {
            return;
        }

        try {
            JSONObject json = JSONUtil.parseObj(payload);
            String action = json.getStr("action", "PING").toUpperCase();
            String deviceUuid = json.getStr("deviceUuid");

            switch (action) {
                case "AUTH":
                case "REGISTER":
                    handleDeviceAuth(session, deviceUuid);
                    break;

                case "PING":
                    handlePing(session, deviceUuid);
                    break;

                case "ACK":
                    handleNoticeAck(deviceUuid, json);
                    break;

                default:
                    log.debug("[WebSocket] 未知信令指令: {}", action);
            }
        } catch (Exception e) {
            log.error("[WebSocket] 解析大屏客户端消息失败: {}, 原报文: {}", e.getMessage(), payload);
        }
    }

    private void handleDeviceAuth(WebSocketSession session, String deviceUuid) throws IOException {
        if (deviceUuid == null || deviceUuid.isBlank()) {
            sendJson(session, Map.of("action", "AUTH_FAIL", "message", "deviceUuid 不能为空"));
            return;
        }

        SysClassroomDevice device = deviceService.getByDeviceUuid(deviceUuid);
        Long classId = device != null ? device.getCurrentClassId() : null;

        sessionManager.register(deviceUuid, classId, session);
        deviceService.updateHeartbeat(deviceUuid, true);

        String className = "未绑定班级";
        if (classId != null) {
            com.campus.notice.model.entity.SysClass c = classMapper.selectById(classId);
            if (c != null && c.getDisplayName() != null) {
                className = c.getDisplayName();
            }
        }

        // 回复认证成功，带上下行配置
        sendJson(session, Map.of(
                "action", "AUTH_SUCCESS",
                "deviceUuid", deviceUuid,
                "roomName", device != null ? device.getRoomName() : "未命名物理教室",
                "classId", classId != null ? classId : 0,
                "className", className,
                "isPaired", classId != null,
                "pairCode", (device != null && device.getPairCode() != null) ? device.getPairCode() : ""
        ));
    }

    private void handlePing(WebSocketSession session, String deviceUuid) throws IOException {
        if (deviceUuid != null && !deviceUuid.isBlank()) {
            deviceService.updateHeartbeat(deviceUuid, true);
        }
        sendJson(session, Map.of("action", "PONG", "timestamp", System.currentTimeMillis()));
    }

    private void handleNoticeAck(String deviceUuid, JSONObject json) {
        Long noticeId = json.getLong("noticeId");
        String status = json.getStr("status", "DISPLAYED");
        String errorMsg = json.getStr("errorMsg");

        if (deviceUuid != null && noticeId != null) {
            NoticeAckDTO ackDTO = new NoticeAckDTO();
            ackDTO.setDeviceUuid(deviceUuid);
            ackDTO.setNoticeId(noticeId);
            ackDTO.setStatus(status);
            ackDTO.setErrorMsg(errorMsg);

            NoticeMqProducer mqProducer = mqProducerProvider.getIfAvailable();
            if (mqProducer != null) {
                mqProducer.publishAck(ackDTO);
            } else {
                noticeService.handleAck(ackDTO);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String uuid = sessionManager.unregister(session);
        if (uuid != null) {
            deviceService.updateHeartbeat(uuid, false);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("[WebSocket] 会话连接发生网络异常 [SessionId: {}]: {}", session.getId(), exception.getMessage());
    }

    private void sendJson(WebSocketSession session, Object obj) throws IOException {
        if (session.isOpen()) {
            synchronized (session) {
                session.sendMessage(new TextMessage(JSONUtil.toJsonStr(obj)));
            }
        }
    }
}
