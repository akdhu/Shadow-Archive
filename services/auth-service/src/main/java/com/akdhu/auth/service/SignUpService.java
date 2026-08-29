package com.akdhu.auth.service;

import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.util.Result;

import java.util.Map;


public interface SignUpService {
    Result signUp(ClientUserDTO clientU);
    long createUniqueId(String keyPrefix);
}
