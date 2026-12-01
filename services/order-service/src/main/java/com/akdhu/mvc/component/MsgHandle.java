package com.akdhu.mvc.component;

import org.springframework.data.redis.connection.stream.MapRecord;

public interface MsgHandle {
    void handle(MapRecord<String,Object,Object> record);
}
