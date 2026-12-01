package com.akdhu.mvc.model.db;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
@EqualsAndHashCode
public class RebuildCacheForOrderDTO {
    private Integer remainSeat;
    private LocalDateTime saleEndTime;
}
