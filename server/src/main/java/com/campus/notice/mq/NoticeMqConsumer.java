package com.campus.notice.mq;

import com.campus.notice.config.RabbitMqConfig;
import com.campus.notice.model.dto.NoticeAckDTO;
import com.campus.notice.service.INoticeService;
import com.campus.notice.websocket.DeviceSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 校园大屏 RabbitMQ 消费者
 * 负责消费跨节点广播信令（本地路由投送）与消费 ACK 缓冲队列（异步削峰落库）
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "campus.mq.enabled", havingValue = "true")
public class NoticeMqConsumer {

    private final DeviceSessionManager sessionManager;
    private final INoticeService noticeService;

    /**
     * 监听当前节点独占的广播队列
     * 收到信令后，检查目标大屏是否恰好连接在本机节点，若是则调用 WebSocket 实时下发
     */
    @RabbitListener(queues = "#{instanceBroadcastQueue.name}")
    public void onReceiveBroadcastSignal(Map<String, Object> payload) {
        String action = (String) payload.get("action");
        String targetDeviceUuid = (String) payload.get("targetDeviceUuid");
        Long noticeId = payload.get("noticeId") != null ? Long.valueOf(payload.get("noticeId").toString()) : null;

        if (targetDeviceUuid != null && sessionManager.isDeviceOnline(targetDeviceUuid)) {
            boolean sent = sessionManager.sendToDevice(targetDeviceUuid, payload);
            if (sent) {
                log.info("[RabbitMQ 消费者] 本地节点成功将信令推送给大屏 [Action: {}, NoticeId: {}, UUID: {}]",
                        action, noticeId, targetDeviceUuid);
            }
        }
    }

    /**
     * 监听 ACK 削峰队列，异步平滑更新数据库 notice_ack 表
     */
    @RabbitListener(queues = RabbitMqConfig.ACK_QUEUE)
    public void onReceiveAck(NoticeAckDTO ackDTO) {
        log.info("[RabbitMQ 消费者] 异步消费 ACK 回执落库 [NoticeId: {}, Device: {}]",
                ackDTO.getNoticeId(), ackDTO.getDeviceUuid());
        try {
            noticeService.handleAck(ackDTO);
        } catch (Exception e) {
            log.error("[RabbitMQ 消费者] ACK 落库处理异常: {}", e.getMessage(), e);
        }
    }
}
