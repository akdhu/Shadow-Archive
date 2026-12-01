package com.akdhu.mvc.dao;

import com.akdhu.mvc.model.db.PreHeatDTO;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

@Repository
public interface PreHeatMapper {
    @Select("""
                SELECT ms.id,ms.sale_start_time, ms.sale_end_time, ms.status, hall.total_seats
                FROM movie_schedule AS ms
                         LEFT JOIN hall ON ms.hall_id = hall.id
                WHERE ms.id = #{scheduleId}
            """)
    PreHeatDTO selectSellById(Integer scheduleId);
}
