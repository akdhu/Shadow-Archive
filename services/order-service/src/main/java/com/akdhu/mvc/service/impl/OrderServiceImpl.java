package com.akdhu.mvc.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.constants.BusinessCodeConstant;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.OrderTableMapper;
import com.akdhu.mvc.dao.PreHeatMapper;
import com.akdhu.mvc.dao.RebuildCacheOrderMapper;
import com.akdhu.mvc.dao.ScheduleSeatMapper;
import com.akdhu.mvc.exception.BusinessException;
import com.akdhu.mvc.model.client.PayDTO;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.model.db.OrderTableDTO;
import com.akdhu.mvc.model.db.PreHeatDTO;
import com.akdhu.mvc.model.db.RebuildCacheForOrderDTO;
import com.akdhu.mvc.model.db.ScheduleSeatDTO;
import com.akdhu.mvc.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    @Qualifier("stringRedisTemplate")
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderTableMapper orderTable;

    @Autowired
    private ScheduleSeatMapper scheduleSeat;

    @Autowired
    private RebuildCacheOrderMapper rebuildCacheMapper;

    @Autowired
    private PreHeatMapper preHeatMapper;

    //    加载lua脚本
    private static final DefaultRedisScript<Long> PREEMPTION_SEAT;

    private static final DefaultRedisScript<Long> UNLOCK;

    static {
        // 抢座脚本
        PREEMPTION_SEAT = new DefaultRedisScript<>();
        PREEMPTION_SEAT.setLocation(new ClassPathResource("Preemption.lua"));
        PREEMPTION_SEAT.setResultType(Long.class);

        // 释放锁脚本
        UNLOCK = new DefaultRedisScript<>();
        UNLOCK.setLocation(new ClassPathResource("Unlock.lua"));
        UNLOCK.setResultType(Long.class);


    }

    /*
     * 预展座
     * */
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
        resultMap.put("orderNum", orderNum);
        log.info("生成订单号 ->{}", orderNum);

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

        redisTemplate.opsForStream().add(Constants.ORDER_QUEUE_KEY, orderJsonMap);

        return Result.ok(resultMap);

    }

    /*
     * 支付
     * */
    @Override
    @Transactional
    public Result<HashMap<String, Object>> pay(PayDTO clientDTO) {

        HashMap<String, Object> resultMap = new HashMap<>();

        // 入参判断
        if (BeanUtil.hasNullField(clientDTO, null)) {
            resultMap.put("businessCode", BusinessCodeConstant.PARAM_ERR);
            resultMap.put("msg", "参数不合法");
            return Result.fail(HttpStatus.BAD_REQUEST);
        }

        // 将订单表置为已支付
        log.info("将订单表标为已支付");
        int orderTable = this.orderTable.update(new LambdaUpdateWrapper<OrderTableDTO>()
                .set(OrderTableDTO::getStatus, 1)
                .set(OrderTableDTO::getPayTime, LocalDateTime.now())
                .eq(OrderTableDTO::getStatus, 0)
                .eq(OrderTableDTO::getOrderNum, clientDTO.getOrderNum())
        );

        if (orderTable == 0) {
            log.error("重复订单");
            resultMap.put("businessCode", BusinessCodeConstant.REPEATED_REQUEST);
            resultMap.put("msg", "请勿重复支付");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }

        log.info("将座位表标记为已售出");
        int seatTable = scheduleSeat.update(new LambdaUpdateWrapper<ScheduleSeatDTO>()
                .set(ScheduleSeatDTO::getStatus, 1)
                .eq(ScheduleSeatDTO::getStatus, 2)
                .eq(ScheduleSeatDTO::getScheduleId, clientDTO.getScheduleId())
                .in(ScheduleSeatDTO::getSeatId, Arrays.asList(clientDTO.getSeats()))
        );

        if (seatTable < clientDTO.getSeats().length) {
            log.error("座位已售出");
            throw new BusinessException(HttpStatus.CONFLICT, "座位已售出", BusinessCodeConstant.PREEM_FAIL);
        }
        return Result.ok();
    }


    /*
        result返回值状态：
            1 -> 抢购成功
            0 -> 没有余座了/抢购的座位大于余座
            -1 -> 座位已被锁定
            -2  -> 场次不在售卖中（已下架/已售罄/已开场/已结束）
            -3  -> 尚未开售
            -4  -> 排场信息未初始化
            -5 -> 无法找到余座key
            -6 -> 无法找座位状态key

    * */
    @Nullable
    public Result<HashMap<String, Object>> preemSeat(UserOrderDTO orderDTO, HashMap<String, Object> resultMap) {

        Integer scheduleId = orderDTO.getScheduleId();

        log.info("序列化选座");
        String seat_json;
        try {
            seat_json = objectMapper.writeValueAsString(orderDTO.getSeats());
            log.info("座位json ->{}", seat_json);
        } catch (JsonProcessingException e) {
            log.error("座位json序列化失败");
            throw new RuntimeException(e);
        }

        ArrayList<String> luaKey = new ArrayList<>(); // lua key
        luaKey.add(Constants.REMAIN_SEATS_KEY + scheduleId);
        luaKey.add(Constants.REMAIN_STATUS_KEY + scheduleId);
        luaKey.add(Constants.SESSION_INFO + scheduleId);

        String now = String.valueOf(System.currentTimeMillis() / 1000); // 标准时间线


        long deadline = System.currentTimeMillis() + 15_000; // 15秒缓存重建时间
        while (System.currentTimeMillis() < deadline) {
            Long result = redisTemplate.execute(PREEMPTION_SEAT, luaKey, seat_json, now); // 脚本执行
            log.info("预占座结果 ->{}", result);

            if (1 == result) return null; // 抢座成功

            Supplier<Result<HashMap<String, Object>>> action = selectHandle(result.intValue(), scheduleId, resultMap);
            if (null == action) {
                resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
                resultMap.put("msg", -1 == result ? "座位已被锁定" : "抢座失败");
                return Result.fail(HttpStatus.CONFLICT, resultMap);
            }

            Result<HashMap<String, Object>> buildResult = lockModel(scheduleId, action);

            if (null != buildResult) return buildResult;
        }

        log.warn("缓存重建超时，scheduleId:{}", scheduleId);
        resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
        resultMap.put("msg", "缓存重建超时，请稍后重试");
        return Result.fail(HttpStatus.CONFLICT, resultMap);
    }

    /*
     * 自旋枪锁骨架
     * return null成功 非null=业务失败返回Result
     * */
    public Result<HashMap<String, Object>> lockModel(Integer scheduleId, Supplier<Result<HashMap<String, Object>>> doSomething) {

        String lockKey = Constants.RESOLVE_PREHEAT_LOCK + scheduleId;
        String lockThread = String.valueOf(Thread.currentThread().threadId());

        Boolean lock = redisTemplate.opsForValue().setIfAbsent(
                lockKey, lockThread, 5L, TimeUnit.MINUTES
        );
        Result<HashMap<String, Object>> result = null;
        try {
            if (Boolean.TRUE.equals(lock)) { // 抢到锁执行业务
                long getLockThread = Thread.currentThread().threadId();
                log.info("线程:{}获取锁成功执行业务重建", getLockThread);
                try {
                    return doSomething.get(); // 执行业务
                } finally {
                    String unLockThread = String.valueOf(Thread.currentThread().threadId());
                    log.info("线程:{}尝试释放锁", unLockThread);
                    if (0 == redisTemplate.execute(UNLOCK, List.of(lockKey), unLockThread))
                        log.info("锁已被线程{}持有，跳过释放", getLockThread);
                }
            } else {
                log.info("线程:{}获取锁失败正在执行业务重建，线程睡眠2/s", lockThread);
                Thread.sleep(Duration.ofSeconds(2L));
                return null;
            }
        } catch (Exception e) {
            log.error("重建缓存失败原因:{}", e.getMessage());
            throw new RuntimeException();
        }

    }



    /*
     * 抢座失败动作选择器
     *
     * @param 脚本返回值
     * @return 抢座失败执行的动作
     * @return null 抢座失败原因 -> 未开售/已售罄
     * */

    private Supplier<Result<HashMap<String, Object>>> selectHandle(int resultCode, int scheduleId, HashMap<String, Object> resultInfo) {
        switch (resultCode) {
            case -4 -> {
                log.info("场次信息未预热");
                return () -> preHeatSession(scheduleId, resultInfo);
            }
            case -5 -> {
                log.info("余座key缺失");
                return () -> rebuildSeat(resultInfo, scheduleId);
            }
            case -6 -> {
                log.info("座位状态丢失");
                return () -> rebuildSeatStatus(scheduleId);
            }
            default -> {
                return null;
            }
        }
    }

    @Nullable
    public Result<HashMap<String, Object>> rebuildSeatStatus(Integer scheduleId) {
        List<ScheduleSeatDTO> seatDTOS = rebuildCacheMapper.buildStatus(scheduleId);
        String seatStatusKey = Constants.REMAIN_STATUS_KEY + scheduleId;

        Map<String, String> statusMap = seatDTOS.stream()
                .filter(s ->null != s && null != s.getStatus() && null != s.getSeatId())
                .collect(Collectors.toMap(ScheduleSeatDTO::getSeatId, s -> s.getStatus().toString()));

        if (statusMap.isEmpty()) {
            log.warn("该场次座位未售出");
            // 重建KEY
            redisTemplate.opsForHash().put(seatStatusKey, "A0", "99");
        } else {
            redisTemplate.opsForHash().putAll(seatStatusKey, statusMap);
        }

        return null;
    }

    @Nullable
    private Result<HashMap<String, Object>> rebuildSeat(HashMap<String, Object> resultMap, Integer scheduleId) {
        log.info("查询余座总数");
        RebuildCacheForOrderDTO remainSeat = rebuildCacheMapper.buildSeat(scheduleId);

        if (remainSeat == null || 0 == remainSeat.getRemainSeat()) {
            log.warn("座位已售罄");
            resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
            resultMap.put("msg", "抢座失败，座位已售罄");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }

        log.info("重建余座缓存");
        redisTemplate.opsForValue().set(Constants.REMAIN_SEATS_KEY + scheduleId,
                String.valueOf(remainSeat.getRemainSeat()));
        return null;
    }

    @Nullable
    private Result<HashMap<String, Object>> preHeatSession(int scheduleId, HashMap<String, Object> resultInfo) {
        log.info("查询该场次的排场信息");
        PreHeatDTO preHeatDTO = preHeatMapper.selectSellById(scheduleId);

        if (null == preHeatDTO) {
            log.warn("场次:{}未开售或已开场", scheduleId);
            resultInfo.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
            resultInfo.put("msg", "场次未开售或已开场");
            return Result.fail(HttpStatus.CONFLICT, resultInfo);
        }

        // 判断是否可以出售
        Result<HashMap<String, Object>> CONFLICT = computeTime(scheduleId, resultInfo, preHeatDTO);
        if (CONFLICT != null) return CONFLICT;

        //  执行预热
        log.info("开始预热售卖信息");
        redisTemplate.executePipelined((RedisCallback<Object>) c -> {
            // 转换时间
            ZoneId zoneId = ZoneId.systemDefault();
            long startTime = preHeatDTO.getSaleStartTime().atZone(zoneId).toEpochSecond();
            long endTime = preHeatDTO.getSaleEndTime().atZone(zoneId).toEpochSecond();


            String endTimeStr = String.valueOf(endTime);
            String stratTimeStr = String.valueOf(startTime);
            HashMap<String, String> map = new HashMap<>();
            map.put("status", preHeatDTO.getStatus().toString());
            map.put("saleStartTime", stratTimeStr);
            map.put("saleEndTime", endTimeStr);


            String sessionInfo = Constants.SESSION_INFO + preHeatDTO.getId();
            redisTemplate.opsForHash().putAll(sessionInfo, map); // 开售信息

            long ttlSeconds = (endTime - System.currentTimeMillis() / 1000) + 60; // +60秒缓冲时间
            redisTemplate.expire(sessionInfo, Duration.ofSeconds(ttlSeconds));
            log.info("预热开售信息TTL/s:{}", ttlSeconds);


            log.info("预热场次总座位");
            redisTemplate.opsForValue().set(Constants.REMAIN_SEATS_KEY + preHeatDTO.getId(),
                    String.valueOf(preHeatDTO.getTotalSeats()),
                    Duration.ofSeconds(ttlSeconds));
            return null;
        });
        return null;
    }

