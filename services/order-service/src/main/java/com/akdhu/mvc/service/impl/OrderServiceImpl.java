package com.akdhu.mvc.service.impl;

import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.OrderService;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Service;

@Service
public class OrderServiceImpl implements OrderService {
    @Override
    public void placeAndOrder(UserOrderDTO orderDTO) {

    }
}
