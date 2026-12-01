package com.akdhu.mvc.constant;

public class Constants {
    /*
    * 订单实现静态变量
    * */
    public static final String ORDER_IDEM_KEY = "order:idem:";

    public static final String ORDER_DB_IDEM_KEY = "order:idem:db:";

    public static final String REMAIN_SEATS_KEY = "order:remain:seats:"; // 座位总数

    public static final String REMAIN_STATUS_KEY = "order:remain:status:"; // 余座状态

    public static final String ORDER_QUEUE_KEY = "order:queue:";

    public static final String ORDER_GROUP = "order-group";

    public static final String CONSUMER_NAME = "order-consumer";

    public static final String CONSUMER_CONVERT_NAME = "order-convert-consumer";

    public static final String GET_ORDER = "order:get:";

    public static final String RESOLVE_PREHEAT_LOCK  = "order:preheat:lock:"; // 预热兜底分布式锁

    public static final String SESSION_INFO = "order:session:status:"; // 预热场次信息

    public static final String ORDER_STATUS_KEY = "order:status"; // 订单ZADD Key

    /*
    * 归档实现静态变量
    * */
    public static final String ARCHIVE_LOCK = "archive:lock:";

}
