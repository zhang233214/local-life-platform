package com.zjq.platform.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.zjq.platform.dto.Result;
import com.zjq.platform.entity.ShopType;
import com.zjq.platform.mapper.ShopTypeMapper;
import com.zjq.platform.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.zjq.platform.utils.RedisConstants.CACHE_SHOP_TYPE_KEY;
import static com.zjq.platform.utils.RedisConstants.CACHE_SHOP_TYPE_TTL;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result queryList() {
        //先从Redis中查（整表缓存）
        List<String> shopTypes =
                stringRedisTemplate.opsForList().range(CACHE_SHOP_TYPE_KEY, 0, -1);
        //如果不为空（查询到了），则转为ShopType类型直接返回
        if (CollUtil.isNotEmpty(shopTypes)) {
            List<ShopType> typelist = new ArrayList<>();
            for (String types : shopTypes) {
                ShopType shopType = JSONUtil.toBean(types, ShopType.class);
                typelist.add(shopType);
            }
            return Result.ok(typelist);
        }
        //否则去数据库中查
        List<ShopType> typelist = query().orderByAsc("sort").list();
        if (CollUtil.isEmpty(typelist)) {
            return Result.fail("店铺类型不存在！！");
        }
        //查到了转为json字符串，存入redis
        List<String> jsonList = new ArrayList<>();
        for (ShopType shopType : typelist) {
            String jsonStr = JSONUtil.toJsonStr(shopType);
            jsonList.add(jsonStr);
        }
        stringRedisTemplate.opsForList().rightPushAll(CACHE_SHOP_TYPE_KEY, jsonList);
        stringRedisTemplate.expire(CACHE_SHOP_TYPE_KEY, CACHE_SHOP_TYPE_TTL, TimeUnit.MINUTES);
        //最终把查询到的商户分类信息返回给前端
        return Result.ok(typelist);
    }

}
