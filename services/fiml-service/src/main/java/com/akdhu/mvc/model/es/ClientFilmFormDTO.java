package com.akdhu.mvc.model.es;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
public class ClientFilmFormDTO {

    private MultipartFile coverFile;
    private String title;
    private String originalTitle;
    private Integer ticketCount;
    private String description;
    private String director;
    private List<String> actors;
    private List<String> genres;
    private Integer releaseYear;
    private Integer duration;
    private String language;
    private String region;

}
