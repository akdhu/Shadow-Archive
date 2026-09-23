package com.akdhu.mvc.service;

import com.akdhu.mvc.model.es.ESFilmDTO;

public interface FilmDetails {

    ESFilmDTO getDetails(Long id);
}
