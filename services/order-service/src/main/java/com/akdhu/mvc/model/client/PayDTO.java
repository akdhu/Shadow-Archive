package com.akdhu.mvc.model.client;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PayDTO {
    private Long userId;
    private String orderNum;
    private String payMethod;
    private Integer scheduleId;
    private String[] seats;
    private BigDecimal totalPrice;

}
