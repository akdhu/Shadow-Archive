package com.akdhu.mvc.service.schedules;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.constannts.Constant;
import com.akdhu.mvc.dao.database.HallMapper;
import com.akdhu.mvc.dao.database.MovieScheduleMapper;
import com.akdhu.mvc.model.client.AddScheduleDTO;
import com.akdhu.mvc.model.db.HallDTO;
import com.akdhu.mvc.model.db.MovieScheduleDTO;
import com.akdhu.mvc.model.db.SechdulesWithTicketsDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.akdhu.model.model.constants.BusinessCodeConstant.REQUEST_DATA_FORMAT_ERR;
import static com.akdhu.mvc.constannts.Constant.SCHEDULED_GET_LIST;

@Slf4j
@Service
public class ScheduleImpl implements Schedule {

    @Autowired
    MovieScheduleMapper movieScheduleMapper;

    @Autowired
    HallMapper hallMapper;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    ObjectMapper objectMapper;

    @Override
    @Transactional
    public Result put(AddScheduleDTO clientDto) {
        HashMap<String, Object> returnInfoMap = new HashMap<>();

        log.info("校验客户端数据合法性");
        if (BeanUtil.hasNullField(clientDto, null)) {
            returnInfoMap.put("business", REQUEST_DATA_FORMAT_ERR);
            returnInfoMap.put("message", "客户端数据缺失或者为空");
            return Result.fail(HttpStatus.BAD_REQUEST, returnInfoMap);
        }
        MovieScheduleDTO movieSchedule = BeanUtil.copyProperties(clientDto, MovieScheduleDTO.class);


        log.info("查询影厅对应id");
        // 查询影厅对应的id后插入
        HallDTO hall = hallMapper.selectOne(
                new LambdaQueryWrapper<HallDTO>()
                        .eq(HallDTO::getName, clientDto.getHall())
        );

        // TODO 空判断

        log.info("查询影厅对应id -> {}",hall.getId());

        movieSchedule.setHallId(hall.getId());

        log.info("插入数据 ->{} \n", movieSchedule);
        movieScheduleMapper.insert(movieSchedule);

        return Result.ok(movieSchedule);

    }

    @Override
    public List<SechdulesWithTicketsDTO> get(Long movieId) {
        log.info("查询缓存");
        String stringCache = redisTemplate.opsForValue().get(SCHEDULED_GET_LIST);
        if (null != stringCache){
            log.info("缓存命中，序列化数据 ->{}",stringCache);
            try {
                return objectMapper.readValue(stringCache, new TypeReference<List<SechdulesWithTicketsDTO>>() {});
            } catch (JsonProcessingException e) {
                log.error("反序列化数据失败 -> {}",e.getMessage());
                throw new RuntimeException(e);
            }
        }

        log.info("查询数据库");

        List<SechdulesWithTicketsDTO> schedulesWithTickets = movieScheduleMapper.getSechdulesWithTickets(movieId);

        log.info("建立缓存");

        String stringSerialize;
        try {
            stringSerialize = objectMapper.writeValueAsString(schedulesWithTickets);
        } catch (JsonProcessingException e) {
            log.error("序列化数据失败");
            throw new RuntimeException(e);
        }
        log.info("序列化数据 ->{}",stringSerialize);

        int timeOut = schedulesWithTickets.isEmpty() ? 3 : ThreadLocalRandom.current().nextInt(1,6);
        log.info("缓存过期时间 ->{}/m",timeOut);
        redisTemplate.opsForValue().set(SCHEDULED_GET_LIST,stringSerialize,timeOut, TimeUnit.MINUTES);

        return schedulesWithTickets;

    }
}
