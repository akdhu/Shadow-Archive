package com.akdhu.auth.authtoken;

import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import org.springframework.lang.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class AuthToken implements Token {


    @Nullable
    public String getToken(Map<String,?> payloads, String signKey) {

        JWT jwt = JWT.create();
        jwt.addPayloads(payloads);

        if (signKey == null) {
            log.error("无法获取签名key请检查远程服务");
            return null;
        }

        HMacJWTSigner jwtSigner = new HMacJWTSigner(
                HmacAlgorithm.HmacMD5.getValue(), signKey.getBytes()
        );
        String token = jwt.setSigner(jwtSigner).sign();
        return token;
    }

    public String getToken(String signKey){
        JWT jwt = JWT.create();

        if (signKey == null) {
            log.error("无法获取签名key请检查远程服务");
            return null;
        }

        HMacJWTSigner jwtSigner = new HMacJWTSigner(
                HmacAlgorithm.HmacMD5.getValue(), signKey.getBytes()
        );
        return jwt.setSigner(jwtSigner).sign();
    }


}
