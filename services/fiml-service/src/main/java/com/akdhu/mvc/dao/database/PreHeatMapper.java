package com.akdhu.mvc.dao.database;

import com.akdhu.mvc.model.db.schedule.MovieScheduleDTO;
import com.akdhu.mvc.model.db.schedule.PreHeatDTO;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PreHeatMapper {
    @Select("""
                SELECT ms.id,ms.sale_start_time, ms.sale_end_time, ms.status, hall.total_seats
                FROM movie_schedule AS ms
                         LEFT JOIN hall ON ms.hall_id = hall.id
                WHERE sale_start_time BETWEEN NOW() AND DATE_ADD(NOW(),INTERVAL #{intervalTime} MINUTE )
            """)
    List<PreHeatDTO> selectStartSellInMinutes(int intervalTime);
}
