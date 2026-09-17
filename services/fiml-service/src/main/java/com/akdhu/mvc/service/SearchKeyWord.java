package com.akdhu.mvc.service;

import com.akdhu.mvc.model.ESSuggestionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.util.List;

public interface SearchKeyWord {
    List<ESSuggestionDTO> searchFilm(String keyWord) throws JsonProcessingException;
}
