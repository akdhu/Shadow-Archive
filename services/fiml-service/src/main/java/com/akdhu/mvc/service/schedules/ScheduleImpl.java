package com.akdhu.mvc.service.schedules;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.constants.BusinessCodeConstant;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.dao.database.HallMapper;
import com.akdhu.mvc.dao.database.MovieScheduleMapper;
import com.akdhu.mvc.model.client.AddScheduleDTO;
import com.akdhu.mvc.model.db.HallDTO;
import com.akdhu.mvc.model.db.schedule.MovieScheduleDTO;
import com.akdhu.mvc.model.db.schedule.SechdulesWithTicketsDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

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
            returnInfoMap.put("business", BusinessCodeConstant.PARAM_ERR);
            returnInfoMap.put("message", "客户端数据缺失或者为空");
            return Result.fail(HttpStatus.BAD_REQUEST, returnInfoMap);
        }
        MovieScheduleDTO movieSchedule = BeanUtil.copyProperties(clientDto, MovieScheduleDTO.class);



        // 查询影厅对应的id后插入
        HallDTO hall = hallMapper.selectOne(
                new LambdaQueryWrapper<HallDTO>()
                        .eq(HallDTO::getName, clientDto.getHall())
        );

        // TODO 空判断
/*        if (BeanUtil.hasNullField(hall)) {
            log.error("获取影厅错误");
            returnInfoMap.put("businessCode",)
            return Result.
        }*/
        log.info("查询影厅对应id -> {}",hall.getId());

        movieSchedule.setHallId(hall.getId());

        log.info("插入数据 ->{} \n", movieSchedule);
        movieScheduleMapper.insert(movieSchedule);

        return Result.ok(movieSchedule);

    }

    @Override
    public List<SechdulesWithTicketsDTO> get(Long movieId) {
        log.info("查询缓存");
        String stringCache = redisTemplate.opsForValue().get(SCHEDULED_GET_LIST+movieId);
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

        List<SechdulesWithTicketsDTO> schedulesWithTickets = movieScheduleMapper.getSchedulesWithTickets(movieId);

        // 过滤开场时间
        LocalDateTime now = LocalDateTime.now();
        schedulesWithTickets
                = schedulesWithTickets.stream().filter(s -> now.isBefore(s.getSaleEndTime())).toList();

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
        redisTemplate.opsForValue().set(SCHEDULED_GET_LIST+movieId,stringSerialize,timeOut, TimeUnit.MINUTES);

        return schedulesWithTickets;

    }

    @Override
    public Result<HashMap<String, Object>> delete(Integer scheduleID) {
        HashMap<String, Object> resultMap = new HashMap<>();
        if (null == scheduleID) {
            log.error("请求参数错误");
            resultMap.put("businessCode", BusinessCodeConstant.PARAM_ERR);
            resultMap.put("msg","无法获取请求参数");
            return Result.fail(HttpStatus.BAD_REQUEST,resultMap);
        }
        log.info("更新状态为0:下架");
        int affectRow = movieScheduleMapper.update(
                new LambdaUpdateWrapper<MovieScheduleDTO>()
                        .set(MovieScheduleDTO::getStatus, 0)
                        .eq(MovieScheduleDTO::getId, scheduleID)
        );
        if (0 == affectRow) {
            log.error("更新状态失败，影响行数:{}",affectRow);
            return Result.fail(HttpStatus.NOT_FOUND);
        }
        return Result.ok();
    }
}
