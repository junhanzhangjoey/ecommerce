local inventoryKey = KEYS[1]
local reservationKey = KEYS[2]

local quantity = tonumber(ARGV[1])
local ttlSeconds = tonumber(ARGV[2])

-- 如果 reservation 还在，说明根本没 commit 成功，不需要回滚
if redis.call('EXISTS', reservationKey) == 1 then
    return 0
end

redis.call('HINCRBY', inventoryKey, 'reserved', quantity)
redis.call('SET', reservationKey, quantity, 'EX', ttlSeconds)

return 1