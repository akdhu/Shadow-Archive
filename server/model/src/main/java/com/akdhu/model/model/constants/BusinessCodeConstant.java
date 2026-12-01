package com.akdhu.model.model.constants;

public class BusinessCodeConstant {
    public static final int PARAM_ERR = 40001;// 参数错误

    public static final int HAS_NO_HEADER = 40101; // 无法获取指定请求头

    public static final int SIGN_VERIFY_ERR = 40102; // 签名密钥验证错误

    public static final int TOKEN_VERIFY_ERR = 40103; // token验证错误

    public static final int REQUEST_DATA_FORMAT_ERR = 40104; // 请求数据格式错误

    public static final int TOKEN_OUT_OF_TIME_ERR = 40104; // token过期

    public static final int USER_UNAUTHENTICATED = 40105; // 请求用户权限不足

    public static final int REPEATED_REQUEST = 40901; // 重复请求

    public static final int PREEM_FAIL = 40902; // 预占座失败
}
