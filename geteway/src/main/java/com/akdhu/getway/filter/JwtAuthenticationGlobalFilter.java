package com.akdhu.getway.filter;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.JSONObject;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@Order(0)
@Slf4j
public class JwtAuthenticationGlobalFilter implements GlobalFilter {

    // 签名key
    @Value("${secretpass.sign.key}")
    private String signKey;

    // 白名单路径
    private static final List<String> WHITE_PATH = List.of(
            "/api/auth/"
    );


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        System.out.println(path);
        // 判断请求路径是否在白名单里
        boolean isInWhitePath = WHITE_PATH.stream().anyMatch(path::startsWith);
        if (isInWhitePath){
            return chain.filter(exchange);
        }
        // 获取请求头携带的Token
        String token = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (token == null){
            System.out.println("没有请求头");
            return fail(exchange,HttpStatus.UNAUTHORIZED,"authenticate was fail");
        }

        // TODO 验证token


        JWT jwt = JWT.of(token);
        System.out.println(signKey);
        // 验证签名
        HMacJWTSigner signer = new HMacJWTSigner(
                HmacAlgorithm.HmacMD5.getValue(),
                signKey.getBytes()
        );
        if(!jwt.verify(signer)){
            return fail(exchange,HttpStatus.UNAUTHORIZED,"authenticate was fail");
        }
        // TODO 验证token是否过期
        String payload = jwt.getPayloads().toString();
        System.out.println("==================="+payload);

        return chain.filter(exchange);
    }

    @NonNull
    private static Mono<Void> fail(ServerWebExchange exchange, HttpStatus statuCode,String message) {
        log.warn(message);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(statuCode);
        // 设置响应体
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE,"application/json;charset=UTF-8");
        String key = "{\""+"msg"+"\"";
        String val = "\""+message+"\"}";
        byte[] bytes = (key+":"+val).getBytes(StandardCharsets.UTF_8);
        DataBuffer wrap = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(wrap));
    }

}
