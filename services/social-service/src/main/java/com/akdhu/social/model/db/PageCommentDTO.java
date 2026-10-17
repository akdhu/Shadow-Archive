package com.akdhu.social.model.db;

import lombok.Data;

import java.util.List;

@Data
public class PageCommentDTO {
    private Long current;
    private Long pages;
    private Boolean hasNext;
    private List<CommentWithUserDTO> records;
}
