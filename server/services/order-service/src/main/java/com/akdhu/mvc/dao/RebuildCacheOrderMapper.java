package com.akdhu.mvc.dao;

import com.akdhu.mvc.model.db.RebuildCacheForOrderDTO;
import com.akdhu.mvc.model.db.ScheduleSeatDTO;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RebuildCacheOrderMapper {

    @Select("""
            SELECT hall.total_seats - COUNT(ss.id) AS remain_seat,ms.sale_end_time
            FROM movie_schedule AS ms
                     LEFT JOIN schedule_seat AS ss ON ss.schedule_id = ms.id
                     LEFT JOIN hall ON ms.hall_id = hall.id WHERE ms.id = #{scheduleId}
            GROUP BY hall.total_seats;
            """)
    RebuildCacheForOrderDTO buildSeat(Integer scheduleId);

    @Select("""
            SELECT ss.seat_id, ss.status,ms.sale_end_time
            FROM movie_schedule ms
                     LEFT JOIN schedule_seat AS ss ON ms.id = ss.schedule_id
            WHERE ms.id =#{scheduleId}
            """)
    List<ScheduleSeatDTO> buildStatus(Integer scheduleId);
}
