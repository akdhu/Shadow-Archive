package com.akdhu.mvc.model;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ClientFilmFormDTO {

    private MultipartFile coverFile;
    private String title;
    private Integer ticketCount;
    private String description;
}
