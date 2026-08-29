package com.akdhu.auth.controller;


import cn.hutool.captcha.generator.RandomGenerator;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.service.SignUpService;
import com.akdhu.auth.util.Result;
import jakarta.annotation.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class SignUpController {
    @Resource
    SignUpService signService;

    @PostMapping("/signUp")
    public ResponseEntity<Object> signUp(@RequestBody ClientUserDTO clientU){
        Result result = signService.signUp(clientU);
        return ResponseEntity.status(result.getStatus()).body(result.getBackData());
    }


    @GetMapping("/getVerifyCode")
    public String getVerifyCode(){
      return new RandomGenerator(5).generate();
    }
}
