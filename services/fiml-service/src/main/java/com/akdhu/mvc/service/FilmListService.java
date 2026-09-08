package com.akdhu.mvc;

import com.akdhu.mvc.model.ESFilmDTO;
import org.springframework.data.domain.Page;


public interface FilmListService {
    Page<ESFilmDTO> getFilmList(int page);
}
