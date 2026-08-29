package com.akdhu.secretpass.pass;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;


@Data
@ConfigurationProperties(prefix = "secretpass.user-sign")
public class UserSignPass {
    private String password;
}
