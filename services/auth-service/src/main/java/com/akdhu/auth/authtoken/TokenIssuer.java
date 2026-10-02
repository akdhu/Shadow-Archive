package com.akdhu.auth.authtoken;

import com.akdhu.auth.constant.Constants;
import com.akdhu.auth.openfeign.secretpass.SecretPassFeignClient;
import com.akdhu.model.model.util.Result;
import feign.FeignException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class TokenIssuer extends AuthToken{
    @Resource
    SecretPassFeignClient secretPassFeignClient;

    @Resource
    StringRedisTemplate stringRedisTemplate;


    public  Result<Map<String,String>> grant(String tokenSuffix, Map<String,?> accesspayload,Long timeout) {
        String signKey = null;
        try {
            signKey = secretPassFeignClient.getSignKey();
        }catch (FeignException e){
            log.error("无法获取签名key请检查远程服务");
           return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR);
        }
        // TODO 远程调用兜底回调

        String accessToken;
        if (accesspayload == null){
            accessToken = super.getToken(signKey);
        }else {
            accessToken = super.getToken(accesspayload,signKey);
        }

        // 生成refreshToken
        HashMap<String, String> refreshTokenMap = new HashMap<>();
        refreshTokenMap.put("tokenSuffix",tokenSuffix);
        String refreshToken = super.getToken(refreshTokenMap,signKey);

        if(accessToken == null || refreshToken == null) return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR);
        if (timeout == null) timeout = 3L;
        stringRedisTemplate.opsForValue().set(Constants.USER_TOKEN_PREFIX+ tokenSuffix,refreshToken,timeout, TimeUnit.DAYS);

        HashMap<String, String> tokenMap = new HashMap<>();
        tokenMap.put("accessToken",accessToken);
        tokenMap.put("refreshToken",refreshToken);
        return Result.ok(HttpStatus.OK,tokenMap);
    }
}
