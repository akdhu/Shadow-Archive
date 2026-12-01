package com.akdhu.mvc.service.moviesession;

import com.akdhu.mvc.model.db.session.SessionWithSeatMapDTO;

import java.util.List;

public interface MovieSession {
    List<SessionWithSeatMapDTO> getSession(Long movieId);
}
