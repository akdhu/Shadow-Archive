package com.akdhu.mvc.service.movielist.search.getfilm.impl;

import com.akdhu.mvc.model.es.ESScheduledDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.service.movielist.search.getfilm.FilmListService;
import com.akdhu.mvc.service.movielist.search.paging.impl.ESSearchPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import static com.akdhu.mvc.constannts.Constant.MATCH_ALL;
import static com.akdhu.mvc.constannts.Constant.SCHEDULED_MATCH_ALL;
import static com.akdhu.mvc.constannts.Constant.PAGE_SIZE;

@Service
public class FilmListServiceImpl extends ESSearchPaging implements FilmListService {



    public static final long BEGIN_TIMESTAMP =1787678315L;


    @Override
    public Page<ESSearchResultDTO> getFilmList(int page) {
        int pageNum = page - 1;
        int from = pageNum*PAGE_SIZE;
        return super.doSearchWithPage(null, MATCH_ALL,from,PAGE_SIZE,pageNum, ESSearchResultDTO.class,"id","title","cover_url");
    }

    @Override
    public Page<ESScheduledDTO> getSchedulFilmList(int page) {
        int pageNum = page - 1;
        int from = pageNum*PAGE_SIZE;
        String[] includesList = {"id","title","cover_url","region","release_year","duration","genres"};
        return super.doSearchWithPage(null, SCHEDULED_MATCH_ALL,from,PAGE_SIZE,pageNum, ESScheduledDTO.class,includesList);
    }

}
