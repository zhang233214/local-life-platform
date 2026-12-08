 -- 1.参数列表
 -- 1.1 优惠卷id
 local voucherId = ARGV[1]
 -- 1.2 用户id
 local userId = ARGV[2]
 -- 1.3 订单id
 local orderId = ARGV[3]

 --2.数据key
 --2.1 库存key
 local stockKey = 'seckill:stock:' .. voucherId
 --2.2 订单key
 local orderKey = 'seckill:order:' .. voucherId

 --3.逻辑处理
 --3.1 库存是否充足
 if (tonumber(redis.call('get', stockKey)) <= 0) then
	 -- 库存不足，返回1
    return 1
end
 --3.2 订单是否已存在
 if (redis.call('sismember', orderKey, userId) == 1) then
	 -- 订单已存在，返回2
    return 2
end
 --3.3 扣减库存
 redis.call('incrby', stockKey, -1)
 --3.4 订单添加成功
 redis.call('sadd', orderKey, userId)
 --3.5 发送消息到阻塞队列
 redis.call('xadd', 'stream.orders', '*', 'userId', userId, 'voucherId', voucherId, 'id', orderId)
 --3.6 返回0表示成功
 return 0

