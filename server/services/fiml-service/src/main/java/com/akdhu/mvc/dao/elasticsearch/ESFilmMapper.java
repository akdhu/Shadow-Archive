package com.akdhu.mvc.dao.elasticsearch;

import com.akdhu.mvc.model.es.ESFilmDTO;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface ESFilmMapper extends ElasticsearchRepository<ESFilmDTO,Long> {

}
