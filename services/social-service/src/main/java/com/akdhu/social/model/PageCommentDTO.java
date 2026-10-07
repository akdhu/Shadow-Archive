package com.akdhu.social.model;

import lombok.Data;

import java.util.List;

@Data
public class PageCommentDTO {
    private Long current;
    private List<MovieCommentDTO> recode;
}
