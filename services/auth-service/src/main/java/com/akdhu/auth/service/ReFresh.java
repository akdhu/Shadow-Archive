package com.akdhu.auth.service;

import com.akdhu.model.model.util.Result;

import java.util.Map;

public interface ReFresh {
    Result<Map<String, String>> freshToken(Map<String, String> header, Map<String, Object> requestBody);
}
