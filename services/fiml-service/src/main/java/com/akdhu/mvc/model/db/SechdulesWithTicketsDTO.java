package com.akdhu.mvc.model.db;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class SechdulesWithTicketsDTO {
    // 排片表
    private Integer id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long movieId;
    private LocalDate date;
    private LocalTime time;
    private BigDecimal price;
    // hall 表
    private String hall;
    private Integer remaining;


}
