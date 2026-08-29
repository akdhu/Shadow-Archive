package com.akdhu.secretpass.config;

import com.akdhu.secretpass.pass.UserSignPass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(UserSignPass.class)
public class UserSignPassConf {

}
