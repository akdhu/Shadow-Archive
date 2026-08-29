package com.akdhu.secretpass.controller;

import com.akdhu.secretpass.service.FeignClientService;
import jakarta.annotation.Resource;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/secret")
@RestController
public class FeignClientCtrller {

    @Resource
    FeignClientService feignService;

    @GetMapping("/getSignKey")
    public String getSignKey(){
        System.out.println("============远程调用===================");
        String key = feignService.getKey();
        System.out.println(key);
        return key;
    }

    @GetMapping("/Hello")
    public String hello(){
        return "Hello word";
    }

}
