package com.akdhu.mvc.service.schedules;

import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.AddScheduleDTO;
import com.akdhu.mvc.model.db.schedule.SechdulesWithTicketsDTO;

import java.util.HashMap;
import java.util.List;

public interface Schedule {

    Result<HashMap<String, Object>> put(AddScheduleDTO clientDto);

    List<SechdulesWithTicketsDTO> get(Long movieId);

    Result<HashMap<String, Object>> delete(Integer scheduleID);
}
