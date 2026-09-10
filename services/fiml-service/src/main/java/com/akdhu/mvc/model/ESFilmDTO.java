package com.akdhu.mvc.model;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@JsonIgnoreProperties(ignoreUnknown = true)
@Document(indexName = "film_list")
@Data
public class ESFilmDTO {
    @Id
    private Long id;
    @Field(type = FieldType.Text,name = "film_name")
    private String filmName;
    @Field(type = FieldType.Long,index = false,name = "db_id")
    private Long dbId;
    @Field(type = FieldType.Keyword,index = false,name = "cover_url")
    private String coverUrl;
}
