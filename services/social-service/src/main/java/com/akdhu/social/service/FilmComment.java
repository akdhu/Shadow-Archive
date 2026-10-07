package com.akdhu.social.service;

import com.akdhu.social.model.PageCommentDTO;

public interface FilmComment {
    PageCommentDTO getComment(Long id, int page);

}
