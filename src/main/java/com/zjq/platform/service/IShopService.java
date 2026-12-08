package com.zjq.platform.service;

import com.zjq.platform.dto.Result;
import com.zjq.platform.entity.Shop;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 */
public interface IShopService extends IService<Shop> {

    Result queryShopById(Long id);

    Result update(Shop shop);
}
