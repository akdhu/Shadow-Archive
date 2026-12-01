package com.akdhu.mvc.component.impl;

import com.akdhu.mvc.constant.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class OrderConsumerWorker implements Runnable{
    private final StringRedisTemplate redisTemplate;
    private  final StreamMsgHandler msgHandler;

    public OrderConsumerWorker(StringRedisTemplate redisTemplate, StreamMsgHandler msgHandler) {
        this.redisTemplate = redisTemplate;
        this.msgHandler = msgHandler;
    }

    @Override
    public void run() {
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
                msgHandler.handle(record);
            }
        }
    }
}
