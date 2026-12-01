package com.akdhu.mvc.service.movielist.search.getfilm.impl;

import com.akdhu.mvc.dao.elasticsearch.ESFilmMapper;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.akdhu.mvc.service.movielist.search.getfilm.FilmDetails;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.akdhu.mvc.constannts.Constant.*;

@Slf4j
@Service
public class FilmDetailsImpl implements FilmDetails {


    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ESFilmMapper filmMapper;

    @Resource
    private ObjectMapper objectMapper;

    private static final int LOCK_NUM = 128;
    private static final Object[] LOCK = new Object[LOCK_NUM];

    {
        Arrays.setAll(LOCK, i -> new Object());
    }

    private Object stripeOf(String key) {
        return LOCK[key.hashCode() & 0x7fffffff % LOCK_NUM];
    }

    @Override
    public ESFilmDTO getDetails(Long id) {
        log.info("获取电影详情,查询id ->{}", id);
        log.info("查询缓存");
        //  redis查缓存
        String stringDetails = stringRedisTemplate.opsForValue().get(FILM_DETAILS + id);
        if (stringDetails != null) {
            log.info("缓存命中，返回数据:\n{}", stringDetails);
            // 序列化
            try {
                return objectMapper.readValue(stringDetails, new TypeReference<ESFilmDTO>() {
                });
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }

        log.info("线程:{}尝试重建{}缓存",Thread.currentThread().threadId(),id);
        synchronized (stripeOf(String.valueOf(id))) {
            log.info("{}获取线程锁成功，缓存重建", Thread.currentThread().threadId());

            // 二次确认缓存
            String doubleCheck = stringRedisTemplate.opsForValue().get(FILM_DETAILS + id);

            if (null != doubleCheck) {
                log.info("缓存命中，返回数据:\n{}", doubleCheck);
                // 序列化
                try {
                    return objectMapper.readValue(doubleCheck, new TypeReference<ESFilmDTO>() {
                    });
                } catch (JsonProcessingException e) {
                    throw new RuntimeException(e);
                }

            }


            // 查ES
            log.info("没有命中缓存，查询ES");
            Optional<ESFilmDTO> detail = filmMapper.findById(id);

            ESFilmDTO filmDTO = null;
            try {
                filmDTO = detail.get();
            } catch (Exception e) {
                log.warn("ES查询未找到电影");
            }


            // 建立缓存
            log.info("建立缓存");
            String serializeDetails;
            try {
                serializeDetails = objectMapper.writeValueAsString(filmDTO);
            } catch (JsonProcessingException e) {
                log.error("缓存序列化失败");
                throw new RuntimeException(e);
            }

            int timeOut = detail.isEmpty()
                    ? EMPTY_TIMEOUT + ThreadLocalRandom.current().nextInt(2)
                    : FILM_DETAILS_TIME_OUT + ThreadLocalRandom.current().nextInt(1, 6);

            stringRedisTemplate.opsForValue().set(FILM_DETAILS + id, serializeDetails, timeOut, TimeUnit.MINUTES);

            log.info("重建完成");
            return filmDTO;
        }
    }
}
