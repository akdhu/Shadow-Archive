package com.akdhu.mvc.controller;

import com.akdhu.mvc.model.es.ESFilmDTO;
import com.akdhu.mvc.service.search.getfilm.FilmDetails;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FilmDetailsController {

    @Resource
    FilmDetails filmDetails;

    @GetMapping("/details")
    public ResponseEntity<ESFilmDTO> getDetails(@RequestParam Long id){
        System.out.println("请求进来了");
        ESFilmDTO detail = filmDetails.getDetails(id);
        if (detail== null){
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(detail);

    }

}
