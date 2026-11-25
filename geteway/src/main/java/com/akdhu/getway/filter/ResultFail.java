package com.akdhu.getway.filter;

import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;

@Slf4j
@Component
public class ResultFail {
    public Mono<Void> fail(ServerWebExchange exchange, HttpStatus statuCode, int businessCode, String message) {
        log.warn("认证失败：code={},msg={}", businessCode, message);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(statuCode);
        // 设置响应体
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        HashMap<String, Object> map = new HashMap<>();
        map.put("businessCode", businessCode);
        map.put("msg", message);
        String jsonStr = JSONUtil.toJsonStr(map);
        byte[] bytes = jsonStr.getBytes(StandardCharsets.UTF_8);
        DataBuffer wrap = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(wrap));
    }
}
