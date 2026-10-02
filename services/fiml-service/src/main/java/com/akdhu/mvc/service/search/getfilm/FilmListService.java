package com.akdhu.mvc.service.search.getfilm;

import com.akdhu.mvc.model.es.ClientFilmFormDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;


public interface FilmListService {
    Page<ESSearchResultDTO> getFilmList(int page) throws JsonProcessingException;

    void addFilm(ClientFilmFormDTO filmForm);
}
