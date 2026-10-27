package com.akdhu.mvc.model.client;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class AddScheduleDTO {

    private Long movieId;

    private String hall;

    private BigDecimal price;

    private LocalDate date;

    private LocalTime time;

    private Integer status;

    private LocalDateTime saleStartTime;

    private LocalDateTime saleEndTime;



}
