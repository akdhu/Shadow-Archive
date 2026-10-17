package com.akdhu.social.service;

import com.akdhu.social.model.client.ClientPutCommentDTO;
import com.akdhu.social.model.db.PageCommentDTO;

public interface FilmComment {
    PageCommentDTO getComment(Long id, int page);

    void putComment(ClientPutCommentDTO clientDTO);
}
