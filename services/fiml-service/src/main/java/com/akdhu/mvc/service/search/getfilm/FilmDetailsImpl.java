package com.akdhu.mvc.service.search.getfilm;

import com.akdhu.mvc.dao.elasticsearch.ESFilmMapper;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import static com.akdhu.mvc.constannts.Constant.*;

@Slf4j
@Service
public class FilmDetailsImpl implements FilmDetails {


    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    ESFilmMapper filmMapper;

    @Resource
    ObjectMapper objectMapper;

    @Override
    public ESFilmDTO getDetails(Long id) {
        //  redis查缓存
        String stringDetails = stringRedisTemplate.opsForValue().get(FILM_DETAILS + id);
        if (stringDetails != null) {
            System.out.println("查到缓存");
            // 序列化
            try {
                return objectMapper.readValue(stringDetails, new TypeReference<ESFilmDTO>() {});
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }
        // 查ES
        Optional<ESFilmDTO> detail = filmMapper.findById(id);

        ESFilmDTO filmDTO = null;
        try {
            filmDTO = detail.get();
        } catch (Exception e) {
            log.warn("ES查询未找到电影");
        }

        // TODO 建立缓存
        System.out.println("建立缓存");
        System.out.println(filmDTO.toString());
        String serializeDetails;
        try {
            serializeDetails=objectMapper.writeValueAsString(filmDTO);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        int timeOut = detail.isEmpty()
                ? EMPTY_TIMEOUT + ThreadLocalRandom.current().nextInt(2)
                : FILM_DETAILS_TIME_OUT + ThreadLocalRandom.current().nextInt(4);

        stringRedisTemplate.opsForValue().set(FILM_DETAILS + id, serializeDetails, timeOut, TimeUnit.MINUTES);
        System.out.println("完成");
        return filmDTO;
    }
}
