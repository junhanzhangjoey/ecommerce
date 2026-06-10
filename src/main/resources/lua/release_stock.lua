local inventoryKey = KEYS[1]
local reservationKey = KEYS[2]
local fallbackQuantity = tonumber(ARGV[1])

if redis.call('EXISTS', reservationKey) == 0 then
    -- reservation key TTL expired: use fallback quantity from DB order item
    redis.call('HINCRBY', inventoryKey, 'available', fallbackQuantity)
    redis.call('HINCRBY', inventoryKey, 'reserved', -fallbackQuantity)
    return 2
end

local quantity = tonumber(redis.call('GET', reservationKey))

redis.call('HINCRBY', inventoryKey, 'available', quantity)
redis.call('HINCRBY', inventoryKey, 'reserved', -quantity)
redis.call('DEL', reservationKey)

return 1