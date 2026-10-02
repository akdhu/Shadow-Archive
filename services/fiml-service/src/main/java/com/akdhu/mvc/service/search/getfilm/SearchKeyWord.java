package com.akdhu.mvc.service.search.getfilm;

import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.model.es.ESSuggestionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;

import java.util.List;

public interface SearchKeyWord {
    List<ESSuggestionDTO> suggestionTitle(String keyWord) throws JsonProcessingException;

    Page<ESSearchResultDTO> searchResult(String keyWord, int page) throws JsonProcessingException;
}
