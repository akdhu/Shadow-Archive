package com.akdhu.auth.config;


import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MysqlDataSource {

    @ConfigurationProperties("spring.datasource")
    @Bean
    public DruidDataSource dataSource(){
        return new DruidDataSource();

    }
}
