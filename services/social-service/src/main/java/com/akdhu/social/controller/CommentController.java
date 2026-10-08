package com.akdhu.social.controller;

import com.akdhu.social.model.PageCommentDTO;
import com.akdhu.social.service.FilmComment;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class CommentController {
    @Resource
    FilmComment comment;

    @GetMapping("/getComments")
    public ResponseEntity<PageCommentDTO> getComment(Long id, int page){
        log.info("请求进来了");
        PageCommentDTO comments = comment.getComment(id, page);
        return ResponseEntity.status(HttpStatus.OK).body(comments);
    }
}
