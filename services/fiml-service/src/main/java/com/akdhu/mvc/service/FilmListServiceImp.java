package com.akdhu.mvc.service;

import com.akdhu.mvc.dao.elasticsearch.FilmMapper;
import com.akdhu.mvc.model.ESFilmDTO;
import jakarta.annotation.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class FilmListServiceImp implements FilmListService{


    @Resource
    FilmMapper filmMapper;
    @Override
    public Page<ESFilmDTO> getFilmList(int page) {
        Sort sort = Sort.by(Sort.Direction.DESC, "db_id");
        PageRequest pageRequest = PageRequest.of(page, 10,sort);
        return filmMapper.findAll(pageRequest);
    }
}
