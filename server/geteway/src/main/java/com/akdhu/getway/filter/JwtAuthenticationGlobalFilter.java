package com.akdhu.getway.filter;

import cn.hutool.core.exceptions.ValidateException;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.*;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.HMacJWTSigner;
import com.akdhu.getway.model.UserTokenBean;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.akdhu.model.model.constants.BusinessCodeConstant.*;

@Component
@Order(0)
@Slf4j
@Data
@ConfigurationProperties(prefix = "auth")
public class JwtAuthenticationGlobalFilter implements GlobalFilter {


    // 签名key
    @Value("${secretpass.sign.key}")
    private String signKey;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ResultFail resultFail;

    private static final String JTI_BLACKLIST="user:jti:";
    // 白名单路径
    private List<String> whiteMapping;


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 判断请求路径是否在白名单里
        boolean isInWhitePath = whiteMapping.stream().anyMatch(path::startsWith);
        if (isInWhitePath) {
            log.info("白名单请求:{}", path);
            return chain.filter(exchange);
        }

        // 获取请求头携带的Token
        log.info("获取Token");
        HttpHeaders headers = request.getHeaders();
        String access = headers.getFirst(HttpHeaders.AUTHORIZATION);

        if (access == null) {
            log.error("请求没有携带Token");
            return resultFail.fail(exchange, HttpStatus.UNAUTHORIZED, HAS_NO_HEADER, "没有携带token");
        }

        String subAccess = access;
        if (access.regionMatches(true, 0, "Bearer", 0, 7)) { // 剥离Bearer
            subAccess = access.substring(7).trim();
        }

        // 验证token
        log.info("验证token ->{}", subAccess);
        JWT jwt = JWT.of(subAccess);
        // 验证签名
        HMacJWTSigner signer = new HMacJWTSigner(
                HmacAlgorithm.HmacSHA256.getValue(),
                signKey.getBytes()
        );
        if (!jwt.verify(signer)) {
            log.error("签名验证失败");
            return resultFail.fail(exchange, HttpStatus.UNAUTHORIZED, SIGN_VERIFY_ERR, "签名验证错误,请先登录");
        }

        // 黑名单验证
        String jti = (String) jwt.getPayload(JWT.JWT_ID);
        if (StringUtils.hasText(jti) && redisTemplate.hasKey(JTI_BLACKLIST + jti)) {
            // token位于黑名单中
            return resultFail.fail(exchange,HttpStatus.UNAUTHORIZED,TOKEN_VERIFY_ERR,"token已被吊销");
        }

        // 验证时间
        try {
            JWTValidator.of(jwt).validateDate();
        } catch (ValidateException e) {
            return resultFail.fail(exchange, HttpStatus.UNAUTHORIZED, TOKEN_OUT_OF_TIME_ERR, "token过期");
        }


        String payload = jwt.getPayloads().toString();
        boolean json = JSONUtil.isTypeJSON(payload);
        if (!json) {
            log.error("Token格式错误");
            return resultFail.fail(exchange, HttpStatus.UNAUTHORIZED, TOKEN_VERIFY_ERR, "用户验证失败");
        }
        log.info("验证通过，token信息 ->{}", payload);

        JSONObject jsonObject = JSONUtil.parseObj(payload);
        UserTokenBean userToken = jsonObject.toBean(UserTokenBean.class);


        log.info("验证通过");
        ServerHttpRequest mutate = request.mutate()
                .header("X-User-Id", String.valueOf(userToken.getUserId()))
                .header("X-User-Name", userToken.getUserName())
                .header("X-User-Role", String.valueOf(userToken.getRole()))
                .build();
        return chain.filter(exchange.mutate().request(mutate).build());
    }

}
