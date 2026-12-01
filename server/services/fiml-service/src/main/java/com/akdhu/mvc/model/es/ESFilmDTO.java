package com.akdhu.mvc.model.es;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Dynamic;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Document(indexName = "film_list",dynamic = Dynamic.STRICT)
@Data
public class ESFilmDTO {


    @Id
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Field(type = FieldType.Text)
    private String title;

    @JsonProperty("original_title")
    @Field(type = FieldType.Text,name = "original_title")
    private  String originalTitle;

    @JsonProperty("cover_url")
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

    @JsonProperty("release_year")
    @Field(type = FieldType.Integer,name = "release_year")
    private Integer releaseYear;

    @Field(type = FieldType.Integer)
    private Integer duration;

    /** 评分（0-10） */
    @Field(type = FieldType.Double)
    private Double rating;

    @JsonProperty("rate_count")
    @Field(type = FieldType.Long,name = "rate_count")
    private Long rateCount;

    @JsonProperty("ticket_count")
    @Field(type = FieldType.Integer,name = "ticket_count")
    private Integer ticketCount;

    /** 语言 */
    @Field(type = FieldType.Keyword,index = false)
    private String language;

    /** 地区 / 国家 */
    @Field(type = FieldType.Keyword)
    private String region;

}
