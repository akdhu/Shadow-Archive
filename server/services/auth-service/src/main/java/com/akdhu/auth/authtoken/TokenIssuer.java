package com.akdhu.auth.authtoken;

import com.akdhu.auth.constant.Constants;
import com.akdhu.model.model.util.Result;
import feign.FeignException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class TokenIssuer extends AuthToken{

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Value("${secretpass.user-sign.password}")
    private String signKey;

    /**
     * Token签发逻辑，由配置文件中的signKey获取签名密钥
     *
     * @param tokenSuffix Token前缀
     * @param accessPayload AccessToken存储的信息
     * @param refreshTimeout RefreshToken超时的时间
     * @return 签发的两个AccessToken和RefreshToken
     */
    public  Result<Map<String,String>> grant(String tokenSuffix, Map<String,?> accessPayload,Long refreshTimeout) {

        String accessToken;
        if (accessPayload == null){
            accessToken = super.getToken(signKey);
        }else {
            accessToken = super.getToken(accessPayload,signKey, LocalDateTime.now().plusHours(1L));
        }

        // 生成refreshToken
        HashMap<String, String> refreshTokenMap = new HashMap<>();
        refreshTokenMap.put("tokenSuffix",tokenSuffix);
        String refreshToken = super.getToken(refreshTokenMap,signKey);

        if(accessToken == null || refreshToken == null) return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR);
        refreshTimeout = refreshTimeout == null?  3L : refreshTimeout;
        stringRedisTemplate.opsForValue().set(Constants.USER_TOKEN_PREFIX+ tokenSuffix,refreshToken,refreshTimeout, TimeUnit.DAYS);

        HashMap<String, String> tokenMap = new HashMap<>();
        tokenMap.put("accessToken",accessToken);
        tokenMap.put("refreshToken",refreshToken);
        return Result.ok(HttpStatus.OK,tokenMap);
    }
}
