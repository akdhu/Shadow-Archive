package com.akdhu.mvc.component;

import com.akdhu.mvc.constant.Constants;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class OrderHandler {
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private OrderInsertDB orderInsert;

    private ExecutorService workerPool;

    @PostConstruct
    public void initConsumerGroup() {
        log.info("初始化订单消费组");
        try {
            redisTemplate.opsForStream().createGroup(Constants.ORDER_QUEUE_KEY, Constants.ORDER_GROUP);
        } catch (Exception e) {
            log.warn("组已存在");
        }
        log.info("启动消费线程");
        workerPool = new ThreadPoolExecutor(
                4,
                4,
                0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1000),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        log.info("启动消费者组");
        OrderConsume consume = new OrderConsume();
        new Thread(consume).start();

        log.info("启动pending补偿巡检");
        Compensate compensate = new Compensate();
        new Thread(compensate).start();
    }

    // 消费线程
    class OrderConsume implements Runnable {

        @Override
        public void run() {
            log.info("启用循环消费");
            int instanceId = System.identityHashCode(this);
            log.info("获取实例唯一id ->{}", instanceId);
            while (true) {
                List<MapRecord<String, Object, Object>> read = redisTemplate.opsForStream().read(
                        Consumer.from(Constants.ORDER_GROUP, Constants.CONSUMER_NAME + "-" + instanceId),
                        StreamReadOptions.empty().block(Duration.ofSeconds(10L)),
                        StreamOffset.create(Constants.ORDER_QUEUE_KEY, ReadOffset.lastConsumed())
                );
                if (null == read || read.isEmpty()) {
                    // 没有消息执行下次循环
                    continue;
                }
                for (MapRecord<String, Object, Object> record : read) {
                    log.info("发现消息， id->{}", record.getId());

                    log.info("处理订单");
                    // 把订单处理提交给线程池
                    final MapRecord<String, Object, Object> rec = record;
                    workerPool.submit(() -> {
                        try {
                            Map<Object, Object> msgMap = rec.getValue();
                            orderInsert.handleOrder(msgMap);

                            redisTemplate.opsForStream().acknowledge(
                                    Constants.ORDER_QUEUE_KEY,
                                    Constants.ORDER_GROUP,
                                    rec.getId()
                            );
                            log.info("消息{}已处理", rec.getId());
                        } catch (Exception e) {
                            log.error("订单处理失败，消息id:{}\n原因:{}", rec.getId(),e.getCause().toString());
                        }
                    });

                }
            }
        }
    }

    // 巡检线程
    class Compensate implements Runnable {
        @Override
        public void run() {
            compensatePending();
        }
        @Scheduled(fixedDelay = 120000,initialDelay =60000 )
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
                        PendingMessages pendingMsg = redisTemplate.opsForStream().pending(
                                Constants.ORDER_QUEUE_KEY,
                                Consumer.from(Constants.ORDER_GROUP, consumer),
                                Range.unbounded(),
                                Long.MAX_VALUE);
                        if (null == pendingMsg || pendingMsg.isEmpty()) {
                            log.warn("消费者没有未处理的消息");
                            return;
                        }

                        // 转移消息所有权

                        pendingMsg.get().forEach(msg -> {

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

                                workerPool.submit(() -> {
                                    try {
                                        Map<Object, Object> value = rec.getValue();
                                        orderInsert.handleOrder(value);
                                        redisTemplate.opsForStream().acknowledge(
                                                Constants.ORDER_QUEUE_KEY,
                                                Constants.ORDER_GROUP,
                                                rec.getId()
                                        );
                                        log.info("消息{}补偿成功", rec.getId());
                                    } catch (Exception e) {
                                        log.error("消息{}补偿失败", rec.getId());
                                        throw new RuntimeException(e);
                                    }

                                });
                            });
                        });

                    }
            );
        }
    }
}
