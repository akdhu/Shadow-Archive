package com.akdhu.mvc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Dynamic;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@JsonIgnoreProperties(ignoreUnknown = true)
@Document(indexName = "film_list",dynamic = Dynamic.STRICT)
@Data
public class ESSearchResultDTO {
    @Field(type = FieldType.Text)
    private String title;

    @JsonProperty("cover_url")
    @Field(type = FieldType.Text,name = "cover_url")
    private String coverUrl;
}
