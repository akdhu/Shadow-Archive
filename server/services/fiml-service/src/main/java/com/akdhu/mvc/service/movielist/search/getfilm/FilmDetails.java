package com.akdhu.mvc.service.movielist.search.getfilm;

import com.akdhu.mvc.model.es.ESFilmDTO;

public interface FilmDetails {

    ESFilmDTO getDetails(Long id);
}
