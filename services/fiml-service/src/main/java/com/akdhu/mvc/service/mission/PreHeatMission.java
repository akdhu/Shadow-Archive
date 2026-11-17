package com.akdhu.mvc.service.mission;

import com.akdhu.mvc.component.PreHeatSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class PreHeatMission {
    @Autowired
    private PreHeatSession preheat;

    @Scheduled(cron = "0 */5 * * * *")
    private void scheduleMission(){
        log.info("定时巡检开售场次");
        preheat.preHeat();
    }
}
