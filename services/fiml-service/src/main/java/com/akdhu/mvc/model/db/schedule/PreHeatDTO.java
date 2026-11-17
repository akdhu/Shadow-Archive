package com.akdhu.mvc.model.db.schedule;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PreHeatDTO {
    private Long id;
    private LocalDateTime saleStartTime;
    private LocalDateTime saleEndTime;
    private Integer status;
    private Integer totalSeats;

}
