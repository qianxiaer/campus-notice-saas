package com.campus.notice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 企业级分布式消息总线配置
 * 仅在 campus.mq.enabled=true 时激活，实现跨节点 WebSocket 信令穿透与 ACK 削峰落库
 */
@Configuration
@ConditionalOnProperty(name = "campus.mq.enabled", havingValue = "true")
public class RabbitMqConfig {

    /** 跨节点广播交换机 (Fanout) - 用于向所有后端集群实例分发大屏展示/撤回信令 */
    public static final String NOTICE_FANOUT_EXCHANGE = "campus.notice.broadcast";

    /** ACK 回执直连交换机 (Direct) */
    public static final String NOTICE_DIRECT_EXCHANGE = "campus.notice.direct";

    /** ACK 回执缓冲队列 (用于大屏瞬时突发回执平滑削峰落库) */
    public static final String ACK_QUEUE = "campus.notice.ack.queue";
    public static final String ACK_ROUTING_KEY = "notice.ack";

    /** 声明 Fanout 广播交换机 */
    @Bean
    public FanoutExchange noticeFanoutExchange() {
        return new FanoutExchange(NOTICE_FANOUT_EXCHANGE, true, false);
    }

    /** 声明当前后端实例独占的匿名广播队列 (集群各节点各有一份) */
    @Bean
    public Queue instanceBroadcastQueue() {
        return new AnonymousQueue();
    }

    /** 将当前实例的独占队列绑定到广播交换机 */
    @Bean
    public Binding bindingInstanceQueue(Queue instanceBroadcastQueue, FanoutExchange noticeFanoutExchange) {
        return BindingBuilder.bind(instanceBroadcastQueue).to(noticeFanoutExchange);
    }

    /** 声明 ACK Direct 交换机 */
    @Bean
    public DirectExchange noticeDirectExchange() {
        return new DirectExchange(NOTICE_DIRECT_EXCHANGE, true, false);
    }

    /** 声明 ACK 削峰持久化队列 */
    @Bean
    public Queue ackQueue() {
        return QueueBuilder.durable(ACK_QUEUE).build();
    }

    /** 绑定 ACK 队列至 Direct 交换机 */
    @Bean
    public Binding bindingAckQueue(Queue ackQueue, DirectExchange noticeDirectExchange) {
        return BindingBuilder.bind(ackQueue).to(noticeDirectExchange).with(ACK_ROUTING_KEY);
    }

    /** 配置统一的 JSON 消息序列化转换器 */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
