package com.akdhu.mvc.service;

import com.akdhu.mvc.model.client.UserOrderDTO;

public interface OrderService {

    void placeAndOrder(UserOrderDTO orderDTO);
}
