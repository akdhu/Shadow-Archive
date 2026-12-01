package com.akdhu.mvc.controller;

import com.akdhu.mvc.model.db.session.SessionWithSeatMapDTO;
import com.akdhu.mvc.service.moviesession.MovieSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
public class SessionController {
    @Autowired
    MovieSession movieSession;

    @GetMapping("/session/getSession")
    public ResponseEntity<List<SessionWithSeatMapDTO>> getSession(@RequestParam Long movieId){
        log.info("获取影片场次 ->{}",movieId);
        List<SessionWithSeatMapDTO> session = movieSession.getSession(movieId);
        if (session.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(session);
    }
}
