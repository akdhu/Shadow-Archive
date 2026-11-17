package com.akdhu.mvc.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.constants.BusinessCodeConstant;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.GetOrderMapper;
import com.akdhu.mvc.exception.BusinessException;
import com.akdhu.mvc.model.client.MyOrderDTO;
import com.akdhu.mvc.model.db.GetOrderDTO;
import com.akdhu.mvc.service.GetOrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class GetOrderServiceImpl implements GetOrderService {
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private GetOrderMapper getOrderMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public Result<HashMap<String, Object>> getOrder(MyOrderDTO clientDTO) {
        HashMap<String, Object> resultMap = new HashMap<>();

        // 查缓存
        log.info("查询缓存");
        String midKey = (null == clientDTO.getStatus()) ? "history:"+clientDTO.getNextCursor() : clientDTO.getStatus().toString();
        String cacheStr = redisTemplate.opsForValue().get(
                Constants.GET_ORDER + midKey + ":" + clientDTO.getUserId()
        );
        if (null != cacheStr) {
            log.info("反序列化数据");
            try {
                HashMap<String, Object> cacheMap = objectMapper.readValue(cacheStr, new TypeReference<HashMap<String,Object>>() {
                });
                return Result.ok(cacheMap);
            } catch (JsonProcessingException e) {
                log.error("反序列化失败:{}", e.getCause().toString());
                throw new RuntimeException(e);
            }
        }


        // 查数据库
        log.info("查询数据库");
        List<GetOrderDTO> order = null;
        try {
            order = getOrderMapper.getOrder(clientDTO.getUserId(), clientDTO.getStatus(),clientDTO.getNextCursor());
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "无法获取数据", 404);
        }
        boolean hasMore = order.size() > 10;
        if (hasMore) {
            order = order.subList(0,10);
        }

        // 取出最后的游标
        String nextCursor =order.isEmpty()? null : order.getLast().getId().toString();
        resultMap.put("hasMore",hasMore);
        resultMap.put("order", order);
        resultMap.put("nextCursor",nextCursor);


        // 序列化order
        String serializeJson;
        try {
            serializeJson = objectMapper.writeValueAsString(resultMap);
        } catch (JsonProcessingException e) {
            log.error("序列化失败{}", e.getCause().toString());
            throw new RuntimeException(e);
        }

        /*
         * 建立缓存
         * key=order:remain:get{订单状态}:{userId}
         * */
        int timeOut = order.isEmpty() ?
                ThreadLocalRandom.current().nextInt(2, 5) : ThreadLocalRandom.current().nextInt(5,10);
        log.info("建立缓存,TTL/m:{}", timeOut);
        redisTemplate.opsForValue().set(
                Constants.GET_ORDER + midKey + ":" + clientDTO.getUserId()
                , serializeJson, timeOut, TimeUnit.MINUTES
        );


        return Result.ok(resultMap);
    }
}
