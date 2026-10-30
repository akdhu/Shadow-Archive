package com.akdhu.mvc.model.client;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserOrderDTO {
    private Long userId;
    private Long filmId;
    private BigDecimal totalPrice;
    private String[] seats; // 座位
    private Integer sessionId; // 场次id
    private String orderNum;

}
