package com.akdhu.auth.service;

import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.model.model.util.Result;

public interface LoginService {
    Result login(ClientUserDTO clientU);

    Result<String> logOut(String auth);
}
