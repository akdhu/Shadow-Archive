package com.akdhu.getway.model;

import lombok.Data;

import java.time.LocalDateTime;


@Data
public class UserTokenBean {
    private Integer role;
    private Long userId;
    private String userName;
    private String passTime;

}
