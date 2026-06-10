local inventoryKey = KEYS[1]
local reservationKey = KEYS[2]

if redis.call('EXISTS', reservationKey) == 0 then
    return -2
end

local quantity = tonumber(redis.call('GET', reservationKey))

redis.call('HINCRBY', inventoryKey, 'reserved', -quantity)
redis.call('DEL', reservationKey)

return 1