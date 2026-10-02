package com.akdhu.mvc.service.search.getfilm;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.model.es.ESSuggestionDTO;
import com.akdhu.mvc.service.search.paging.ESSearchPaging;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import java.util.List;
import static com.akdhu.mvc.constannts.Constant.*;


@Service
public class SearchKeyWordImp extends ESSearchPaging implements SearchKeyWord {




    @Override
    public List<ESSuggestionDTO> suggestionTitle(String keyWord) throws JsonProcessingException {
        return super.searchWithOutPage(keyWord, ESSuggestionDTO.class,"title");
    }

    @Override
    public Page<ESSearchResultDTO> searchResult(String keyWord, int page) throws JsonProcessingException {
        int pageNum = page - 1;
        int from = pageNum * PAGE_SIZE;
        return super.doSearchWithPage(keyWord,SEARCH_RESULT_PREFIX,from,PAGE_SIZE,pageNum, ESSearchResultDTO.class,"id","title","cover_url");
    }


}