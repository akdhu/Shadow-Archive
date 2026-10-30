package com.akdhu.mvc.component;

import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.ScheduleSeatMapper;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import db.ScheduleSeatDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class OrderHandler {
    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    ScheduleSeatMapper seatMapper;

    @Autowired
    ObjectMapper objectMapper;

//    @PostConstruct
    public void initConsumerGroup(){
        log.info("初始化订单消费组");
        try {
            redisTemplate.opsForStream().createGroup(Constants.ORDER_QUEUE_KEY, Constants.ORDER_GROUP);
        } catch (Exception e) {
            log.warn("组已存在");
        }
        log.info("启动消费者组");
        OrderConsume consume = new OrderConsume();
        new Thread(consume).start();
    }

    class OrderConsume implements Runnable {

        @Override
        public void run() {
            log.info("启用循环消费");
            while (true){
                List<MapRecord<String, Object, Object>> read = redisTemplate.opsForStream().read(
                        Consumer.from(Constants.ORDER_GROUP, Constants.CONSUMER_NAME),
                        StreamReadOptions.empty().block(Duration.ofSeconds(10L)),
                        StreamOffset.create(Constants.ORDER_QUEUE_KEY, ReadOffset.lastConsumed())
                );
                if (null == read || read.isEmpty()) {
                    // 没有消息执行下次循环
                    continue;
                }
                for (MapRecord<String, Object, Object> record : read) {
                    log.info("发现消息， id->{}",record.getId());

                    Map<Object, Object> msgMap = record.getValue();
                    log.info("处理订单");
                    handleOrder(msgMap);
                }
            }
        }

        private void handleOrder(Map<Object, Object> msgMap) {
            // 将座位插入座位表
                UserOrderDTO orderDTO;
            try {
                orderDTO = objectMapper.readValue((String) msgMap.get("orderDTO"), new TypeReference<UserOrderDTO>() {
                });
            } catch (JsonProcessingException e) {
                log.error("json反序列化失败");
                throw new RuntimeException(e);
            }
            ArrayList<ScheduleSeatDTO> seatDTOS = new ArrayList<>();
            for (String seat : orderDTO.getSeats()) {
                ScheduleSeatDTO seatDTO = new ScheduleSeatDTO();
                seatDTO.setScheduleId(orderDTO.getSessionId());
                seatDTO.setSeatId(seat);
                seatDTO.setStatus(2);
            }
            seatMapper.insert(seatDTOS);
            // TODO 将订单插入订单表
        }
    }
}
