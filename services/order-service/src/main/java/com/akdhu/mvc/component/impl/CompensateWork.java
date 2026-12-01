package com.akdhu.mvc.component.impl;

import com.akdhu.mvc.constant.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.NonNull;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;


@Slf4j
@Component
public class CompensateWork {
    private final StringRedisTemplate redisTemplate;

    private final StreamMsgHandler streamMsgHandler;

    public CompensateWork(StringRedisTemplate redisTemplate, StreamMsgHandler streamMsgHandler) {
        this.redisTemplate = redisTemplate;
        this.streamMsgHandler = streamMsgHandler;
    }

    /**
     * XPending巡检线程扫描异常订单消息
     * 每12分钟扫描一次查询并转移消息所有权处理
     * */
    @Scheduled(fixedDelay = 120000, initialDelay = 60000)
    void compensatePending() {
        // 查询未处理的消息
        log.info("查询pending消息");
        PendingMessagesSummary summary = redisTemplate.opsForStream().pending(
                Constants.ORDER_QUEUE_KEY,
                Constants.ORDER_GROUP
        );
        if (null == summary || summary.getPendingMessagesPerConsumer().isEmpty()) {
            // 没有找到未处理的消息
            log.warn("没有需要处理的消息");
            return;
        }
        // 遍历所有consumer获取待处理的消息
        log.info("获取所有consumer的消息");
        summary.getPendingMessagesPerConsumer().forEach(
                (consumer, v) -> {
                    // 获取指定消费者未处理的消息
                    PendingMessages pendingMsg = processConsumerMsg(consumer);
                    if (null == pendingMsg || pendingMsg.isEmpty()) {
                        log.warn("消费者没有未处理的消息");
                        return;
                    }

                    // 转移消息所有权
                    pendingMsg.get().forEach(this::moveAndHandleMsg);

                }
        );
    }

    private void moveAndHandleMsg(PendingMessage msg) {
        log.info("转移消费者{}未处理消息的所有权", msg.getConsumerName());
        // 逐条处理
        List<MapRecord<String, Object, Object>> pendingRecords = redisTemplate.opsForStream().claim(
                Constants.ORDER_QUEUE_KEY,
                Constants.ORDER_GROUP,
                Constants.CONSUMER_CONVERT_NAME, // 目标消费者
                Duration.ofMinutes(5L),
                msg.getId()
        );
        // 处理转移过来的消息
        log.info("处理转移消息 ->{}", msg.getIdAsString());
        pendingRecords.forEach(rec -> {
            streamMsgHandler.handle(rec);
        });
    }

    @NonNull
    private PendingMessages processConsumerMsg(String consumer) {
        PendingMessages pendingMsg = redisTemplate.opsForStream().pending(
                Constants.ORDER_QUEUE_KEY,
                Consumer.from(Constants.ORDER_GROUP, consumer),
                Range.unbounded(),
                Long.MAX_VALUE);
        return pendingMsg;
    }
}
