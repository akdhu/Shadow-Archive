package com.akdhu.mvc.controller;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.MyOrderDTO;
import com.akdhu.mvc.service.GetOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;

@Slf4j
@RestController
public class HistoryOrderController {

    @Autowired
    private GetOrderService getOrder;

    @PostMapping("/unpaid")
    public ResponseEntity<HashMap<String, Object>> getUnpaid(@RequestBody MyOrderDTO clientDTO) {
        log.info("查询待支付订单:用户:{}", clientDTO.getUserId());

        if (BeanUtil.hasNullField(clientDTO,"nextCursor")) {
            log.error("参数不合法");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        Result<HashMap<String, Object>> result = getOrder.getOrder(clientDTO);
        if (!result.isSucceed()) {
            return ResponseEntity.status(result.getStatus()).body(result.getBackData());
        }
        return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
    }

    @PostMapping("/toBeUsed")
    public ResponseEntity<HashMap<String, Object>> getToBeUsed(@RequestBody MyOrderDTO clientDTO) {
        log.info("查询待使用订单:用户:{}", clientDTO.getUserId());

        if (BeanUtil.hasNullField(clientDTO,"nextCursor")) {
            log.error("非法参数");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        Result<HashMap<String, Object>> result = getOrder.getOrder(clientDTO);
        if (!result.isSucceed()) {
            return ResponseEntity.status(result.getStatus()).body(result.getBackData());
        }
        return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
    }

    @PostMapping("/history")
    public ResponseEntity<HashMap<String, Object>> getHistory(@RequestBody MyOrderDTO clientDTO) {
        log.info("查询历史订单:用户:{}", clientDTO.getUserId());

        if (BeanUtil.hasNullField(clientDTO,"status","nextCursor")) {
            log.error("非法参数");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        Result<HashMap<String, Object>> result = getOrder.getOrder(clientDTO);
        if (!result.isSucceed()) {
            return ResponseEntity.status(result.getStatus()).body(result.getBackData());
        }
        return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
    }
}
