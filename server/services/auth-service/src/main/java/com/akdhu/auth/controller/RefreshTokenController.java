package com.akdhu.auth.controller;

import com.akdhu.auth.service.ReFresh;
import com.akdhu.model.model.util.Result;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RefreshTokenController {
    @Resource
    ReFresh reFresh;
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(@RequestHeader Map<String,String> header, @RequestBody Map<String,Object> requestBody){
        Result<Map<String, String>> result = reFresh.freshToken(header, requestBody);
        int status = result.getStatus().value();
        if (status != 200) {
            System.out.println("验证失败");
            return ResponseEntity.status(status).body(result.getBackData());
        }


        return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
    }

}
