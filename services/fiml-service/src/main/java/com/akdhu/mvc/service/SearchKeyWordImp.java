package com.akdhu.mvc.service;


import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.akdhu.mvc.model.ESSearchResultDTO;
import com.akdhu.mvc.model.ESSuggestionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.akdhu.mvc.constannts.Constant.*;


@Service
public class SearchKeyWordImp implements SearchKeyWord {


    private static final int PAGE_SIZE = 1;
    @Resource
    private StringRedisTemplate stringredisTemplate;

    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private ObjectMapper objectMapper;


    @Override
    public List<ESSuggestionDTO> suggestionTitle(String keyWord) throws JsonProcessingException {
        return searchWithOutPage(keyWord, ESSuggestionDTO.class,"title");
    }

    @Override
    public Page<ESSearchResultDTO> searchResult(String keyWord, int page) throws JsonProcessingException {
        int pageNum = page - 1;
        int from = pageNum * PAGE_SIZE;
        return doSearchWithPage(keyWord,SEARCH_RESULT_PREFIX,from,PAGE_SIZE,pageNum, ESSearchResultDTO.class,"title","cover_url");
    }


    public <T> List<T> searchWithOutPage(String keyWord,Class<T> type,String ...includes) throws JsonProcessingException {
        Page<T> pageData = doSearchWithPage(keyWord, SUGGESTION_SEARCH_PREFIX, 0, PAGE_SIZE, 0, type, includes);
        return pageData.getContent();
    }

    public <T> Page<T> doSearchWithPage(String keyWord, String redisPrefix, int from, int size, int pageNum, Class<T> type, String... include) throws JsonProcessingException {
        String lowerCaseKeyWord =keyWord.trim().toLowerCase();
        PageRequest pageRequest = PageRequest.of(pageNum, size);
        // 去redis找关键字
        // 分页查询时缓存每页数据
        String pageSufix = from > 0 ? from + ":" : "";
        String keyWordData = stringredisTemplate.opsForValue().get(redisPrefix+pageSufix +lowerCaseKeyWord);

        // 匹配上关键字直接返回数据
        if (keyWordData != null){
            System.out.println(keyWordData);
            // 反序列化json
            return parsePageJson(keyWordData,pageRequest,type);
        }
        System.out.println("没有命中缓存");
        List<Query> queryMatch = queryMatch(lowerCaseKeyWord);
        // 查ES
        SearchResponse<T> searchResult;
        try {
            searchResult = esClient.search(
                    builder ->
                            builder.index("film_list")
                                    .query(
                                            q ->
                                                    q.bool(s -> s.should(queryMatch))

                                    ).from(from)
                                    .size(size)
                                    .source(include.length>0 ?
                                            build -> build.filter(filter -> filter.includes(Arrays.asList(include)))
                                            : build -> build
                                    ),
                    type
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        List<T> contents = searchResult.hits().hits().stream().map(Hit::source).toList();
        for (T content : contents) {
            System.out.println(content.toString());
        }
        // 分页
        long totalElaments = searchResult.hits().total() != null ? searchResult.hits().total().value() : 0L;

        PageImpl<T> pageable = new PageImpl<>(contents,pageRequest,totalElaments);
        /*
         * redis缓存关键字搜索到的结果
         * */

        // 将关键字段序列化为json字符串
        HashMap<String, Object> map = new HashMap<>();
        map.put("contents",contents);
        map.put("totalElements",totalElaments);
        String jsonString = objectMapper.writeValueAsString(map);
        System.out.println(jsonString);

        // TTL=10分钟加上随机的几分钟防止缓存雪崩,ES没有数据建立缓存穿透
        int timeOut = contents.isEmpty() ? EMPTY_TIMEOUT : TIME_OUT+ ThreadLocalRandom.current().nextInt(3);
        stringredisTemplate.opsForValue().set(redisPrefix+pageSufix+lowerCaseKeyWord,jsonString,timeOut, TimeUnit.MINUTES);

        return pageable;
    }

    public <T> Page<T> parsePageJson(String json,PageRequest pageRequest,Class<T> type) throws JsonProcessingException {
        HashMap<String, Object> map = objectMapper.readValue(json, new TypeReference<>() {});
        // 将map里的值转换为list
        List<T> contents = objectMapper.convertValue(map.get("contents"), objectMapper.getTypeFactory().constructCollectionType(List.class, type));
        long totalElements = ((Number) map.get("totalElements")).longValue();
        return new PageImpl<>(contents,pageRequest,totalElements);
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