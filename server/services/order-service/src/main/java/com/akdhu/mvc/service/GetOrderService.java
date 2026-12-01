package com.akdhu.mvc.service;

import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.model.client.MyOrderDTO;

import java.util.HashMap;

public interface GetOrderService {
    Result<HashMap<String, Object>> getOrder(MyOrderDTO clientDTO);
}
