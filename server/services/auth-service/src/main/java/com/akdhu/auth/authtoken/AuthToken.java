package com.akdhu.auth.authtoken;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.HMacJWTSigner;
import org.springframework.lang.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;

@Slf4j
public class AuthToken implements Token {


    @Nullable
    public String getToken(Map<String,?> payloads, String signKey) {

        JWT jwt = JWT.create();
        jwt.addPayloads(payloads);

        if (signKey == null) {
            log.info("无法获取签名key请检查远程服务");
            return null;
        }

        HMacJWTSigner jwtSigner = new HMacJWTSigner(
                HmacAlgorithm.HmacSHA256.getValue(), signKey.getBytes()
        );
        String token = jwt.setSigner(jwtSigner).sign();
        return token;
    }

    public String getToken(Map<String,?> payloads, String signKey, LocalDateTime expire) {
        JWT jwt = JWT.create();
        jwt.addPayloads(payloads);
        jwt.setPayload(JWT.EXPIRES_AT, Date.from(expire.atZone(ZoneId.systemDefault()).toInstant()));
        if (signKey == null) {
            log.error("获取密钥签名失败");
            return null;
        }

        HMacJWTSigner jwtSigner = new HMacJWTSigner(
                HmacAlgorithm.HmacSHA256.getValue(), signKey.getBytes()
        );

        return jwt.setSigner(jwtSigner).sign();
    }

    public String getToken(String signKey){
        JWT jwt = JWT.create();

        HMacJWTSigner jwtSigner = new HMacJWTSigner(
                HmacAlgorithm.HmacSHA256.getValue(), signKey.getBytes()
        );
        return jwt.setSigner(jwtSigner).sign();
    }


}
