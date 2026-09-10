package com.akdhu.mvc.service;


import co.elastic.clients.elasticsearch.core.search.Hit;
import com.akdhu.mvc.model.ESFilmDTO;
import jakarta.annotation.Resource;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SearchKeyWordImp implements SearchKeyWord{

    @Resource
    private ElasticsearchOperations esOperations;


    @Override
    public List<ESFilmDTO> searchFilm(String keyWord) {
        System.out.println(keyWord);
        Criteria criteria = new Criteria("film_name").contains(keyWord);
        CriteriaQuery query = CriteriaQuery.builder(criteria).build();
        List<ESFilmDTO> list = esOperations.search(query, ESFilmDTO.class).stream().map(SearchHit::getContent).toList();
        // TODO 去掉测试代码
        for (ESFilmDTO esFilmDTO : list) {
            System.out.println(esFilmDTO.toString());
        }
        return list;
    }
}
