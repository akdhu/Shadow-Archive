package com.akdhu.mvc.service;

import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.PayDTO;
import com.akdhu.mvc.model.client.UserOrderDTO;

import java.util.HashMap;

public interface OrderService {

    Result<HashMap<String, Object>> placeAndOrder(UserOrderDTO orderDTO);

    Result<HashMap<String, Object>> pay(PayDTO clientDTO);

    String createOrderNum(long orOperation);
}
