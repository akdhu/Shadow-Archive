package com.akdhu.mvc.service;


import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.akdhu.mvc.model.ESFilmDTO;
import jakarta.annotation.Resource;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


@Service
public class SearchKeyWordImp implements SearchKeyWord {

    @Resource
    private ElasticsearchOperations esOperations;

    @Resource
    private ElasticsearchClient esClient;

    @Override
    public List<ESFilmDTO> searchFilm(String keyWord) {
        System.out.println(keyWord);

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

        SearchResponse<ESFilmDTO> searchResult;
        try {
             searchResult = esClient.search(
                    builder ->
                            builder.index("film_list")
                                    .query(
                                            q ->
                                                    q.bool(s -> s.should(queryMatch))

                                    ),
                    ESFilmDTO.class
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // TODO 去掉测试代码
        List<ESFilmDTO> list = searchResult.hits().hits().stream().map(Hit::source).toList();
        for (ESFilmDTO esFilmDTO : list) {
            System.out.println(esFilmDTO);
        }
        return list;
    }
}
