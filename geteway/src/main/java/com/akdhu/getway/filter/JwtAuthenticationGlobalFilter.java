package com.akdhu.getway.filter;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.*;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import com.akdhu.getway.dao.UserMapper;
import com.akdhu.getway.model.UserTokenBean;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;

import static com.akdhu.getway.constants.Constants.*;
import static com.akdhu.model.model.constants.BusinessCodeConstant.*;

@Component
@Order(0)
@Slf4j
public class JwtAuthenticationGlobalFilter implements GlobalFilter {


    // 签名key
    @Value("${secretpass.sign.key}")
    private String signKey;

    // 白名单路径
    private static final List<String> WHITE_PATH = List.of(
            "/api/auth/",
            "/api/film",
            "/api/social",
            "/api/order"

    );


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 判断请求路径是否在白名单里
        boolean isInWhitePath = WHITE_PATH.stream().anyMatch(path::startsWith);
        if (isInWhitePath) {
            log.info("白名单请求:{}",path);
            return chain.filter(exchange);
        }

        // 获取请求头携带的Token
        log.info("获取Token");
        HttpHeaders headers = request.getHeaders();
        String access = headers.getFirst(HttpHeaders.AUTHORIZATION);

        if (access == null) {
            log.error("请求没有携带Token");
            return fail(exchange, HttpStatus.UNAUTHORIZED, HAS_NO_HEADER,"没有携带token");
        }

        // 验证token
        log.info("验证token ->{}",access);
        JWT jwt = JWT.of(access);
        // 验证签名
        HMacJWTSigner signer = new HMacJWTSigner(
                HmacAlgorithm.HmacMD5.getValue(),
                signKey.getBytes()
        );
        if (!jwt.verify(signer)) {
            log.error("签名验证失败");
            return fail(exchange, HttpStatus.UNAUTHORIZED, SIGN_VERIFY_ERR,"签名验证错误");
        }

        String payload = jwt.getPayloads().toString();
        boolean json = JSONUtil.isTypeJSON(payload);
        if (!json) {
            log.error("Token格式错误");
            return fail(exchange, HttpStatus.UNAUTHORIZED,TOKEN_VERIFY_ERR, "用户验证失败");
        }
        log.info("验证通过，token信息 ->{}",payload);

        JSONObject jsonObject = JSONUtil.parseObj(payload);
        UserTokenBean userToken = jsonObject.toBean(UserTokenBean.class);


        LocalDateTime parse = LocalDateTime.parse(userToken.getPassTime(), DateTimeFormatter.ofPattern(TIME_PATTERN));
        log.info("验证是否过期,access签发时间 ->{}",userToken.getPassTime());
        // 验证access是否过期
        if (LocalDateTime.now().isAfter(parse)) {
            // 返回状态码给前端携带refresh重新请求auth-service

            log.error("token过期");
            return fail(exchange,HttpStatus.UNAUTHORIZED,TOKEN_OUT_OF_TIME_ERR,"access过期");
        }

        log.info("验证通过");
        return chain.filter(exchange.mutate().build());
    }

    @NonNull
    private static Mono<Void> fail(ServerWebExchange exchange, HttpStatus statuCode,int businessCode, String message) {
        log.warn("认证失败：code={},msg={}",businessCode,message);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(statuCode);
        // 设置响应体
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        HashMap<String, Object> map = new HashMap<>();
        map.put("businessCode",businessCode);
        map.put("msg",message);
        String jsonStr = JSONUtil.toJsonStr(map);
        byte[] bytes = jsonStr.getBytes(StandardCharsets.UTF_8);
        DataBuffer wrap = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(wrap));
    }

}
