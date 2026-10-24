package com.akdhu.mvc.controller;


import com.akdhu.mvc.model.es.ESScheduledDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.model.es.ESSuggestionDTO;
import com.akdhu.mvc.service.movielist.search.getfilm.SearchKeyWord;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.annotation.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class SearchController {
    @Resource
    SearchKeyWord searchKeyWord;

    @GetMapping("/filmKeyWord")
    public ResponseEntity<List<ESSuggestionDTO>> filmKeyWord(@RequestParam(value = "keyWord") String keyWord) throws JsonProcessingException {
        List<ESSuggestionDTO> filmList = searchKeyWord.suggestionTitle(keyWord);
        if (filmList.isEmpty()){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(filmList);
    }

    @GetMapping("/searchFilms")
    public ResponseEntity<Page<ESSearchResultDTO>> searchResult(@RequestParam("q") String keyWord, @RequestParam("page") int page) throws JsonProcessingException {
        System.out.println("searchResult");
        Page<ESSearchResultDTO> searchResult = searchKeyWord.searchResult(keyWord, page);
        return ResponseEntity.status(HttpStatus.OK).body(searchResult);
    }

    // TODO
    @GetMapping("/schedule/searchFilms")
    public ResponseEntity<Page<ESScheduledDTO>> scheduledSearchResult(@RequestParam("q") String keyWord, @RequestParam("page") int page) throws JsonProcessingException {
        System.out.println("searchResult");
        Page<ESScheduledDTO> searchResult = searchKeyWord.ScheduleSearch(keyWord, page);
        return ResponseEntity.status(HttpStatus.OK).body(searchResult);
    }
}
