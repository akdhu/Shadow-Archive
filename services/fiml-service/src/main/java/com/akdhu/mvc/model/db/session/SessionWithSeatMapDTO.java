package com.akdhu.mvc.model.db.session;

import com.akdhu.mvc.serialization.DBSeatLayoutSerialize;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

@Data
public class SessionWithSeatMapDTO {
    private String id;
    private LocalTime time;
    private String hall;
    private BigDecimal price;
    @TableField(typeHandler = DBSeatLayoutSerialize.class)
    private List<SeatMapDTO> seatMap;
}
