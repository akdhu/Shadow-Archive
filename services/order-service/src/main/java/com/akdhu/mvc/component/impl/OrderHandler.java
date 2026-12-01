package com.akdhu.mvc.component.impl;

import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.OrderTableMapper;
import com.akdhu.mvc.dao.ScheduleSeatMapper;
import com.akdhu.mvc.model.db.OrderTableDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderHandler {

    public static final String PASS_ORDER_HANDLE_SCHEDULE = "0 */5 * * * *";



    private final OrderTableMapper orderTableMapper;

    private final ScheduleSeatMapper scheduleSeatMapper;


    private final ObjectMapper serialize;


    private final StringRedisTemplate redisTemplate;

    private final OrderConsumerWorker consumerWorker;



    private static final DefaultRedisScript<Long> RELEASE_SEAT;

    static {
        RELEASE_SEAT = new DefaultRedisScript<>();
        RELEASE_SEAT.setLocation(new ClassPathResource("ReleaseSeat.lua"));
        RELEASE_SEAT.setResultType(Long.class);
    }

    /**
     * <p>
     * 订单异步处理和pending补偿线程逻辑
     * 创建消费组组之后开启异步线程处理订单的落库和异常消息巡检处理
     * <p>
     * 异步消费线程使用 XREAD 阻塞循环读取Stream队列中的消息异步落库
     * <p>
     * pending补偿线程获取异常的消息，转移消息所有权之后再次处理
     * </p>
     *
     */

    @PostConstruct
    public void orderAsyncHandle() {
        log.info("初始化订单消费组");
        try {
            redisTemplate.opsForStream().createGroup(Constants.ORDER_QUEUE_KEY, Constants.ORDER_GROUP);
        } catch (Exception e) {
            log.warn("组已存在");
        }

        log.info("启动订单落库消费者组");
        new Thread(consumerWorker).start();

    }

    /**
     * 超时订单处理流程
     * 定时任务每5分钟扫描1次超时15分钟的订单
     * 更新订单状态，座位的状态 释放redis中的座位锁
     * */

    @Scheduled(cron = PASS_ORDER_HANDLE_SCHEDULE)
    public void passTimeHandler() {

        List<String> orderNum = getExpiredOrder(); // 获取过期订单
        if (orderNum.isEmpty()) {
            log.info("没有超时订单");
            return;
        }

        // 更新订单表状态
        List<OrderTableDTO> passTimeOrder = updateDBOrder(orderNum);
        if (passTimeOrder == null) return;

        // 更新订单对应的座位
        Map<Integer, Set<String>> seatWithSchedule = releaseDBSeat(passTimeOrder);

        // 释放redis中的座位锁
        releaseRedisSeat(seatWithSchedule, orderNum);
    }

    @Nullable
    private List<OrderTableDTO> updateDBOrder(List<String> orderNum) {
        log.info("查询数据库中对应的订单");
        List<OrderTableDTO> passTimeOrder = orderTableMapper.selectList(new LambdaQueryWrapper<OrderTableDTO>()
                .in(OrderTableDTO::getOrderNum, orderNum)
                .eq(OrderTableDTO::getStatus, 0)
        );

        // 去数据库查询订单状态，如果没有或状态为未支付则判为超时订单
        int affect = orderTableMapper.update(new LambdaUpdateWrapper<OrderTableDTO>()
                .set(OrderTableDTO::getStatus, 2)
                .eq(OrderTableDTO::getStatus, 0)
                .in(OrderTableDTO::getOrderNum, orderNum)
        );
        if (affect == 0) { // 数据库中没有此订单/订单已支付
            log.info("数据库中没有此订单");
            redisTemplate.opsForZSet().remove(Constants.ORDER_STATUS_KEY, orderNum.toArray());
            return null;
        }
        return passTimeOrder;
    }

    private void releaseRedisSeat(Map<Integer, Set<String>> seatWithSchedule, List<String> orderNum) {
        log.info("释放redis中的座位");
        ArrayList<String> luaKeys = new ArrayList<>();
        luaKeys.add(Constants.REMAIN_STATUS_KEY);
        luaKeys.add(Constants.REMAIN_SEATS_KEY);
        luaKeys.add(Constants.ORDER_STATUS_KEY);

        String seatScheduleJson; // 序列化座位对应关系
        String orderNumJson;
        try {
            seatScheduleJson = serialize.writeValueAsString(seatWithSchedule);
            orderNumJson = serialize.writeValueAsString(orderNum);
        } catch (JsonProcessingException e) {
            log.error("seatWithSchedule或orderNum序列化失败");
            throw new RuntimeException(e);
        }
        redisTemplate.execute(RELEASE_SEAT, luaKeys, seatScheduleJson, orderNumJson);
    }

    @NonNull
    private Map<Integer, Set<String>> releaseDBSeat(List<OrderTableDTO> passTimeOrder) {
        Map<Integer, Set<String>> seatWithSchedule = passTimeOrder.stream().collect(
                Collectors.groupingBy(OrderTableDTO::getScheduleId,//分组
                        Collectors.flatMapping(o -> {
                            try {
                                return serialize.readValue(o.getSeats(), new TypeReference<List<String>>() {
                                }).stream();
                            } catch (JsonProcessingException e) {
                                log.error("座位反序列化失败");
                                return Stream.empty();
                            }
                        }, Collectors.toSet()))
        );
        int delAffect = scheduleSeatMapper.delBySeats(seatWithSchedule);
        log.info("删除对应的座位，影响行数：{} 期待行数：{}", delAffect, seatWithSchedule.size());
        return seatWithSchedule;
    }

    @NonNull
    private List<String> getExpiredOrder() {
        log.info("获取SCORE小于现在时间的订单号");
        long now = System.currentTimeMillis() / 1000;
        Set<ZSetOperations.TypedTuple<String>> expired = redisTemplate.opsForZSet().rangeByScoreWithScores(Constants.ORDER_STATUS_KEY,
                0, now,
                0, 50);
        List<String> orderNum = expired.stream().map(ZSetOperations.TypedTuple::getValue).toList();
        log.info("超时订单：{}",orderNum);
        return orderNum;
    }


}
