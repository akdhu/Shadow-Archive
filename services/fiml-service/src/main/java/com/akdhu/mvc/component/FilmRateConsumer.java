package com.akdhu.mvc.component;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.UpdateResponse;
import com.akdhu.model.model.constants.RedisConsumerConstants;
import com.akdhu.mvc.dao.database.MovieCommentMapper;
import com.akdhu.mvc.model.db.DBMovieDTO;
import com.akdhu.mvc.model.db.MovieCommentDTO;
import com.akdhu.mvc.model.es.ESFilmDTO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;

@Slf4j
@Component
public class FilmRateConsumer {
    @Resource
    StringRedisTemplate stringRedis;
    @Resource
    MovieCommentMapper commentMapper;

    @Resource
    ElasticsearchClient esClient;

    @PostConstruct
    public void initConsumerGroup() {
        log.info("初始化消费者组");
        try {
            String group = stringRedis.opsForStream().createGroup(
                    RedisConsumerConstants.REDIS_MESS_RATE_QUEUE,
                    RedisConsumerConstants.REDIS_MESS_RATE_GROUP
            );
            log.info("消费者组->{}创建完成", group);
        } catch (Exception e) {
            log.warn("组已存在 ->{}", e.getMessage());
        }
        log.info("启用常驻循环消息消费");
        ConsumeLoop loop = new ConsumeLoop();
        new Thread(loop).start();
    }


     class ConsumeLoop implements Runnable {

        @Override
        public void run() {
            log.info("开始循环消费");
            while (true) {
                List<MapRecord<String, Object, Object>> readRecords = stringRedis.opsForStream()
                        .read(
                                Consumer.from(
                                        RedisConsumerConstants.REDIS_MESS_RATE_GROUP,
                                        "consumer-1"),
                                StreamReadOptions.empty().block(Duration.ofSeconds(10L)),
                                StreamOffset.create(
                                        RedisConsumerConstants.REDIS_MESS_RATE_QUEUE,
                                        ReadOffset.lastConsumed())
                        );
                if (readRecords == null || readRecords.isEmpty()) {
//                    log.info("组内无任何消息，执行下一次消费");
                    continue;
                }
                for (MapRecord<String, Object, Object> readRecord : readRecords) {
                    log.info("发现消息，id->{}",readRecord.getId());
                    Long movieId = Long.valueOf(readRecord.getValue().get("movieId").toString());

                    computeRateAvg(movieId);

                    log.info("ACK消息");
                    stringRedis.opsForStream().acknowledge(
                            RedisConsumerConstants.REDIS_MESS_RATE_QUEUE,
                            RedisConsumerConstants.REDIS_MESS_RATE_GROUP,
                            readRecord.getId()
                            );
                }
            }
        }

        public void computeRateAvg(Long movieId) {
            log.info("计算平均分，movieID->{}",movieId);
            MovieCommentDTO commentDTO = commentMapper.computeSingleAVG("rating", movieId);

            log.info("同步ES,rate->{}",commentDTO.getRating());

            HashMap<String, Object> map = new HashMap<>();
            map.put("rating",commentDTO.getRating());
            map.put("rate_count",commentDTO.getCount());
            try {
                 esClient.update(builder ->
                                builder.index("film_list")
                                        .id(movieId.toString())
                                        .doc(map),
                        ESFilmDTO.class
                );
            } catch (IOException e) {
                log.error("同步失败");
                throw new RuntimeException(e);
            }

            log.info("同步完成");
        }

    }
}
