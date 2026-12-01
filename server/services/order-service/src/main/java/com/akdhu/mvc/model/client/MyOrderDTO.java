package com.akdhu.mvc.model.client;

import lombok.Data;

@Data
public class MyOrderDTO {
    private Long userId;
    private Integer status;
    private Long nextCursor;
}
