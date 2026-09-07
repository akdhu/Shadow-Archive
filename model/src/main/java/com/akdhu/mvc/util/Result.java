package com.akdhu.auth.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Data
@AllArgsConstructor
public class Result<T> {
    private HttpStatusCode status;
    private boolean isSucceed;
    private T backData;


    public static  Result ok(){
        return new Result(HttpStatus.OK,true,null);
    }
    public static  Result ok(HttpStatusCode status){
        return new Result(status,true,null);
    }
    public static <T> Result<T> ok(HttpStatusCode status,T backData){
        return new Result<>(status,true,backData);
    }
    public static <T> Result<T> ok(T backData){
        return new Result<>(HttpStatus.OK,true,backData);
    }

    public static Result fail(HttpStatusCode status){
        return new Result(status,false,null);
    }

    public static <T> Result<T> fail(HttpStatusCode status,T backData){
        return new Result<>(status,false,backData);
    }

}
