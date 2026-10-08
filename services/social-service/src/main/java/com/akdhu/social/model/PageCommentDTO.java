package com.akdhu.social.model;

import lombok.Data;

import java.util.List;

@Data
public class PageCommentDTO {
    private Long current;
    private Long pages;
    private List<CommentWithUserDTO> records;
}
