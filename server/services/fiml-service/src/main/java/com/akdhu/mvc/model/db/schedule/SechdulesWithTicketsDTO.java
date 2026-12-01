package com.akdhu.mvc.model.db.schedule;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class SechdulesWithTicketsDTO {
    // 排片表
    private Integer id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long movieId;
    private LocalDate date;
    private LocalTime time;
    private LocalDateTime saleEndTime;
    private BigDecimal price;
    // hall 表
    private String hall;
    private Integer remaining;


}
