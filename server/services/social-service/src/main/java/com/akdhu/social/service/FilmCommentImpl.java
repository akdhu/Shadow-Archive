package com.akdhu.social.service;

import com.akdhu.model.model.constants.RedisConsumerConstants;
import com.akdhu.social.component.lock.impl.ReentrantStripLock;
import com.akdhu.social.constants.CommentConstants;
import com.akdhu.social.dao.CommentWithUserMapper;
import com.akdhu.social.dao.MovieCommentMapper;
import com.akdhu.social.model.client.ClientPutCommentDTO;
import com.akdhu.social.model.db.CommentWithUserDTO;
import com.akdhu.social.model.db.MovieComment;
import com.akdhu.social.model.db.PageCommentDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class FilmCommentImpl implements FilmComment {
    @Resource
    private CommentWithUserMapper commentWithUserMapper;

    @Resource
    private MovieCommentMapper commentMapper;

    @Resource
    private StringRedisTemplate stringRedis;

    @Resource
    private ObjectMapper jsonMapper;

    private static final int LOCK_NUM = 128;
    private static final ReentrantStripLock LOCKS = new ReentrantStripLock(LOCK_NUM);


    @Override
    public PageCommentDTO getComment(long id, int page) {
        // 缓存查询
        log.info("查询缓存，id->{},page ->{}", id, page);
        String cacheResult = stringRedis.opsForValue().get(CommentConstants.COMMENT_CATCH + id + ":" + page);
        if (cacheResult != null) {
            log.info("缓存命中反序列化缓存数据->{}", cacheResult);
            try {
                return jsonMapper.readValue(cacheResult, new TypeReference<PageCommentDTO>() {
                });
            } catch (JsonProcessingException e) {
                log.error("反序列化失败");
                throw new RuntimeException(e);
            }
        }

//        log.info("线程:{}尝试获取锁", Thread.currentThread().threadId());
        long overTime = System.currentTimeMillis() + 15_000; // 15秒超时重试
        PageCommentDTO pageCommentDTO;
        do {
            String lockKey = id + ":" + page;
            pageCommentDTO = LOCKS.lockModel(lockKey, 2L, TimeUnit.SECONDS, () -> rebuildCache(id, page));
            if (null != pageCommentDTO) break;

            log.info("枪锁失败，查看缓存是否重建完毕");
            String checkAgain = stringRedis.opsForValue().get(CommentConstants.COMMENT_CATCH + id + ":" + page);
            if (null != checkAgain) {
                log.info("缓存重建完毕，返回数据");
                try {
                    pageCommentDTO = jsonMapper.readValue(checkAgain, new TypeReference<PageCommentDTO>() {
                    });
                    break;
                } catch (JsonProcessingException e) {
                    log.error("PageCommentDTO反序列化失败");
                    throw new RuntimeException(e);
                }
            }

        } while (System.currentTimeMillis() < overTime);
        if (null == pageCommentDTO) {
            log.warn("缓存重建等待超时");
        }
        return pageCommentDTO;
    }

    private PageCommentDTO rebuildCache(long id, int page) {
        log.info("二次查询");
        String doubleCheck = stringRedis.opsForValue().get(CommentConstants.COMMENT_CATCH + id + ":" + page);
        if (doubleCheck != null) {
            log.info("缓存命中->{}", doubleCheck);
            try {
                return jsonMapper.readValue(doubleCheck, new TypeReference<PageCommentDTO>() {
                });
            } catch (JsonProcessingException e) {
                log.error("二次缓存查询反序列化失败");
                throw new RuntimeException(e);
            }
        }


        // 数据库查询
        log.info("分页查询数据库，当前页{}", page);
        Page<CommentWithUserDTO> dtoPage = new Page<>(page, 20);
        Page<CommentWithUserDTO> comment = commentWithUserMapper.selectCommentDto(dtoPage, id);
        PageCommentDTO pageComment = new PageCommentDTO();
        pageComment.setCurrent(comment.getCurrent());
        pageComment.setRecords(comment.getRecords());
        pageComment.setPages(comment.getPages());
        pageComment.setHasNext(comment.hasNext());


        // 建立缓存
        int timeOut = pageComment.getRecords().isEmpty() ? 3 : ThreadLocalRandom.current().nextInt(5, 10);
        log.info("建立缓存,判断缓存穿透添加超时抖动 ->{}分钟", timeOut);
        log.info("序列化记录");
        String recordJson;
        try {
            recordJson = jsonMapper.writeValueAsString(pageComment);
        } catch (JsonProcessingException e) {
            log.info("序列化查询记录失败");
            throw new RuntimeException(e);
        }
        stringRedis.opsForValue().set(CommentConstants.COMMENT_CATCH + id + ":" + page, recordJson, timeOut, TimeUnit.MINUTES);
        return pageComment;
    }

    @Override
    @Transactional
    public void putComment(ClientPutCommentDTO clientDTO) {
        log.info("添加评论");
        Double clientRate = clientDTO.getRating();
        String clientComment = clientDTO.getComment();
        Long clientUId = clientDTO.getUserId();
        Long clientMovieId = clientDTO.getMovieId();
        log.info("更新数据库表for movie ->{}: \n user ->{} \n comment ->{} \n rate->{}", clientMovieId, clientUId, clientComment, clientRate);
        MovieComment movieComment = new MovieComment();
        movieComment.setComment(clientComment);
        movieComment.setUserId(clientUId);
        movieComment.setRating(clientRate);
        movieComment.setMovieId(clientMovieId);
        commentMapper.insertDuplicateComment(movieComment);


        // 发送事件
        log.info("发送消息至消息队列");
        HashMap<String, Object> redisStreamMap = new HashMap<>();
        redisStreamMap.put("movieId", clientMovieId.toString());
        redisStreamMap.put("type", "RATE_CHANGE");
        stringRedis.opsForStream().add(RedisConsumerConstants.REDIS_MESS_RATE_QUEUE, redisStreamMap);

    }

}
