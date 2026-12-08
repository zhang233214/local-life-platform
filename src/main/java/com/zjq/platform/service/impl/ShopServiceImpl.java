package com.zjq.platform.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.zjq.platform.dto.Result;
import com.zjq.platform.entity.Shop;
import com.zjq.platform.mapper.ShopMapper;
import com.zjq.platform.service.IShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zjq.platform.utils.CacheClient;
import com.zjq.platform.utils.RedisData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.zjq.platform.utils.RedisConstants.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);
    @Autowired
    private CacheClient cacheClient;


    /**
     * 根据id查询店铺
     *
     * @param id
     * @return
     */
    @Override
    public Result queryShopById(Long id) {
        //处理缓存穿透
//        Shop shop = queryWithPassThrough(id);
//        if (shop == null) return Result.fail("店铺不存在");

        //处理缓存击穿，互斥锁
//        Shop shop = queryWithMutex(id);
//        if (shop == null) return Result.fail("店铺不存在");


        //处理缓存击穿，逻辑过期方法
//        Shop shop = queryWithLogicExpire(id);
//        if (shop == null) return Result.fail("店铺不存在");

        //处理缓存穿透
        Shop shop = cacheClient
                .queryWithPassThrough(CACHE_SHOP_KEY,id,Shop.class,this::getById,CACHE_SHOP_TTL,TimeUnit.MINUTES);
        if (shop == null) return Result.fail("店铺不存在");

//        //互斥锁解决缓存击穿
//        Shop shop = cacheClient.queryWithMutex(id);
//
//        //逻辑过期解决缓存击穿
//        Shop shop = cacheClient
//                .queryWithLogicalExpire(CACHE_SHOP_KEY,id,Shop.class,this::getById,CACHE_SHOP_TTL,TimeUnit.MINUTES);
//

        //返回
        return Result.ok(shop);
    }

