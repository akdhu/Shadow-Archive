package com.akdhu.mvc.serialization;

import com.akdhu.mvc.model.db.session.SeatMapDTO;
import com.baomidou.mybatisplus.extension.handlers.AbstractJsonTypeHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.reflect.Field;
import java.util.List;

public class DBSeatLayoutSerialize extends AbstractJsonTypeHandler<List<SeatMapDTO>> {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    public DBSeatLayoutSerialize() {
        super(List.class);
    }

    public DBSeatLayoutSerialize(Class<?> type) {
        super(type);
    }

    public DBSeatLayoutSerialize(Class<?> type, Field field) {
        super(type, field);
    }

    @Override
    public List<SeatMapDTO> parse(String json) {
        try {

            return JSON_MAPPER.readValue(json, new TypeReference<List<SeatMapDTO>>() {});
        } catch (JsonProcessingException e) {
            log.error("seatMapDTO反序列化失败");
            throw new RuntimeException(e);
        }
    }

    @Override
    public String toJson(List<SeatMapDTO> obj) {
        try {
            return JSON_MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("DBSeatLayoutSerialize序列化失败");
            throw new RuntimeException(e);
        }
    }
}
