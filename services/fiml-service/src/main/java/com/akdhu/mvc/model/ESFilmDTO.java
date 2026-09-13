package com.akdhu.mvc.model;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Document(indexName = "film_list")
@Data
public class ESFilmDTO {
    @Id
    private Long id;

    @Field(type = FieldType.Text,name = "film_name")
    private String title;

    @Field(type = FieldType.Text,name = "original_title")
    private  String originalTitle;

    @Field(type = FieldType.Long,index = false,name = "db_id")
    private Long dbId;

    @Field(type = FieldType.Keyword,index = false,name = "cover_url")
    private String coverUrl;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Keyword)
    private String director;

    @Field(type = FieldType.Keyword)
    private List<String> actors;

    @Field(type = FieldType.Keyword)
    private List<String> genres;

    @Field(type = FieldType.Integer,name = "release_year")
    private Integer releaseYear;

    @Field(type = FieldType.Integer)
    private Integer duration;

    /** 评分（0-10） */
    @Field(type = FieldType.Double)
    private Double rating;

    /** 语言 */
    @Field(type = FieldType.Keyword,index = false)
    private String language;

    /** 地区 / 国家 */
    @Field(type = FieldType.Keyword)
    private String region;

}
