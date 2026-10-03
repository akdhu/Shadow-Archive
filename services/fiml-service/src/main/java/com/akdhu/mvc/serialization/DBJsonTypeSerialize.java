package com.akdhu.mvc.serialization;

import com.baomidou.mybatisplus.extension.handlers.AbstractJsonTypeHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.List;

@Slf4j
public class DBJsonTypeSerialize extends AbstractJsonTypeHandler<List<String>> {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    public DBJsonTypeSerialize() {
        super(List.class);
    }

    public DBJsonTypeSerialize(Class<?> type) {
        super(type);
    }

    public DBJsonTypeSerialize(Class<?> type, Field field) {
        super(type, field);
    }

    @Override
    public List<String> parse(String json) {

        try {
            return JSON_MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            log.error("数据库json字段反序列化失败");
            throw new RuntimeException(e);
        }

    }

    @Override
    public String toJson(List<String> obj) {
        try {
            return JSON_MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("Database json序列化失败");
            throw new RuntimeException(e);
        }
    }
}
