package com.akdhu.mvc.exception;

import lombok.Data;
import org.springframework.http.HttpStatus;


public class BusinessException extends RuntimeException{
    private final HttpStatus statusCode;
    private final String msg;
    private final Integer BusinessCode;

    public BusinessException(HttpStatus statusCode, String msg, Integer businessCode) {
        super(msg);
        this.msg = msg;
        this.statusCode = statusCode;
        BusinessCode = businessCode;
    }

    public BusinessException(String msg, Integer businessCode) {
        super(msg);
        this.msg = msg;
        BusinessCode = businessCode;
        statusCode = HttpStatus.BAD_REQUEST;
    }

    public HttpStatus getStatusCode() {
        return statusCode;
    }

    public String getMsg() {
        return msg;
    }

    public Integer getBusinessCode() {
        return BusinessCode;
    }
}
