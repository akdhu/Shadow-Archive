package com.akdhu.mvc.service;

import cn.hutool.core.bean.BeanUtil;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import com.akdhu.mvc.dao.database.DBFilmMapper;
import com.akdhu.mvc.model.db.DBMovieDTO;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;


@Slf4j
@Service
public class FilmSynchorizes {
    private static final String FILM_SYNC_TIME_KEY="film:last:sync:time:"; // 上次同步时间
    private static final String SYNC_TIME_LOCK_KEY="film:last:sync:lock:"; // 同步锁

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LocalDateTime lastSyncTime;

    @Resource
    private DBFilmMapper filmMapper;

    @Resource
    private ElasticsearchClient esClient;

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${film.sync.cron}")
    public void syncFilmFromDBByRecent() {
        log.info("同步电影数据");

        // 获取上次同步时间
        String time = stringRedisTemplate.opsForValue().get(FILM_SYNC_TIME_KEY);

        lastSyncTime = time != null ?
                LocalDateTime.parse(time,DATE_TIME_FORMATTER) :
                LocalDateTime.parse(LocalDateTime.now().minusHours(5L).format(DATE_TIME_FORMATTER),DATE_TIME_FORMATTER);




        log.info("获取锁");
        String locklVal = String.valueOf(Thread.currentThread().threadId());
        Boolean lock = stringRedisTemplate.opsForValue().setIfAbsent(SYNC_TIME_LOCK_KEY, locklVal, 10L, TimeUnit.MINUTES);
        if(!Boolean.TRUE.equals(lock)){
            log.warn("获取锁失败，其他线程正在执行同步");
            return;
        }

        log.info("开始同步");
        try {
            log.info("查询比lastSyncTime时间更新的数据");
            System.out.println(lastSyncTime);
            List<DBMovieDTO> dbMovieDTOS =
                    filmMapper.selectList(new LambdaQueryWrapper<DBMovieDTO>().gt(DBMovieDTO::getUpdateTime, lastSyncTime));
            if (dbMovieDTOS.isEmpty()
            ) {
                log.info("没有找到最近更新，无需同步数据");
                return;
            }
            log.info("构建ES请求条件");
            for (DBMovieDTO dbMovieDTO : dbMovieDTOS) {
                System.out.println(dbMovieDTO.toString());
            }
            System.out.println("=========================");
            List<ESFilmDTO> esFilmDTOS = BeanUtil.copyToList(dbMovieDTOS, ESFilmDTO.class);
            for (ESFilmDTO esFilmDTO : esFilmDTOS) {
                System.out.println(esFilmDTO.toString());
            }
            List<BulkOperation> operations = esFilmDTOS.stream().map(
                    film -> new BulkOperation.Builder()
                            .index(
                                    builder -> builder.index("film_list")
                                            .id(film.getId().toString())
                                            .document(film)
                            ).build()
            ).toList();
            esClient.bulk(builder -> builder.operations(operations));

            log.info("将同步时间持久化到redis");
            String currentSyncTime = LocalDateTime.now().format(DATE_TIME_FORMATTER);
            // 将这次同步的时间存储到redis中
            stringRedisTemplate.opsForValue().set(FILM_SYNC_TIME_KEY,currentSyncTime);
            log.info("同步完成");
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            log.info("判断是否可以释放锁");
            String  unLock = stringRedisTemplate.opsForValue().get(SYNC_TIME_LOCK_KEY);
            if (locklVal.equals(unLock)){
                log.info("释放锁");
                stringRedisTemplate.delete(SYNC_TIME_LOCK_KEY);
            }else {
                log.warn("锁已被其他线程持有，跳过释放");
            }

        }

    }
}
