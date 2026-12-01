package com.akdhu.mvc.dao;

import com.akdhu.mvc.model.db.ScheduleSeatDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Set;


public interface ScheduleSeatMapper extends BaseMapper<ScheduleSeatDTO> {
    int delBySeats(Map<Integer, Set<String>> seatWithSchedule);
}
