package com.akdhu.mvc.service;

import com.akdhu.mvc.model.ESFilmDTO;

import java.util.List;

public interface SearchKeyWord {
    List<ESFilmDTO> searchFilm(String keyWord);
}
