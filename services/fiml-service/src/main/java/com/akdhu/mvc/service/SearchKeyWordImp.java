package com.akdhu.mvc.service;


import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.akdhu.mvc.model.ESSuggestionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.akdhu.mvc.constannts.Constant.*;


@Service
public class SearchKeyWordImp implements SearchKeyWord {


    @Resource
    private StringRedisTemplate stringredisTemplate;

    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private ObjectMapper objectMapper;


    @Override
    public List<ESSuggestionDTO> searchFilm(String keyWord) throws JsonProcessingException {
        String lowerCaseKeyWord =keyWord.trim().toLowerCase();
        // 去redis找关键字
        String keyWordData = stringredisTemplate.opsForValue().get(SUGGESTION_SEARCH_PREFIX +lowerCaseKeyWord);
        System.out.println(keyWordData);
        // 匹配上关键字直接返回数据
        if (keyWordData != null){
            System.out.println(keyWordData);
            // 反序列化json
            return objectMapper.readValue(keyWordData, new TypeReference<List<ESSuggestionDTO>>() {});
        }

        List<Query> queryMatch = queryMatch(lowerCaseKeyWord);
        // 查ES
        // TODO 加锁
        SearchResponse<ESSuggestionDTO> searchResult;
        try {
             searchResult = esClient.search(
                    builder ->
                            builder.index("film_list")
                                    .query(
                                            q ->
                                                    q.bool(s -> s.should(queryMatch))

                                    ).size(10)
                                    .source( build -> build.filter(
                                            filter -> filter.includes("*title")
                                    )),
                    ESSuggestionDTO.class
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        List<ESSuggestionDTO> list = searchResult.hits().hits().stream().map(Hit::source).toList();


        /*
        * redis缓存关键字搜索到的结果
        * */

        // 将list序列化为json字符串
        String jsonString = objectMapper.writeValueAsString(list);

        // TTL=10分钟加上随机的几分钟防止缓存雪崩,ES没有数据建立缓存穿透
        int timeOut = list.isEmpty() ? EMPTY_TIMEOUT : TIME_OUT+ ThreadLocalRandom.current().nextInt(3);
        stringredisTemplate.opsForValue().set(SUGGESTION_SEARCH_PREFIX +lowerCaseKeyWord,jsonString,timeOut, TimeUnit.MINUTES);

        return list;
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
