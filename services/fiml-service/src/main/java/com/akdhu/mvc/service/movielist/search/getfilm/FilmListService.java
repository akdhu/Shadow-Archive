package com.akdhu.mvc.service.movielist.search.getfilm;

import com.akdhu.mvc.model.es.ESScheduledDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;


public interface FilmListService {
    Page<ESSearchResultDTO> getFilmList(int page) throws JsonProcessingException;

    Page<ESScheduledDTO> getSchedulFilmList(int page) throws JsonProcessingException;
}
