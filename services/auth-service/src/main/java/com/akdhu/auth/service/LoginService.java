package com.akdhu.auth.service;

import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.mvc.util.Result;

public interface LoginService {
    Result login(ClientUserDTO clientU);
}
