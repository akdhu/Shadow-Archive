package com.akdhu.mvc.model.db;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class GetOrderDTO {
    private Long id;
    private String orderNum;
    private String title;
    private String coverUrl;
    private LocalDate date;
    private LocalTime time;
    private String hall;
    private List<String> seats;
    private BigDecimal totalPrice;
    private Integer status;
}
