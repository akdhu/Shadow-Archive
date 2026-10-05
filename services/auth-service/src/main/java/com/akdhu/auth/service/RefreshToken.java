package com.akdhu.auth.service;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import com.akdhu.auth.authtoken.TokenIssuer;
import com.akdhu.auth.constant.Constants;
import com.akdhu.auth.openfeign.secretpass.SecretPassFeignClient;
import com.akdhu.model.model.util.Result;
import feign.FeignException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import static com.akdhu.auth.constant.Constants.USER_TOKEN_PREFIX;
import static com.akdhu.model.model.constants.BusinessCodeConstant.*;

@Slf4j
@Service
public class RefreshToken implements ReFresh{

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    SecretPassFeignClient secretPassFeignClient;

    @Resource
    TokenIssuer tokenIssuer;

    @Override
    public Result<Map<String, String>> freshToken(Map<String, String> header, Map<String, Object> requestBody) {

        Map<String, String> userInfo = (Map<String, String>) requestBody.get("userInfo");


        HashMap<String, String> failResultMap = new HashMap<>();

        String clientToken = header.get("refresh-token");
        if (clientToken == null || clientToken.isEmpty()){
            //  没有Token
            log.error("没有收到客户端的token");
            failResultMap.put("businessCode",String.valueOf(HAS_NO_HEADER));
            return Result.fail(HttpStatus.UNAUTHORIZED,failResultMap);
        }
        // 验证ClientToken

        // 获取密钥
        String signKey = null;
        try {
            log.info("获取远程密钥");
            signKey = secretPassFeignClient.getSignKey();
        } catch (FeignException e) {
            // 远程调用出错
            log.error("无法获取远程密钥服务");
            failResultMap.put("businessCode",String.valueOf(DISTANCE_SERVE_ERR));
            failResultMap.put("msg","服务器内部错误");
            return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR,failResultMap);
        }


        HMacJWTSigner signer = new HMacJWTSigner(HmacAlgorithm.HmacMD5.getValue(), signKey.getBytes());
        JWT clientTokenJwt = JWT.of(clientToken);
        log.info("验证client token");
        if (!clientTokenJwt.verify(signer)) {
            // client token验证不通过
            failResultMap.put("businessCode",String.valueOf(SIGN_VERIFY_ERR));
            failResultMap.put("msg","签名验证错误");
            return Result.fail(HttpStatus.UNAUTHORIZED,failResultMap);
        }

        log.info("客户端token验证通过");

        // redis找refresh
        log.info("查找缓存");
        String username = userInfo.get("userName");
        String redisRefresh = stringRedisTemplate.opsForValue().get(USER_TOKEN_PREFIX + username);
        if(null == redisRefresh){
            log.error("无法获取缓存");
            failResultMap.put("businessCode",String.valueOf(TOKEN_VERIFY_ERR));
            failResultMap.put("msg","Token验证失败");
            return Result.fail(HttpStatus.UNAUTHORIZED,failResultMap);
        }
        // 验证token
        log.info("验证redis token");

        JWT redisTokenJwt = JWT.of(redisRefresh);
        if (!redisTokenJwt.verify(signer)) {
            // redis签名验证没通过
            failResultMap.put("businessCode",String.valueOf(SIGN_VERIFY_ERR));
            failResultMap.put("msg","签名验证错误");
            return Result.fail(HttpStatus.UNAUTHORIZED,failResultMap);
        }

        // 比对
        log.info("redis token验证通过，开始比对");

        if (!clientToken.equals(redisRefresh)) {
            // 客户端token和redis token比对失败
            failResultMap.put("businessCode",String.valueOf(TOKEN_VERIFY_ERR));
            failResultMap.put("msg","客户端token已被修改");
            return Result.fail(HttpStatus.UNAUTHORIZED,failResultMap);
        }
        log.info("比对成功，签发新token");

        // 签名一个新的Token
        HashMap<String, String> map = new HashMap<>();
        map.put("userName",username);
        map.put("role",userInfo.get("userInfo"));
        map.put("userId",userInfo.get("userId"));
        String passTime = LocalDateTime.now().plusHours(1).format(DateTimeFormatter.ofPattern(Constants.TIME_PATTERN));
        map.put("passTime",passTime);

       return tokenIssuer.grant(username, map, 3L);
    }
}
