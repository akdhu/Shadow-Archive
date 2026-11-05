package com.akdhu.mvc.component.impl;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.mvc.component.OrderInsertDB;
import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.OrderTableMapper;
import com.akdhu.mvc.dao.ScheduleSeatMapper;
import com.akdhu.mvc.model.db.OrderTableDTO;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.model.db.ScheduleSeatDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;


@Component
@Slf4j
public class OrderInsertDBImpl implements OrderInsertDB {
    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ScheduleSeatMapper seatMapper;

    @Autowired
    private OrderTableMapper orderMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;


    @Transactional
    @Override
    public void handleOrder(Map<Object, Object> msgMap) {
        log.info("反序列化消息记录");
        UserOrderDTO orderDTO;
        try {
            orderDTO = objectMapper.readValue((String) msgMap.get("orderDTO"), new TypeReference<UserOrderDTO>() {
            });
        } catch (JsonProcessingException e) {
            log.error("json反序列化失败");
            throw new RuntimeException(e);
        }


        log.info("幂等校验");
        String orderNum = orderDTO.getOrderNum();
        Boolean ifAbsent = redisTemplate.opsForValue().setIfAbsent(
                Constants.ORDER_DB_IDEM_KEY + orderNum,
                "1",
                Duration.ofMinutes(5L)
        );
        if (Boolean.FALSE.equals(ifAbsent)) {
            log.warn("重复消息，orderNum->{}", orderNum);
            return;
        }


        ArrayList<ScheduleSeatDTO> seatDTOS = new ArrayList<>();
        for (String seat : orderDTO.getSeats()) {
            ScheduleSeatDTO seatDTO = new ScheduleSeatDTO();
            seatDTO.setScheduleId(orderDTO.getScheduleId());
            seatDTO.setSeatId(seat);
            seatDTO.setStatus(2);
            seatDTOS.add(seatDTO);
        }

        try {
            log.info("插入座位表 ->{}", seatDTOS);
            seatMapper.insert(seatDTOS);
//              将订单插入订单表

            OrderTableDTO orderTableDTO = BeanUtil.copyProperties(orderDTO, OrderTableDTO.class,"seats");
            String seatJson = objectMapper.writeValueAsString(orderDTO.getSeats());
            log.info("序列化座位 ->{}",seatJson);
            orderTableDTO.setSeats(seatJson);

            log.info("插入订单表");
            orderMapper.insert(orderTableDTO);

        } catch (DuplicateKeyException e) {

            log.warn("订单/座位 已存在，订单号 ->{}", orderNum);

            throw new RuntimeException();

        } catch (JsonProcessingException e) {

            log.error("下单座位序列化失败");

            throw new RuntimeException(e);

        }
    }
}
