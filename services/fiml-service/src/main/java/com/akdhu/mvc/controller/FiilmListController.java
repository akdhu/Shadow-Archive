package com.akdhu.mvc.controller;

import com.akdhu.mvc.model.es.ClientFilmFormDTO;
import com.akdhu.mvc.model.es.ESScheduledDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.service.movielist.add.AddFilm;
import com.akdhu.mvc.service.movielist.search.getfilm.FilmListService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class FiilmListController {

    @Autowired
    FilmListService filmListService;

    @Autowired
    AddFilm addFilm;


    @GetMapping("/getFilmList")
    public ResponseEntity<Page<ESSearchResultDTO>> getFilmList(@RequestParam int page) throws JsonProcessingException {
        if(page < 0){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        Page<ESSearchResultDTO> filmList = filmListService.getFilmList(page);

        return ResponseEntity.status(HttpStatus.OK).body(filmList);
    }

    @PostMapping("/admin/addFilm")
    public ResponseEntity<Object> addFilm(ClientFilmFormDTO filmForm){
        System.out.println(filmForm.toString());
        addFilm.add(filmForm);
        return ResponseEntity.status(HttpStatus.OK).build();
    }


    @GetMapping("/admin/schedule/getFilmList")
    public ResponseEntity<Page<ESScheduledDTO>> getScheduleFilmList(@RequestParam int page) throws JsonProcessingException {
        if (page < 0){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        Page<ESScheduledDTO> scheduledFilmList = filmListService.getSchedulFilmList(page);
        return ResponseEntity.status(HttpStatus.OK).body(scheduledFilmList);
    }

}
