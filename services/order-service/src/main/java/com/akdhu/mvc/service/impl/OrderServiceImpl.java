package com.akdhu.mvc.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.constants.BusinessCodeConstant;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.OrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    @Qualifier("stringRedisTemplate")
    StringRedisTemplate redisTemplate;

    @Autowired
    ObjectMapper objectMapper;

    //    加载lua脚本
    private static final DefaultRedisScript<Long> PREEMPTION_SEAT;

    static {
        PREEMPTION_SEAT = new DefaultRedisScript<>();
        PREEMPTION_SEAT.setLocation(new ClassPathResource("Preemption.lua"));
        PREEMPTION_SEAT.setResultType(Long.class);

    }

    @Override
    public Result<HashMap<String, Object>> placeAndOrder(UserOrderDTO orderDTO) {
        HashMap<String, Object> resultMap = new HashMap<>(); // 结果集

        // 幂等校验
        Result<HashMap<String, Object>> idemConf = checkIdem(orderDTO, resultMap);
        if (idemConf != null) return idemConf;

        log.info("lua脚本判断库存及其抢座判断");
        Result<HashMap<String, Object>> preemConf = preemSeat(orderDTO, resultMap);
        if (preemConf != null) return preemConf;

        // 生成订单号
        String orderNum = createOrderNum(orderDTO.getUserId());
        resultMap.put("orderNum",orderNum);
        log.info("生成订单号 ->{}",orderNum);

        // 丢到消息队列
        log.info("加入消息队列落库");
        orderDTO.setOrderNum(orderNum);

            Map<String, String> orderJsonMap;
        try {
            String orderJson = objectMapper.writeValueAsString(orderDTO);
            System.out.println(orderJson);
            orderJsonMap = Map.of("orderDTO", orderJson);
        } catch (JsonProcessingException e) {
            log.error("orderDTO序列化失败");
            throw new RuntimeException(e);
        }

        redisTemplate.opsForStream().add(Constants.ORDER_QUEUE_KEY,orderJsonMap);

        return Result.ok(resultMap);

    }

    @Nullable
    private Result<HashMap<String, Object>> preemSeat(UserOrderDTO orderDTO, HashMap<String, Object> resultMap) {
        ArrayList<String> luaKey = new ArrayList<>();
        luaKey.add(Constants.REMAIN_SEATS_KEY + orderDTO.getScheduleId());
        luaKey.add(Constants.REMAIN_STATUS_KEY + orderDTO.getScheduleId());
        log.info("序列化选座");
        String seat_json;
        try {
            seat_json = objectMapper.writeValueAsString(orderDTO.getSeats());
            log.info("座位json ->{}", seat_json);
        } catch (JsonProcessingException e) {
            log.error("座位json序列化失败");
            throw new RuntimeException(e);
        }

//        返回值状态：0 -> 没有余座了/抢购的座位大于余座 ,-1 -> 座位已被锁定
        Long result = redisTemplate.execute(PREEMPTION_SEAT, luaKey, seat_json);
        if (result != 1) {
            log.warn("抢购失败 code ->{}", result);
            resultMap.put("businessCode",BusinessCodeConstant.PREEM_FAIL);
            resultMap.put("msg","抢座失败");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }
        return null;
    }

    @Nullable
    private Result<HashMap<String, Object>> checkIdem(UserOrderDTO orderDTO, HashMap<String, Object> resultMap) {

        long idemKey = orderDTO.getUserId() + orderDTO.getMovieId() + orderDTO.getScheduleId();
        log.info("幂等生成 -> {}", idemKey);
        int timeOut = ThreadLocalRandom.current().nextInt(5, 10);
        log.info("存入redis,TTL/m ->{}", timeOut);

        Boolean ifAbsent = redisTemplate.opsForValue().setIfAbsent(
                Constants.ORDER_IDEM_KEY + idemKey,
                orderDTO.getScheduleId().toString(),
                timeOut, TimeUnit.MINUTES);

        if (Boolean.FALSE.equals(ifAbsent)) {
            log.warn("订单正在处理中");
            resultMap.put("businessCode", BusinessCodeConstant.REPEATED_REQUEST);
            resultMap.put("msg","订单正在处理中");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }
        return null;
    }

    public String createOrderNum(long orOperation) {
        Long num = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC) << 16 | orOperation;
        return String.valueOf(num);

    }
}
