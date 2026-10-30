--[[
返回值状态：
0 -> 没有余座了/抢购的座位大于余座
-1 -> 座位已被锁定
 ]]

-- 余座key{order:remain:seats+sessionId}
local remain_seat_key =  KEYS[1];

-- 余座状态key{order:remain:status+sessionId}
local remain_status_key = KEYS[2]

-- 余座状态 HashKey {A1,A2}
local remain_hash_key = cjson.decode(ARGV[1])
local need_count = #remain_hash_key


-- 判断场次剩余的座位
local remain = tonumber(redis.call("GET", remain_seat_key) or 0)
if remain <= 0 then
-- 没有余座了
return remain;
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

-- 将全部座位状态置为1预占座
for i = 1, need_count do
redis.call("HSET",remain_status_key,remain_hash_key[i],"1")
end
-- 扣减余座
redis.call("DECRBY",remain_seat_key,need_count);
return 1;