/*
    @Nullable
    private Result<HashMap<String, Object>> rebuildSession(UserOrderDTO orderDTO, HashMap<String, Object> resultMap, ArrayList<String> luaKey, String seat_json, String now) {
        try {
            for (int i = 0; i < 10; i++) { // 没抢到锁自旋10次重试

                String threadId = String.valueOf(Thread.currentThread().threadId());
                log.info("获取分布式锁:{}", threadId);
                Boolean redisLock = redisTemplate.opsForValue().setIfAbsent(
                        Constants.RESOLVE_PREHEAT_LOCK + orderDTO.getScheduleId(),
                        threadId,
                        5L, TimeUnit.MINUTES);


                if (Boolean.TRUE.equals(redisLock)) { // 抢到锁执行预热
                    Result<HashMap<String, Object>> CONFLICT =
                            preHeatSession(orderDTO, resultMap);
                    if (CONFLICT != null) return CONFLICT;

                } else {
                    log.info("其他线程正在执行场次预热，线程睡眠2/s");
                    Thread.sleep(Duration.ofSeconds(2L)); // 没有抢到锁先睡2秒
                }

                // 重试抢座
                Long resnatch = redisTemplate.execute(PREEMPTION_SEAT, luaKey, seat_json, now);

                if (1 == resnatch) { // 场次已预热成功
                    log.info("场次预热成功");
                    break;
                }

            }
        } catch (Exception e) {
            log.error("场次预热失败原因:{}", e.getMessage());
            throw new RuntimeException();
        }
        return null;
    }
*/

