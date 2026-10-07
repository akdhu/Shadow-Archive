package com.akdhu.social.controller;

import com.akdhu.social.service.FilmComment;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class CommentController {
    @Resource
    FilmComment comment;
    @GetMapping("/getComments")
    public String getComment(Long id,int page){
        log.info("{}",id);
        comment.getComment(id,page);
        return "ok";
    }
}
