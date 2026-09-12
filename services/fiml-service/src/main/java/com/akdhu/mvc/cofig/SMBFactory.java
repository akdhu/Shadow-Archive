package com.akdhu.mvc.cofig;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.smb.session.SmbSessionFactory;

@ConfigurationProperties(prefix = "smb")
@Data
@Configuration
public class SMBFactory {


    private String host;

    private Integer port;

    private String domain;

    private String username;

    private String password;

    private String shareAndDir;


    @Bean
    public SmbSessionFactory smbSessionFactory(){
        SmbSessionFactory factory = new SmbSessionFactory();
        factory.setHost(host);
        factory.setPort(port);
        factory.setDomain(domain);
        factory.setUsername(username);
        factory.setPassword(password);
        factory.setShareAndDir(shareAndDir);
        return factory;
    }
}
