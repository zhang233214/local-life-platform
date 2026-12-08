-- 删除锁
--获取锁中的线程标识 get key
local id = redis.call('get', key)
--比较当前的线程标识与锁中的标识是否一致
if id == threadId then
	-- 释放锁
	return redis.call('del',key)
end
return 0
