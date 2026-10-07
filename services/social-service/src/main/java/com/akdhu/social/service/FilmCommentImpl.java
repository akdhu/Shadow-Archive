package com.akdhu.social.service;

import com.akdhu.social.constants.CommentConstants;
import com.akdhu.social.dao.CommentMapper;
import com.akdhu.social.model.MovieCommentDTO;
import com.akdhu.social.model.PageCommentDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class FilmCommentImpl implements FilmComment{
    @Resource
    CommentMapper commentMapper;
    @Resource
    StringRedisTemplate stringRedis;

    @Resource
    ObjectMapper jsonMapper;

    @Override
    public PageCommentDTO getComment(Long id, int page) {
        // 缓存查询
        log.info("查询缓存，id->{},page ->{}",id,page);
        String cacheResult = stringRedis.opsForValue().get(CommentConstants.COMMENT_CATCH + id + ":" + page);
        if (cacheResult != null) {
            log.info("缓存命中反序列化缓存数据->{}",cacheResult);
            try {
                jsonMapper.readValue(cacheResult, new TypeReference<PageCommentDTO>() {});
            } catch (JsonProcessingException e) {
                log.error("反序列化失败");
                throw new RuntimeException(e);
            }
        }

        // 数据库查询
        log.info("分页查询数据库，当前页{}",page);
        // TODO Join left 多表联查
        Page<MovieCommentDTO> dtoPage = new Page<>(page,20);
        Page<MovieCommentDTO> comment = commentMapper.selectPage(dtoPage,
                new LambdaQueryWrapper<MovieCommentDTO>()
                .eq(MovieCommentDTO::getMovieId, id));

        PageCommentDTO pageComment = new PageCommentDTO();
        pageComment.setCurrent(comment.getCurrent());
        pageComment.setRecode(comment.getRecords());

        // 建立缓存
        int timeOut = pageComment.getRecode().isEmpty() ? 3 : ThreadLocalRandom.current().nextInt(4);
        log.info("建立缓存,判断缓存穿透添加超时抖动 ->{}分钟",timeOut);
        log.info("序列化记录");
        String recordJson;
        try {
            recordJson = jsonMapper.writeValueAsString(pageComment);
        } catch (JsonProcessingException e) {
            log.info("序列化查询记录失败");
            throw new RuntimeException(e);
        }
        stringRedis.opsForValue().set(CommentConstants.COMMENT_CATCH+id+":"+page,recordJson,timeOut, TimeUnit.MINUTES);
        return pageComment;
    }

}
