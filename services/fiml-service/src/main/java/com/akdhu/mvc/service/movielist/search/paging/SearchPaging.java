package com.akdhu.mvc.service.movielist.search.paging;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;

import java.util.List;

public interface SearchPaging {

    <T> List<T> searchWithOutPage(String keyWord, Class<T> type, String ...includes) throws JsonProcessingException;
    <T> Page<T> doSearchWithPage(String keyWord, String redisPrefix, int from, int size, int pageNum, Class<T> type, String... include) throws JsonProcessingException;
}
