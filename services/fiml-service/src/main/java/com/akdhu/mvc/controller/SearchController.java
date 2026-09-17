package com.akdhu.mvc.controller;


import com.akdhu.mvc.model.ESFilmDTO;
import com.akdhu.mvc.model.ESSuggestionDTO;
import com.akdhu.mvc.service.SearchKeyWord;
import com.akdhu.mvc.util.Result;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.annotation.Resource;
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
        List<ESSuggestionDTO> filmList = searchKeyWord.searchFilm(keyWord);
        if (filmList.isEmpty()){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(filmList);
    }
}
