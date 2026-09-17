package com.akdhu.mvc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Dynamic;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@Document(indexName = "film_list",dynamic = Dynamic.STRICT)
public class ESSuggestionDTO {
    @Field(type = FieldType.Text)
    private String title;

    @JsonProperty("original_title")
    @Field(type = FieldType.Text,name = "original_title")
    private  String originalTitle;
}
