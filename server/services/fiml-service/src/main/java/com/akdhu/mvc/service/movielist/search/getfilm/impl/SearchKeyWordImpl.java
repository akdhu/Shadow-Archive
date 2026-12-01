package com.akdhu.mvc.service.movielist.search.getfilm.impl;
import com.akdhu.mvc.model.es.ESScheduledDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.model.es.ESSuggestionDTO;
import com.akdhu.mvc.service.movielist.search.getfilm.SearchKeyWord;
import com.akdhu.mvc.service.movielist.search.paging.impl.ESSearchPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import java.util.List;
import static com.akdhu.mvc.constannts.Constant.*;


@Service
public class SearchKeyWordImpl extends ESSearchPaging implements SearchKeyWord {




    @Override
    public List<ESSuggestionDTO> suggestionTitle(String keyWord){
        return super.searchWithOutPage(keyWord, ESSuggestionDTO.class,"title");
    }

    @Override
    public Page<ESSearchResultDTO> searchResult(String keyWord, int page){
        int pageNum = page - 1;
        int from = pageNum * PAGE_SIZE;
        return super.doSearchWithPage(keyWord,SEARCH_RESULT_PREFIX,from,PAGE_SIZE,pageNum, ESSearchResultDTO.class,"id","title","cover_url");
    }

    @Override
    public Page<ESScheduledDTO> ScheduleSearch(String keyWord, int page) {
        int pageNum = page - 1;
        int from = pageNum * PAGE_SIZE;
        String[] includesList = {"id","title","cover_url","region","release_year","duration","genres"};
        return super.doSearchWithPage(keyWord, SCHEDULED_SEARCH_RESULT_PREFIX,from,PAGE_SIZE,pageNum, ESScheduledDTO.class,includesList);
    }


}