package com.akdhu.getway.filter;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.*;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import com.akdhu.getway.dao.UserMapper;
import com.akdhu.getway.model.UserTokenBean;
import com.akdhu.mvc.model.databasedto.DBUserDTO;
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
import java.util.List;

import static com.akdhu.getway.constants.Constants.TIME_PATTERN;
import static com.akdhu.getway.constants.Constants.USER_TOKEN_PREFIX;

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

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    UserMapper userMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        System.out.println("请求进入网关");

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 判断请求路径是否在白名单里
        boolean isInWhitePath = WHITE_PATH.stream().anyMatch(path::startsWith);
        if (isInWhitePath) {
            System.out.println("请求在白名单");
            return chain.filter(exchange);
        }
        System.out.println("请求不在白名单里");
        // 获取请求头携带的Token
        HttpHeaders headers = request.getHeaders();
        String access = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (access == null) {
            System.out.println("没有请求头");
            return fail(exchange, HttpStatus.UNAUTHORIZED, "authenticate was fail");
        }

        // 验证token

        JWT jwt = JWT.of(access);
        // 验证签名
        HMacJWTSigner signer = new HMacJWTSigner(
                HmacAlgorithm.HmacMD5.getValue(),
                signKey.getBytes()
        );
        if (!jwt.verify(signer)) {
            return fail(exchange, HttpStatus.UNAUTHORIZED, "authenticate was fail");
        }
        System.out.println("签名验证通过");

        String payload = jwt.getPayloads().toString();
        boolean json = JSONUtil.isTypeJSON(payload);
        if (!json) {
            log.error("Token格式错误");
            return fail(exchange, HttpStatus.UNAUTHORIZED, "用户验证失败");
        }
        System.out.println("载体"+payload);


        JSONObject jsonObject = JSONUtil.parseObj(payload);
        UserTokenBean userToken = jsonObject.toBean(UserTokenBean.class);
        System.out.println("token信息");
        System.out.println(userToken.toString());

        LocalDateTime parse = LocalDateTime.parse(userToken.getPassTime(), DateTimeFormatter.ofPattern(TIME_PATTERN));
        System.out.println("token时间"+userToken.getPassTime());
        // 验证access是否过期
        if (LocalDateTime.now().isAfter(parse)) {
            System.out.println("token过期了");
            // 拿refreshToken去redis找
            String refresh = headers.getFirst("RefreshToken");

            String redisRefresh = stringRedisTemplate.opsForValue().get(USER_TOKEN_PREFIX+userToken.getUserName());
            if (redisRefresh == null || refresh==null){
                // redis没有找到登录过期重新登录
                return fail(exchange, HttpStatus.UNAUTHORIZED, "登录过期请重新登录");
            }
            System.out.println(redisRefresh);
            // 两字符串不一致返回验证失败
            if (!refresh.equals(redisRefresh)){
                System.out.println("refresh被篡改");
                return fail(exchange,HttpStatus.UNAUTHORIZED,"用户验证失败请重新登录");
            }

        }

        System.out.println("验证完成");
        return chain.filter(exchange.mutate().build());
    }

    @NonNull
    private static Mono<Void> fail(ServerWebExchange exchange, HttpStatus statuCode, String message) {
        log.warn(message);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(statuCode);
        // 设置响应体
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        String key = "{\"" + "msg" + "\"";
        String val = "\"" + message + "\"}";
        byte[] bytes = (key + ":" + val).getBytes(StandardCharsets.UTF_8);
        DataBuffer wrap = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(wrap));
    }

}
