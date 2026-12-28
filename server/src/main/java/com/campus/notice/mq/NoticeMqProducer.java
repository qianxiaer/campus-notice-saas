package com.campus.notice.mq;

import com.campus.notice.config.RabbitMqConfig;
import com.campus.notice.model.dto.NoticeAckDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 校园大屏分布式信令与 ACK 消息生产者
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "campus.mq.enabled", havingValue = "true")
public class NoticeMqProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 向 RabbitMQ 广播交换机投递大屏信令 (包含展示 SHOW_NOTICE、撤回 RECALL_NOTICE)
     * 集群下所有节点实例都将收到该信令并在本机 WebSocket 会话中精准下发
     */
    public void publishBroadcastSignal(Map<String, Object> payload) {
        try {
            log.info("[RabbitMQ 生产者] 正在广播跨节点信令: action={}, noticeId={}",
                    payload.get("action"), payload.get("noticeId"));
            rabbitTemplate.convertAndSend(RabbitMqConfig.NOTICE_FANOUT_EXCHANGE, "", payload);
        } catch (Exception e) {
            log.error("[RabbitMQ 生产者] 广播信令异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 将大屏回传的展示 ACK 推入削峰队列，平滑写入 MySQL
     */
    public void publishAck(NoticeAckDTO ackDTO) {
        try {
            log.info("[RabbitMQ 生产者] ACK 进入异步削峰队列: noticeId={}, deviceUuid={}",
                    ackDTO.getNoticeId(), ackDTO.getDeviceUuid());
            rabbitTemplate.convertAndSend(RabbitMqConfig.NOTICE_DIRECT_EXCHANGE,
                    RabbitMqConfig.ACK_ROUTING_KEY, ackDTO);
        } catch (Exception e) {
            log.error("[RabbitMQ 生产者] ACK 入队异常: {}", e.getMessage(), e);
        }
    }
}