/*
    @Nullable
    private Result<HashMap<String, Object>> rebuildSeats(HashMap<String, Object> resultMap, Integer scheduleId, ArrayList<String> luaKey, String seat_json, String now) {
        try {
            for (int i = 0; i < 10; i++) { // 自旋抢锁
                String lockThread = String.valueOf(Thread.currentThread().threadId());
                log.info("请求锁threadId:{}", lockThread);
                String lockKey = Constants.RESOLVE_PREHEAT_LOCK + scheduleId;

                Boolean lock = redisTemplate.opsForValue().setIfAbsent(
                        lockKey,
                        lockThread, 5L, TimeUnit.MINUTES);


                if (Boolean.TRUE.equals(lock)) { // 抢到锁
                    try {
                        log.info("查询余座总数");
                        RebuildCacheForOrderDTO remainSeat = rebuildCacheMapper.buildSeat(scheduleId);

                        if (remainSeat == null || 0 == remainSeat.getRemainSeat()) {
                            log.warn("座位已售罄");
                            resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
                            resultMap.put("msg", "抢座失败，座位已售罄");
                            return Result.fail(HttpStatus.CONFLICT, resultMap);
                        }

                        log.info("重建余座缓存");
                        redisTemplate.opsForValue().set(Constants.REMAIN_SEATS_KEY + scheduleId,
                                String.valueOf(remainSeat.getRemainSeat()));
                    } finally {
                        String unLockThread = String.valueOf(Thread.currentThread().threadId());
                        log.info("释放锁threadId:{}", unLockThread);
                        List<String> key = List.of(lockKey);
                        Long unLockR = redisTemplate.execute(UNLOCK, key, unLockThread);

                        if (0 == unLockR) {
                            log.info("锁已被其他线程持有，跳过释放");
                        }
                    }
                } else {
                    Thread.sleep(Duration.ofSeconds(2L));
                }

                // 重试抢座
                Long resnatch = redisTemplate.execute(PREEMPTION_SEAT, luaKey, seat_json, now);

                if (1 == resnatch) {
                    log.info("余座重建成功");
                    break;
                }

            }
        } catch (Exception e) {
            log.error("余座缓存重建失败原因:{}", e.getMessage());
            throw new RuntimeException(e);
        }
        return null;
    }
*/

    /*
     * 查询场次 -> 售出权判断 -> 执行预热
     * */
