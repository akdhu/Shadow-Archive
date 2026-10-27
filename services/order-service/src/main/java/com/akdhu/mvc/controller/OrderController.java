package com.akdhu.mvc.controller;

import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class OrderController {

    @Autowired
    OrderService orderService;

    @PostMapping("/pay")
    public void order(@RequestBody UserOrderDTO orderDTO){
        log.info("下单请求进来了 ->{}",orderDTO.toString());
        orderService.placeAndOrder(orderDTO);
    }
}
