package com.akdhu.mvc.util;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import static com.akdhu.mvc.service.movielist.search.getfilm.impl.FilmListServiceImpl.BEGIN_TIMESTAMP;

public class ESUniIdUtil {
    public static Long createUniESId(){
        LocalDateTime now = LocalDateTime.now();
        long epoch = now.toEpochSecond(ZoneOffset.UTC);
        now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"));

        return epoch - BEGIN_TIMESTAMP;
    }
}
