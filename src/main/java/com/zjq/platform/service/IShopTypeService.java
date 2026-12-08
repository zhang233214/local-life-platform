package com.zjq.platform.service;

import com.zjq.platform.dto.Result;
import com.zjq.platform.entity.ShopType;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 */
public interface IShopTypeService extends IService<ShopType> {

    Result queryList();



}
