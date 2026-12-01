--座位状态key{order:remain:status:}
local seat_key_prefix = KEYS[1]

--座位总数 order:remain:seats
local total_seat_prefix = KEYS[2]

--ZSET中的超时订单 key order:status
local pass_order_key = KEYS[3]

-- 场次和对应的座位{1:{"A1","B1"},2:{"C2"}}
local seat_group = cjson.decode(ARGV[1])

--订单号["xxxxx","xxxxx"]
local order_num = cjson.decode(ARGV[2])

local release_count = 0
for schedule_id, seats in pairs(seat_group) do
    local seat_num = #seats
    if seat_num > 0 then
        --释放座位
        local del_num = redis.call("HDEL", seat_key_prefix + schedule_id, unpack(seats))
        if del_num > 0 then
            --释放座位总数
            if redis.call("EXISTS", total_seat_prefix + schedule_id) == 1 then
                redis.call("INCRBY", total_seat_prefix+schedule_id,del_num)
            end
            release_count = release_count+del_num
        end
    end
end

--移除订单
redis.call("ZREM",pass_order_key,unpack(order_num))

return release_count;