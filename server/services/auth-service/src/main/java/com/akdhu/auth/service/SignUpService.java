package com.akdhu.auth.service;

import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.model.model.util.Result;


public interface SignUpService {
    Result signUp(ClientUserDTO clientU);
    long createUniqueId(String keyPrefix);
}
