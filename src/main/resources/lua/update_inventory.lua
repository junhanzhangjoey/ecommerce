local inventoryKey = KEYS[1]
local newStock = tonumber(ARGV[1])

-- read current reserved so we don't overwrite it
local reserved = tonumber(redis.call('HGET', inventoryKey, 'reserved')) or 0
local newAvailable = newStock - reserved
if newAvailable < 0 then
    newAvailable = 0
end

redis.call('HSET', inventoryKey, 'available', newAvailable)
return newAvailable