//
//    /**
//     * 缓存击穿，逻辑过期方法
//     * @param id
//     * @return
//     */
//    public Shop queryWithLogicExpire(Long id) {
//        String key = CACHE_SHOP_KEY + id;
//        //1 从redis查询商铺缓存
//        String shopJson = stringRedisTemplate.opsForValue().get(key);
//        //2 判断shopJson是否存在
//        if (StrUtil.isBlank(shopJson)) {
//            //3 不存在，返回
//            return null;
//        }
//        //4 命中，需要反序列化json为Shop对象
//        RedisData redisData = JSONUtil.toBean(shopJson, RedisData.class);
//        Shop shop = JSONUtil.toBean((JSONObject) redisData.getData(), Shop.class);
//        LocalDateTime expireTime = redisData.getExpireTime();
//        //5 判断是否过期
//        if (expireTime.isAfter(LocalDateTime.now())) {
//            //未过期，返回shop
//            return shop;
//        }
//        //6 过期，需要缓存重建
//        //6.1 获取互斥锁
//        String lockKey = LOCK_SHOP_KEY + id;
//        boolean isLocked = this.tryGetLock(lockKey);
//        //6.2 判断是否成功
//        if (isLocked) {
//            //判断是否过期
//            if (expireTime.isAfter(LocalDateTime.now())) {
//                //未过期，返回shop
//                return shop;
//            }
//            //6.3 成功，开启独立线程，重建缓存
//            CACHE_REBUILD_EXECUTOR.submit(() -> {
//                try {
//                    //重建缓存
//                    this.saveShop2Redis(id, 20L);
//                } catch (Exception e) {
//                    throw new RuntimeException(e);
//                } finally {
//                    //释放锁
//                    this.releaseLock(lockKey);
//                }
//            });
//        }
//        //6.4 返回过期的shop
//        return shop;
//    }
//
//    /**
//     * 缓存击穿，互斥锁
//     *
//     * @param id
//     * @return
//     */
//    public Shop queryWithMutex(Long id) {
//        String key = CACHE_SHOP_KEY + id;
//        //1 从redis查询商铺缓存
//        String shopJson = stringRedisTemplate.opsForValue().get(key);
//        //2 判断shopJson是否存在
//        //isnotBlank是判断shopJson是否不为空且不为null
//        if (StrUtil.isNotBlank(shopJson)) {
//            //3 存在，返回
//            Shop shop = JSONUtil.toBean(shopJson, Shop.class);
//            return shop;
//        }
//        //我们redis中有空的数据就会走到这，然后在排除null，就只剩下了空字符串
//        if (shopJson != null) {
//            return null;
//        }
//        //4 实现缓存重建
//        String lockKey = LOCK_SHOP_KEY + id;
//        Shop shop = null;
//        try {
//            //4.1 获取互斥锁
//            boolean isLocked = tryGetLock(lockKey);
//            //4.2 判断是否获取成功
//            if (!isLocked) {
//                //4.3 失败，休眠并重试
//                Thread.sleep(100);
//                //递归重试
//                return queryWithMutex(id);
//            }
//            //4.4 成功，根据id查询数据库
//            shop = getById(id);
//            //模拟重建的延时
//            Thread.sleep(200);
//            //5 数据库不存在，返回错误信息
//            if (shop == null) {
//                //数据库中不存在时，redis中存入空值，防止缓存穿透
//                stringRedisTemplate.opsForValue().set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
//                return null;
//            }
//            //6 数据库存在，写入redis
//            stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop), CACHE_SHOP_TTL, TimeUnit.MINUTES);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        } finally {
//            //7 释放锁
//            releaseLock(lockKey);
//        }
//        //8 返回结果
//        return shop;
//    }
//
//
//    /**
//     * 缓存穿透
//     *
//     * @param id
//     * @return
//     */
//    public Shop queryWithPassThrough(Long id) {
//        String key = CACHE_SHOP_KEY + id;
//        //1 从redis查询商铺缓存
//        String shopJson = stringRedisTemplate.opsForValue().get(key);
//        //2 判断shopJson是否存在
//        //isnotBlank是判断shopJson是否不为空且不为null
//        if (StrUtil.isNotBlank(shopJson)) {
//            //3 redis存在，返回
//            Shop shop = JSONUtil.toBean(shopJson, Shop.class);
//            return shop;
//        }
//        //我们redis中有空的数据或者null就会走到这，然后在排除null，就只剩下了空字符串,是空字符串就返回null
//        if (shopJson != null) {
//            return null;
//        }
//        //4 redis不存在，根据id查询数据库
//        Shop shop = getById(id);
//        //5 数据库不存在，返回错误信息
//        if (shop == null) {
//            //数据库不存在时,redis存入空值,解决缓存穿透
//            stringRedisTemplate.opsForValue().set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
//            return null;
//        }
//        //6 数据库存在，写入redis
//        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop), CACHE_SHOP_TTL, TimeUnit.MINUTES);
//        //7 返回结果
//        return shop;
//    }
//
//    /**
//     * 将店铺信息保存到redis中，并设置逻辑过期时间
//     *
//     * @param id
//     * @param expireSeconds
//     */
//    public void saveShop2Redis(long id, long expireSeconds) {
//        //1 查询店铺数据
//        Shop shop = getById(id);
//        try {
//            Thread.sleep(200);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
//        //2 封装逻辑过期时间
//        RedisData redisData = new RedisData();
//        redisData.setData(shop);
//        //设置逻辑过期时间
//        redisData.setExpireTime(LocalDateTime.now().plusSeconds(expireSeconds));
//        //3 写入redis
//        stringRedisTemplate.opsForValue().set(CACHE_SHOP_KEY + id, JSONUtil.toJsonStr(redisData));
//    }

//
//    /**
//     * 尝试获取锁
//     *
//     * @param key
//     * @return
//     */
//    private boolean tryGetLock(String key) {
//        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
//        return BooleanUtil.isTrue(flag);
//    }
//
//
//    /**
//     * 释放锁
//     *
//     * @param key
//     * @return
//     */
//    private void releaseLock(String key) {
//        stringRedisTemplate.delete(key);
//    }


    /**
     * 更新店铺信息
     *
     * @param shop
     * @return
     */
    @Override
    @Transactional
    public Result update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("店铺id不能为空");
        }
        //1 更新数据库
        updateById(shop);
        //2 删除缓存
        stringRedisTemplate.delete(CACHE_SHOP_KEY + id);
        return Result.ok();
    }


}
