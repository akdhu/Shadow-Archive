package com.akdhu.mvc.dao.database;

import com.akdhu.mvc.model.db.schedule.MovieScheduleDTO;
import com.akdhu.mvc.model.db.schedule.SechdulesWithTicketsDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface MovieScheduleMapper extends BaseMapper<MovieScheduleDTO> {

    @Select("""
            SELECT ms.id,
                   movie_id,
                   date,
                   time,
                   ms.sale_end_time,
                   ms.price,
                   hall.name AS hall,
                   hall.total_seats - COUNT(ss.schedule_id) AS remaining
            FROM movie_schedule AS ms
                     LEFT JOIN hall ON ms.hall_id = hall.id
                     LEFT JOIN schedule_seat as ss ON schedule_id = ms.id
            WHERE ms.movie_id = #{movieId} AND sale_end_time > NOW()
            GROUP BY ms.id, movie_id, date, time, ms.price, hall.name
            """)
    List<SechdulesWithTicketsDTO> getSchedulesWithTickets(Long movieId);


}
