package com.akdhu.mvc.dao;

import com.akdhu.mvc.model.db.GetOrderDTO;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GetOrderMapper {
/*    @Select("""
            SELECT ot.order_num,
                   movie.title,
                   movie.cover_url,
                   ms.date,
                   ms.time,
                   hall.name AS hall,
                   ot.seats,
                   ot.total_price,
                   ot.status
            FROM order_table AS ot
                     LEFT JOIN movie ON ot.movie_id = movie.id
                     LEFT JOIN movie_schedule AS ms ON ot.schedule_id = ms.id
                     LEFT JOIN hall ON ms.hall_id = hall.id
            WHERE ot.user_id = #{userId} AND ot.status = #{status}
            """)
    @Result(column = "seats",property = "seats",typeHandler = DBJsonTypeHandler.class)*/
    List<GetOrderDTO> getOrder(Long userId,Integer status,Long nextCursor);
}
