package com.akdhu.mvc.controller;

import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.PayDTO;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.OrderService;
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
public class OrderController {

    @Autowired
    OrderService orderService;

    @PostMapping("/buy")
    public ResponseEntity<HashMap<String, Object>> order(@RequestBody UserOrderDTO orderDTO){
        log.info("下单请求进来了 ->{}",orderDTO.toString());
        Result<HashMap<String, Object>> result = orderService.placeAndOrder(orderDTO);
        if (!result.isSucceed()) {
            return ResponseEntity.status(result.getStatus()).body(result.getBackData());
        }
        return ResponseEntity.status(HttpStatus.OK).body(result.getBackData());
    }

    @PostMapping("/pay")
    public ResponseEntity<HashMap<String, Object>> pay(@RequestBody PayDTO clientDTO){
        log.info("支付请求 ->{}",clientDTO);
        Result<HashMap<String, Object>> payResult = orderService.pay(clientDTO);
        if (!payResult.isSucceed()) {
            return ResponseEntity.status(payResult.getStatus()).body(payResult.getBackData());
        }
        return ResponseEntity.status(HttpStatus.OK).build();
    }
}
