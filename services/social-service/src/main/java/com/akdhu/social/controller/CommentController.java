package com.akdhu.social.controller;

import com.akdhu.social.model.client.ClientPutCommentDTO;
import com.akdhu.social.model.db.PageCommentDTO;
import com.akdhu.social.service.FilmComment;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class CommentController {
    @Resource
    FilmComment filmComment;

    @GetMapping("/getComments")
    public ResponseEntity<PageCommentDTO> getComment(Long id, int page){
        log.info("请求进来了");
        PageCommentDTO comments = filmComment.getComment(id, page);
        if (null == comments) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(comments);
    }

    @PostMapping("/putComment")
    public void putComment(@RequestBody ClientPutCommentDTO clientDTO){
        filmComment.putComment(clientDTO);
    }
}
