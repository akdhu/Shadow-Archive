package com.akdhu.mvc.serialize;

import com.baomidou.mybatisplus.extension.handlers.AbstractJsonTypeHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.reflect.Field;
import java.util.List;

public class DBJsonTypeHandler extends AbstractJsonTypeHandler<List<String>> {
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    public DBJsonTypeHandler(){
        super(Object.class);
    }

    public DBJsonTypeHandler(Class<?> type) {
        super(type);
    }

    public DBJsonTypeHandler(Class<?> type, Field field) {
        super(type, field);
    }

    @Override
    public List<String> parse(String json) {
        try {
            return JSON_MAPPER.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (JsonProcessingException e) {
            log.error("List<String>类型数据反序列化失败\n{}", e.getCause());
            throw new RuntimeException(e);
        }
    }

    @Override
    public String toJson(List<String> obj) {
        try {
            return JSON_MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("List<String>类型数据序列化失败\n{}", e.getCause());
            throw new RuntimeException(e);
        }
    }
}
