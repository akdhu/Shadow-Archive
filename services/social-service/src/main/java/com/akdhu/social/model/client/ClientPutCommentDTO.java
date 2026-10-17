package com.akdhu.social.model.client;

import lombok.Data;

@Data
public class ClientPutCommentDTO {
    private String comment;
    private Double rating;
    private Long userId;
    private Long movieId;
}
