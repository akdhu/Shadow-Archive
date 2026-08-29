package com.akdhu.auth.authtoken;

import java.util.Map;

public interface Token {
    String getToken(Map<String,?> payloads, String signKey);
    String getToken(String signKey);
}
