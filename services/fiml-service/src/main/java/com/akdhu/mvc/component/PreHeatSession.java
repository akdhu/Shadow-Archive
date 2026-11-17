/*
* 影片场次的预热逻辑
* */
package com.akdhu.mvc.component;

import com.akdhu.mvc.constannts.Constant;
import com.akdhu.mvc.dao.database.PreHeatMapper;
import com.akdhu.mvc.model.db.schedule.PreHeatDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;

@Slf4j
@Component
public class PreHeatSession {
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private PreHeatMapper preHeatMapper;

    public void preHeat(){
        log.info("预热场次");

        log.info("查询5分钟内是否有开场的场次");
        List<PreHeatDTO> scheduled = preHeatMapper.selectStartSellInMinutes(5);

        if (scheduled.isEmpty()) {
            log.info("没有快开场的场次");
            return;
        }

        log.info("将场次信息存入redis ->\n {}",scheduled);
        redisTemplate.executePipelined((RedisCallback<Object>) connection->{
            log.info("批量存入场次信息");
            for (PreHeatDTO s : scheduled) {
                ZoneId zoneId = ZoneId.systemDefault();
                long saleStart = s.getSaleStartTime().atZone(zoneId).toEpochSecond();
                long saleEnd = s.getSaleEndTime().atZone(zoneId).toEpochSecond();
                long ttlSeconds = (saleEnd - System.currentTimeMillis() / 1000) + 60; // +60秒缓冲时间

                // 场次信息
                String startTime = String.valueOf(saleStart);
                String endTime = String.valueOf(saleEnd);
                sessionStatus(s,startTime,endTime,ttlSeconds);

                // 座位总数
                log.info("预热座位总数");
                redisTemplate.opsForValue().set(Constant.REMAIN_SEATS_KEY+s.getId(),
                        String.valueOf(s.getTotalSeats()),
                        Duration.ofSeconds(ttlSeconds)
                );
            }
            return null;

        });

        log.info("预热成功");
    }

    private void sessionStatus(PreHeatDTO s,String saleStartTime,String saleEndTime,long ttlSeconds) {
        log.info("预热开售信息");
        String key = Constant.SESSION_INFO + s.getId(); // redis KEY


        HashMap<String, Object> redisHash = new HashMap<>();
        redisHash.put("status", s.getStatus().toString());
        redisHash.put("saleStartTime",saleStartTime);
        redisHash.put("saleEndTime",saleEndTime);

        redisTemplate.opsForHash().putAll(key,redisHash);


        redisTemplate.expire(key, Duration.ofSeconds(ttlSeconds));
        log.info("预热开售信息TTL/s:{}",ttlSeconds);
    }
}
