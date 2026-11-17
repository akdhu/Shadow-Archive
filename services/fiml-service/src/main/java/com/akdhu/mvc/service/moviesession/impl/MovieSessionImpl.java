package com.akdhu.mvc.service.moviesession.impl;


import com.akdhu.mvc.dao.database.MovieSeatMapper;
import com.akdhu.mvc.dao.database.MovieSessionMapper;
import com.akdhu.mvc.model.db.session.SeatStatusDTO;
import com.akdhu.mvc.model.db.session.SessionWithSeatMapDTO;
import com.akdhu.mvc.service.moviesession.MovieSession;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.akdhu.mvc.constannts.Constant.EMPTY_TIMEOUT;
import static com.akdhu.mvc.constannts.Constant.SESSION_GET;

@Slf4j
@Service
public class MovieSessionImpl implements MovieSession {
    @Autowired
    private MovieSessionMapper sessionMapper;

    @Autowired
    private MovieSeatMapper seatMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public List<SessionWithSeatMapDTO> getSession(Long movieId) {

        log.info("查询缓存");
        String cacheVal = redisTemplate.opsForValue().get(SESSION_GET + movieId);
        if (null != cacheVal) {
            log.info("缓存命中 ->{}",cacheVal);
            try {
                return objectMapper.readValue(cacheVal, new TypeReference<List<SessionWithSeatMapDTO>>() {});
            } catch (JsonProcessingException e) {
                log.error("反序列化失败");
                throw new RuntimeException(e);
            }
        }
        log.info("缓存穿透查询数据库");

        // TODO 加锁

        log.info("查询场次数据和座位模板");

        List<SessionWithSeatMapDTO> sessionWithSeatMapDTO = sessionMapper.selectSession(movieId);

        if (sessionWithSeatMapDTO.isEmpty()) {
            log.warn("影片没有排场，数据库查询为空");
            return sessionWithSeatMapDTO;
        }

        List<Integer> sessionId = sessionWithSeatMapDTO.stream()
                .map(SessionWithSeatMapDTO::getId)
                .map(Integer::parseInt).toList();

        log.info("查询座位售出情况");
        List<SeatStatusDTO> seatStatus = seatMapper.selectList(new LambdaQueryWrapper<SeatStatusDTO>()
                .in(SeatStatusDTO::getScheduleId, sessionId).eq(SeatStatusDTO::getStatus,1));

        log.info("合并数据库查询到的数据");
        Map<String, Integer> seatStatusCollect = seatStatus.stream().collect(
                Collectors.toMap(SeatStatusDTO::getSeatId, SeatStatusDTO::getStatus)
        );

        sessionWithSeatMapDTO.stream()
                .flatMap(session -> session.getSeatMap().stream()) // 将整个DTO里的list集合展开
                .flatMap(seatMap -> seatMap.getSeats().stream()) // 展开座位状态
                .forEach(seat ->seat.setStatus(seatStatusCollect.getOrDefault(seat.getId(),0)));
        log.info("建立缓存");

        String valueString;
        try {
            valueString = objectMapper.writeValueAsString(sessionWithSeatMapDTO);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        log.info("序列化返回数据\n ->{}",valueString);
        int timeOut = sessionWithSeatMapDTO.isEmpty() ? EMPTY_TIMEOUT : ThreadLocalRandom.current().nextInt(3, 7);
        log.info("TTL抖动/m -> {}",timeOut);
        redisTemplate.opsForValue().set(SESSION_GET+movieId,valueString,timeOut, TimeUnit.MINUTES);
        return sessionWithSeatMapDTO;
    }
}
