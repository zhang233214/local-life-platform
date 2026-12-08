# 本地生活服务平台

到店消费点评平台的后端服务，重点实践高并发场景下的**优惠券秒杀链路**与 **Redis 缓存方案**。

## 技术栈

Spring Boot 2.3 / MyBatis-Plus / MySQL / Redis / Redisson / Lua

## 核心实现

### 1. 秒杀超卖：Lua 原子扣减

高并发下「查库存 → 扣库存」两次交互不是原子的，库存会被扣成负数。

改为把「库存校验 → 用户去重 → 扣减库存 → 投递消息」写进一段 Lua 脚本，交给 Redis 执行。Redis 单线程执行脚本期间不会插入其他命令，这四步天然原子，不需要分布式事务。

```lua
if tonumber(redis.call('get', stockKey)) <= 0 then return 1 end
if redis.call('sismember', orderKey, userId) == 1 then return 2 end
redis.call('incrby', stockKey, -1)
redis.call('sadd', orderKey, userId)
redis.call('xadd', 'stream.orders', '*', 'userId', userId, 'voucherId', voucherId, 'id', orderId)
```

### 2. 异步下单：Redis Stream

同步链路在请求内要完成查库存、扣库存、写订单三次数据库交互，耗时随并发上升。

Lua 预扣成功后把订单写入 Redis Stream 即返回订单号，由独立消费者线程异步落库，把数据库操作从请求链路中剥离。

### 3. 消息可靠性

消费者宕机或处理异常会导致订单丢失。处理方式：

- 使用消费者组（`g1` / `c1`）消费，**手动 ACK**
- 异常时轮询 pending-list（`ReadOffset.from("0")`）重试未确认消息
- 消费端逻辑保持幂等，重复消费由 DB 层校验拦截

### 4. 一人一单

三层保障：

| 层级 | 手段 | 作用 |
|---|---|---|
| Redis | Set 记录已下单用户（Lua 内 `sismember`） | 前置拦截，请求不进 DB |
| MySQL | `count(voucher_id, user_id)` | 二次校验，兜住重复投递 |
| Redisson | `order:{userId}` 分布式锁 | 多消费者并发时的幂等兜底 |

### 5. 缓存穿透

店铺详情接口对不存在的 id 会直接回源数据库。用空值缓存（短 TTL）拦截，避免无效请求持续打到 DB。

另外实现了互斥锁与逻辑过期两套缓存击穿方案（`CacheClient`），用于对比阻塞等待与数据一致性的取舍。

## 运行

```bash
# 1. 导入数据库（schema.sql 内含 CREATE DATABASE / USE，直接整文件执行即可）
mysql -uroot -p < src/main/resources/db/schema.sql

# 2. 配置本地连接信息
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
# 编辑 application-local.yaml 填入 MySQL / Redis 密码

# 3. 启动
mvn spring-boot:run
```

服务端口 `8081`。`application-local.yaml` 已在 `.gitignore` 中，不会被提交。

## 目录结构

```
com.zjq.platform
├── config/        Web、MyBatis-Plus、Redisson 配置
├── controller/    接口层
├── service/impl/  业务实现（秒杀链路在 VoucherOrderServiceImpl）
├── utils/         CacheClient、RedisIdWorker、拦截器、自定义锁
└── entity/ dto/   POJO
```
