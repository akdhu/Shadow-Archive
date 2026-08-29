package com.akdhu.auth.openfeign.secretpass;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(value = "secret-pass-service")
public interface SecretPassFeignClient {

    @GetMapping("/secret/getSignKey")
    String getSignKey();
}
