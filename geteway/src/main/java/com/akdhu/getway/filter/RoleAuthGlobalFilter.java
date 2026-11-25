package com.akdhu.getway.filter;

import com.akdhu.getway.model.RoleRule;
import com.akdhu.model.model.constants.BusinessCodeConstant;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.List;

@Order(1)
@Slf4j
@Component
@Data
@ConfigurationProperties(prefix = "auth")
public class RoleAuthGlobalFilter implements GlobalFilter {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private List<RoleRule> roleMapping;

    @Autowired
    private ResultFail resultFail;

    private List<String> whiteMapping;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        String path = request.getURI().getPath();

        log.info("权限校验,path:{},IP:{}",path,request.getRemoteAddress());
        // 白名单校验
        boolean isInWhite = whiteMapping.stream().anyMatch(path::startsWith);
        if (isInWhite) {
            log.info("白名单路径:{}",path);
            return chain.filter(exchange);
        }

        RoleRule pathMatch = roleMapping.stream()
                .filter(r -> StringUtils.hasText(r.getPath()))
                .filter(r -> PATH_MATCHER.match(r.getPath(), path))
                .max(Comparator.comparingInt(r -> r.getPath().length())) // 取出匹配最精确的
                .orElse(null);
        if (null == pathMatch) {
            log.error("没有匹配规则,path:{}",path);
           return resultFail.fail(exchange, HttpStatus.NOT_FOUND,404,"未知请求路径");
        }

        // 判断权限
        HttpHeaders headers = request.getHeaders();
        String userRoleStr = headers.getFirst("X-User-Role");
        int userRole = Integer.parseInt(userRoleStr);


        if (userRole<pathMatch.getRole()) { // 用户权限小于URI所需权限
            log.warn("访问:{}权限不足，请求用户权限:{}",path,userRole);
            return resultFail.fail(exchange,HttpStatus.UNAUTHORIZED,
                    BusinessCodeConstant.USER_UNAUTHENTICATED,"用户权限不足");
        }
        log.info("权限校验通过");
        return chain.filter(exchange.mutate().build());
    }
}
