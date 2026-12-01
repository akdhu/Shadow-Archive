package com.akdhu.mvc.service.mission;

import com.akdhu.mvc.constannts.Constant;
import com.akdhu.mvc.dao.database.MovieScheduleMapper;
import com.akdhu.mvc.model.db.schedule.MovieScheduleDTO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class MovieStatusChange {
    @Autowired
    private MovieScheduleMapper scheduleMapper;
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Transactional
    @Scheduled(cron = "0 */5 * * * *")
    public void change() {
        log.info("巡检到期排场");
        // 获取分布式锁
        String lockVal = String.valueOf(Thread.currentThread().threadId());
        log.info("获取分布式锁,val={}", lockVal);
        redisTemplate.opsForValue().setIfAbsent(
                Constant.STATUS_CHANGE,
                lockVal,
                5,
                TimeUnit.MINUTES
        );

        try {
            log.info("更新过期排场状态");
            scheduleMapper.update(
                    new LambdaUpdateWrapper<MovieScheduleDTO>()
                            .set(MovieScheduleDTO::getStatus, 3)
                            .le(MovieScheduleDTO::getSaleEndTime, LocalDateTime.now())
                            .eq(MovieScheduleDTO::getStatus, 2)
            );

        } catch (Exception e) {
            log.error("更新状态失败原因:{}", e.getCause().toString());
            throw new RuntimeException(e);
        } finally {
            log.info("释放锁");
            String cacheLock = redisTemplate.opsForValue().get(Constant.STATUS_CHANGE);
            if (lockVal.equals(cacheLock)) {
                redisTemplate.delete(Constant.STATUS_CHANGE);
            } else {
                log.warn("释放锁失败锁已被{}线程持有,跳过释放", cacheLock);
            }

        }

    }
}
