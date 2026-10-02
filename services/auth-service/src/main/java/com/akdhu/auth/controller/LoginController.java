package com.akdhu.auth.controller;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.service.LoginService;
import com.akdhu.model.model.util.Result;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginController {
    @Resource
    LoginService loginService;

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody ClientUserDTO clientU){
        System.out.println("=======登录请求进来了==============");
        // 判断空值
        if(BeanUtil.hasNullField(clientU,"userId","phone","role")){
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("用户名或密码为空");
        }
        Result result = loginService.login(clientU);
        return ResponseEntity.status(result.getStatus()).body(result.getBackData());
    }
}
