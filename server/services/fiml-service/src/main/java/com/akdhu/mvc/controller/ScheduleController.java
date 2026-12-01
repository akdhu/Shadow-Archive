package com.akdhu.mvc.controller;

import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.AddScheduleDTO;
import com.akdhu.mvc.model.db.schedule.SechdulesWithTicketsDTO;
import com.akdhu.mvc.service.schedules.Schedule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;

@Slf4j
@RestController
public class ScheduleController {

    @Autowired
    Schedule schedule;

    @GetMapping("/admin/schedule/getScheduleds")
    public List<SechdulesWithTicketsDTO> getScheduled(@RequestParam Long movieId){
        log.info("获取排片详情 movieId ->{}",movieId);
        return schedule.get(movieId);
    }

    @PostMapping("/admin/schedule/addSchedule")
    public ResponseEntity<Object> addSchedule(@RequestBody AddScheduleDTO clientDto){
        log.info("新增排片 ->{}",clientDto.toString());
        Result<HashMap<String, Object>> result = schedule.put(clientDto);

        if (result.isSucceed()) {
            return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
        }else {
            return ResponseEntity.status(result.getStatus()).body(result.getBackData());
        }
    }

    @DeleteMapping("/admin/schedule/delete")
    public void delSchedule(@RequestParam Integer scheduleID){
        log.info("删除排场:{}",scheduleID);
        schedule.delete(scheduleID);
    }
}
