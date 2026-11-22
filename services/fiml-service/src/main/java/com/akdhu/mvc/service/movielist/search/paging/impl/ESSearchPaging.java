package com.akdhu.mvc.service.movielist.search.paging.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.akdhu.mvc.component.ReentrantStripLock;
import com.akdhu.mvc.service.movielist.search.paging.SearchPaging;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.akdhu.mvc.constannts.Constant.*;

@Slf4j
public class ESSearchPaging implements SearchPaging {


    @Resource
    private StringRedisTemplate stringredisTemplate;

    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private ObjectMapper objectMapper;

    private static final ReentrantStripLock LOCK = new ReentrantStripLock();


    @Override
    public <T> List<T> searchWithOutPage(String keyWord, Class<T> type, String... includes) {
        Page<T> pageData = doSearchWithPage(keyWord, SUGGESTION_SEARCH_PREFIX, 0, PAGE_SIZE, 0, type, includes);
        return pageData.getContent();
    }


    @Override
    public <T> Page<T> doSearchWithPage(String keyWord, String redisPrefix, int from, int size, int pageNum, Class<T> type, String... include) {
        log.info("分页查询");
        String lowerCaseKeyWord = keyWord == null ? "match_all" : keyWord.trim().toLowerCase();
        PageRequest pageRequest = PageRequest.of(pageNum, size);
        // 去redis找关键字


        // 分页查询时缓存每页数据
        String pageSuffix = from > 0 ? from + ":" : "";
        String keyWordData = null;

        String cacheKey = redisPrefix + lowerCaseKeyWord + pageSuffix;

        try {
            log.info("缓存查找");
            keyWordData = stringredisTemplate.opsForValue().get(cacheKey);
        } catch (NullPointerException e) {
            // 没有命中缓存
            log.warn("没有命中缓存");
        }


        // 匹配上关键字直接返回数据
        if (keyWordData != null) {
            log.info("缓存命中，返回数据\n{}", keyWordData);
            // 反序列化json
            return parsePageJson(keyWordData, pageRequest, type);
        }

        long timeLine = System.currentTimeMillis() + 15_000; // 15秒超时重试
        Page<T> pageable;
        do {
            log.info("线程:{}尝试获取锁", Thread.currentThread().threadId());
            pageable = LOCK.lockModel(lowerCaseKeyWord, () -> rebuildCache(from, size, type, include, cacheKey, pageRequest, lowerCaseKeyWord));
            if (null != pageable) break;

            log.info("枪锁失败，再次尝试读取缓存");
            String cached = stringredisTemplate.opsForValue().get(cacheKey);
            if (null !=cached) { // 抢到锁的线程缓存重建完毕
                log.info("缓存重建成功，返回数据");
                pageable=parsePageJson(cached,pageRequest,type);
                break;
            }
        } while (System.currentTimeMillis() < timeLine);

        if (null==pageable) {
            log.warn("关键字:{}重建缓存超时,返回空分页",lowerCaseKeyWord);
            pageable=new PageImpl<>(new ArrayList<>(),pageRequest,0L);
        }

        return pageable;
    }

    private <T> Page<T> rebuildCache(int from, int size, Class<T> type, String[] include, String cacheKey, PageRequest pageRequest, String lowerCaseKeyWord) {
        log.info("二次缓存查询");
        String recheck = stringredisTemplate.opsForValue().get(cacheKey); // 防止释放锁的时候被同个查询线程覆盖构建
        if (null != recheck) {
            log.info("缓存命中");
            return parsePageJson(recheck, pageRequest, type);
        }

        log.info("构建ES查询条件");
        List<Query> queryMatch = queryMatch(lowerCaseKeyWord);
        // 查ES
        SearchResponse<T> searchResult;
        try {
            searchResult = esClient.search(
                    builder ->
                            builder.index("film_list")
                                    .query(lowerCaseKeyWord.equals("match_all") ? q -> q.matchAll(m -> m) :
                                            q ->
                                                    q.bool(s -> s.should(queryMatch))

                                    ).from(from)
                                    .size(size)
                                    .source(include.length > 0 ?
                                            build -> build.filter(filter -> filter.includes(Arrays.asList(include)))
                                            : build -> build
                                    ),
                    type
            );
        } catch (NullPointerException e) {
            log.warn("没有查询到数据");
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        List<T> contents = searchResult.hits().hits().stream().map(Hit::source).toList();
        // 分页
        log.info("数据查出来了，进行分页。。。。");
        long totalElements = searchResult.hits().total() != null ? searchResult.hits().total().value() : 0L;
        PageImpl<T> pageable = new PageImpl<>(contents, pageRequest, totalElements);


        log.info("建立缓存");
        // 将关键字段序列化为json字符串
        HashMap<String, Object> map = new HashMap<>();
        map.put("contents", contents);
        map.put("totalElements", totalElements);
        String jsonString = null;
        try {
            jsonString = objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            log.error("json序列化失败");
            throw new RuntimeException(e);
        }

        // TTL=10分钟加上随机的几分钟防止缓存雪崩,ES没有数据建立缓存穿透
        int timeOut = contents.isEmpty() ? EMPTY_TIMEOUT : TIME_OUT + ThreadLocalRandom.current().nextInt(5, 10);
        stringredisTemplate.opsForValue().set(cacheKey, jsonString, timeOut, TimeUnit.MINUTES);

        return pageable;
    }

    public <T> Page<T> parsePageJson(String json, PageRequest pageRequest, Class<T> type) {
        HashMap<String, Object> map = null;
        try {
            map = objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            log.error("反序列化失败");
            throw new RuntimeException(e);
        }
        // 将map里的值转换为list
        List<T> contents = objectMapper.convertValue(map.get("contents"), objectMapper.getTypeFactory().constructCollectionType(List.class, type));
        long totalElements = ((Number) map.get("totalElements")).longValue();
        return new PageImpl<>(contents, pageRequest, totalElements);
    }

    @Nonnull
    private static List<Query> queryMatch(String keyWord) {
        List<Query> queryMatch = new ArrayList<>();
        queryMatch.add(
                Query.of(q -> q.match(m -> m.field("title").query(keyWord)))
        );
        queryMatch.add(
                Query.of(q -> q.match(m -> m.field("original_title").query(keyWord)))
        );
        queryMatch.add(
                Query.of(q -> q.term(t -> t.field("actors").value(keyWord)))
        );
        queryMatch.add(
                Query.of(q -> q.term(t -> t.field("director").value(keyWord)))
        );
        queryMatch.add(
                Query.of(q -> q.term(t -> t.field("genres").value(keyWord)))
        );
        try {
            int year = Integer.parseInt(keyWord);
            queryMatch.add(
                    Query.of(q -> q.term(t -> t.field("release_year").value(year)))
            );
        } catch (NumberFormatException e) {
            // 关键字不是年份
        }
        return queryMatch;
    }
}
