local inventoryKey = KEYS[1]
local reservationKey = KEYS[2]

local quantity = tonumber(ARGV[1])
local ttlSeconds = tonumber(ARGV[2])

-- 幂等：同一个订单同一个商品不能重复预占
if redis.call('EXISTS', reservationKey) == 1 then
    return -3
end

local available = tonumber(redis.call('HGET', inventoryKey, 'available'))
if not available then
    return -2
end

if available < quantity then
    return -1
end

redis.call('HINCRBY', inventoryKey, 'available', -quantity)
redis.call('HINCRBY', inventoryKey, 'reserved', quantity)
redis.call('SET', reservationKey, quantity, 'EX', ttlSeconds)

return available - quantity