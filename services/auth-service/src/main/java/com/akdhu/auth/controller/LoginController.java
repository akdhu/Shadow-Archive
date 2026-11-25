package com.akdhu.auth.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.jwt.JWT;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.service.LoginService;
import com.akdhu.model.model.util.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
public class LoginController {
    @Resource
    LoginService loginService;

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody ClientUserDTO clientU){

        // 判断空值
        if(BeanUtil.hasNullField(clientU,"userId","phone","role")){
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("用户名或密码为空");
        }
        Result result = loginService.login(clientU);
        return ResponseEntity.status(result.getStatus()).body(result.getBackData());
    }

    @DeleteMapping("/logout")
    public void logout(@RequestHeader("Authorization") String auth){

        loginService.logOut(auth);

    }
}
