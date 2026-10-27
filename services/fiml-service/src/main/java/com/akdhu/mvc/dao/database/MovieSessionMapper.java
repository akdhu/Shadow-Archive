package com.akdhu.mvc.dao.database;

import com.akdhu.mvc.model.db.session.SessionWithSeatMapDTO;
import com.akdhu.mvc.serialization.DBSeatLayoutSerialize;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface MovieSessionMapper {
    @Select("""
            SELECT ms.id, ms.time, ms.price, hall.name AS hall, hall.seat_layout
            FROM movie_schedule AS ms
                     LEFT JOIN hall ON ms.hall_id = hall.id
            WHERE ms.movie_id = #{movieId}
              AND ms.status IN (1,2)
              AND ms.sale_start_time <= NOW()
              AND ms.sale_end_time > NOW()
            """)
    @Result(column = "id", property = "id")
    @Result(column = "time", property = "time")
    @Result(column = "hall", property = "hall")
    @Result(column = "price", property = "price")
    @Result(column = "seat_layout", property = "seatMap",typeHandler = DBSeatLayoutSerialize.class)
    List<SessionWithSeatMapDTO> selectSession(Long movieId);
}
