package com.akdhu.secretpass.service;

import com.akdhu.secretpass.pass.UserSignPass;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class FeignClientServiceImpl implements FeignClientService{
    @Resource
    UserSignPass userSignPass;

    @Override
    public String getKey() {
        return userSignPass.getPassword();
    }
}