/*    @Nullable
    private Result<HashMap<String, Object>> preHeatSession(UserOrderDTO orderDTO, HashMap<String, Object> resultMap) {
        try {
            log.info("查询该场次的排场信息");
            PreHeatDTO preHeatDTO = preHeatMapper.selectSellById(orderDTO.getScheduleId());


            if (null == preHeatDTO) {
                log.warn("场次:{}未开售或已开场", orderDTO.getScheduleId());
                resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
                resultMap.put("msg", "场次未开售或已开场");
                return Result.fail(HttpStatus.CONFLICT, resultMap);
            }

            // 判断是否可以出售
            Result<HashMap<String, Object>> CONFLICT = computeTime(orderDTO, resultMap, preHeatDTO);
            if (CONFLICT != null) return CONFLICT;


            //  执行预热
            log.info("开始预热售卖信息");
            redisTemplate.executePipelined((RedisCallback<Object>) c -> {
                // 转换时间
                ZoneId zoneId = ZoneId.systemDefault();
                long startTime = preHeatDTO.getSaleStartTime().atZone(zoneId).toEpochSecond();
                long endTime = preHeatDTO.getSaleEndTime().atZone(zoneId).toEpochSecond();


                String endTimeStr = String.valueOf(endTime);
                String stratTimeStr = String.valueOf(startTime);
                HashMap<String, String> map = new HashMap<>();
                map.put("status", preHeatDTO.getStatus().toString());
                map.put("saleStartTime", stratTimeStr);
                map.put("saleEndTime", endTimeStr);


                String sessionInfo = Constants.SESSION_INFO + preHeatDTO.getId();
                redisTemplate.opsForHash().putAll(sessionInfo, map); // 开售信息

                long ttlSeconds = (endTime - System.currentTimeMillis() / 1000) + 60; // +60秒缓冲时间
                redisTemplate.expire(sessionInfo, Duration.ofSeconds(ttlSeconds));
                log.info("预热开售信息TTL/s:{}", ttlSeconds);


                log.info("预热场次总座位");
                redisTemplate.opsForValue().set(Constants.REMAIN_SEATS_KEY + preHeatDTO.getId(),
                        String.valueOf(preHeatDTO.getTotalSeats()),
                        Duration.ofSeconds(ttlSeconds));
                return null;
            });

        } finally {
            log.info("释放锁");
            List<String> lockKey = Arrays.asList(Constants.RESOLVE_PREHEAT_LOCK + orderDTO.getScheduleId());
            String curThread = String.valueOf(Thread.currentThread().threadId());


            Long execute = redisTemplate.execute(UNLOCK, lockKey, curThread);
            if (0 == execute) {
                log.warn("锁已被其他线程持有跳过释放");
            }
        }
        return null;
    }*/


    @Nullable
    private static Result<HashMap<String, Object>> computeTime(int scheduleId, HashMap<String, Object> resultMap, PreHeatDTO preHeatDTO) {
        LocalDateTime nowForJudge = LocalDateTime.now();
        LocalDateTime saleStartTime = preHeatDTO.getSaleStartTime();
        LocalDateTime saleEndTime = preHeatDTO.getSaleEndTime();

        if (nowForJudge.plusMinutes(5).isBefore(saleStartTime)) {
            // 开售时间距离现在大于5分钟，
            log.warn("场次:{}未开售", scheduleId);
            resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
            resultMap.put("msg", "场次未开售");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }

        if (nowForJudge.isAfter(saleEndTime)) { // 售票已结束
            log.warn("场次:{}售票结束", scheduleId);
            resultMap.put("businessCode", BusinessCodeConstant.PREEM_FAIL);
            resultMap.put("msg", "场次未开售或已开场");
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
            resultMap.put("msg", "订单正在处理中");
            return Result.fail(HttpStatus.CONFLICT, resultMap);
        }
        return null;
    }

    @Override
    public String createOrderNum(long orOperation) {
        Long num = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC) << 16 | orOperation;
        return String.valueOf(num);

    }
}
