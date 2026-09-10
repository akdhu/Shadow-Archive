package com.akdhu.mvc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

@SpringBootApplication
@EnableElasticsearchRepositories("com.akdhu.mvc.dao.elasticsearch")
public class FilmServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FilmServiceApplication.class);
    }
}
