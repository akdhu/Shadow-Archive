package com.akdhu.mvc.exception.handle;

import com.akdhu.mvc.exception.BusinessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<HashMap<String, Object>> handleBusiness(BusinessException e){
        HashMap<String, Object> resultMap = new HashMap<>();
        resultMap.put("businessCode",e.getBusinessCode());
        resultMap.put("msg",e.getMsg());
        return ResponseEntity.status(e.getStatusCode()).body(resultMap);
    }
}
