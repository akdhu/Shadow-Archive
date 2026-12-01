package com.akdhu.mvc.archive;

/*
* 定期凌晨低负载的时候整理表中的碎片
* 涉及表：
* movie_schedule , schedule_seat
* */

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OptimizeIndex {
    @Autowired
    JdbcTemplate jdbcTemplate;

    @Scheduled(cron = "0 0 4 15 2/2 ?")
    public void optimize(){
        log.info("执行索引重建");
        try {
            jdbcTemplate.execute("OPTIMIZE TABLE movie_schedule ,order_table , schedule_seat");
        } catch (DataAccessException e) {
            log.error("索引重建失败{}",e.getCause().toString());
            throw new RuntimeException(e);
        }
        log.info("重建完成");
    }
}
