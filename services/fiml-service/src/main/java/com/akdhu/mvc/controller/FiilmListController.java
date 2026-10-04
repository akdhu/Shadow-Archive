package com.akdhu.mvc.controller;

import com.akdhu.mvc.model.es.ClientFilmFormDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.service.search.getfilm.FilmListService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class FiilmListController {

    @Resource
    FilmListService filmListService;

    @GetMapping("/getFilmList")
    public ResponseEntity<Page<ESSearchResultDTO>> getFilmList(@RequestParam int page) throws JsonProcessingException {
        if(page < 0){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        Page<ESSearchResultDTO> filmList = filmListService.getFilmList(page);
        for (ESSearchResultDTO esSearchResultDTO : filmList.getContent()) {
            System.out.println(esSearchResultDTO.toString());
        }
        return ResponseEntity.status(HttpStatus.OK).body(filmList);
    }

    @PostMapping("/addFilm")
    public String addFilm(ClientFilmFormDTO filmForm){
        System.out.println(filmForm.toString());
        filmListService.addFilm(filmForm);
        return "ok";
    }

}
