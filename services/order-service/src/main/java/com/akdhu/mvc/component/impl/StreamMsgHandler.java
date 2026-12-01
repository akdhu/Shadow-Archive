package com.akdhu.mvc.component.impl;


import com.akdhu.mvc.component.MsgHandle;
import com.akdhu.mvc.component.OrderInsertDB;
import com.akdhu.mvc.constant.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.concurrent.ExecutorService;


@Slf4j
@Component
public class StreamMsgHandler implements MsgHandle {
    private final StringRedisTemplate redisTemplate;
    private final OrderInsertDB orderInsertDB;
    private final ExecutorService threadPool;

    public StreamMsgHandler(StringRedisTemplate redisTemplate, OrderInsertDB orderInsertDB, @Qualifier("orderThreadPool") ExecutorService threadPool) {
        this.redisTemplate = redisTemplate;
        this.orderInsertDB = orderInsertDB;
        this.threadPool = threadPool;
    }

    /**
     * 订单落库处理，上游的redis发现消息之后投递给<code>handle</code>处理落库
     * */
    @Override
    public void handle(MapRecord<String,Object,Object> record){
        log.info("发现消息， id->{}", record.getId());
        // 把订单处理提交给线程池
        final MapRecord<String, Object, Object> rec = record;
        threadPool.submit(() -> {
            try {
                // 订单落库
                orderInsertDB.handleOrder(rec.getValue());

                redisTemplate.opsForStream().acknowledge( // ACK消息
                        Constants.ORDER_QUEUE_KEY,
                        Constants.ORDER_GROUP,
                        rec.getId()
                );
                log.info("消息{}已处理", rec.getId());
            } catch (Exception e) {
                log.error("订单处理失败，消息id:{}\n原因:{}", rec.getId(), e.getCause().toString());
            }
        });
    };
}
