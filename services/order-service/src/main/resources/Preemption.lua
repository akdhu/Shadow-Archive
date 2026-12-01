--[[
返回值状态：
1 -> 抢购成功
0 -> 没有余座了/抢购的座位大于余座
-1 -> 座位已被锁定
-2  -> 场次不在售卖中（已下架/已售罄/已开场/已结束）
-3  -> 停止售票
-4  -> 排场信息未初始化
-5 -> 无法找到余座key
-6 -> 无法找座位状态key
 ]]

-- 余座key{order:remain:seats+sessionId}
local remain_seat_key =  KEYS[1];

-- 余座状态key{order:remain:status+sessionId}
local remain_status_key = KEYS[2]

-- 场次状态信息key{order:session:status+sessionId}
local session_status_key =KEYS[3]

--ZADD订单状态队列Key{order:status}
local order_status_key = KEYS[4]


-- 余座状态 HashKey {A1,A2}
local remain_hash_key = cjson.decode(ARGV[1])
local need_count = #remain_hash_key

-- 时间线
local now = tonumber(ARGV[2])
--订单号
local order_num = ARGV[3]

--订单过期时间
local order_pass_time = tonumber(ARGV[4])


--判断key状态
if redis.call("EXISTS", remain_status_key) == 0 then
    return -6
end

if redis.call("EXISTS", remain_seat_key) == 0 then
    return -5
end
if redis.call("EXISTS", session_status_key) == 0 then
    return -4
end


-- 判断场次状态
local schedule_status = redis.call("HGET", session_status_key, "status")
local sale_start = tonumber(redis.call("HGET", session_status_key, "saleStartTime") or 0)
local sale_end = tonumber(redis.call("HGET", session_status_key, "saleEndTime") or 0)

if not schedule_status then
    return -4 -- 场次未预热
end
if sale_start > 0 and now < sale_start then
    return -2 --未售卖
end
if sale_end > 0 and now > sale_end then
    redis.call("DEL",session_status_key)
    return -3 -- 停止售票
end

-- 判断场次剩余的座位
local remain = tonumber(redis.call("GET", remain_seat_key) or 0)
if remain <= 0 then
-- 没有余座了
return 0;
end

-- 判断购票数量是否大于余票
if need_count > remain then
    return 0
end

-- 判断座位状态，座位状态是懒加载的如果如果查出了数据说明这个座位已经被人占了
local status = redis.call("HMGET", remain_status_key, unpack(remain_hash_key))
for i = 1, need_count do
    if status[i] ~= false then
        return -1;
    end
end

-- 将全部座位状态置为2预占座
for i = 1, need_count do
redis.call("HSET",remain_status_key,remain_hash_key[i],"2")
end
-- 扣减余座
redis.call("DECRBY",remain_seat_key,need_count);

--将订单号加入待支付队列中
redis.call("ZADD", order_status_key,order_pass_time, order_num)
return 1;
