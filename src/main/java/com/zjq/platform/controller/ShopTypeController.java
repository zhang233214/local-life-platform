package com.zjq.platform.controller;


import com.zjq.platform.dto.Result;
import com.zjq.platform.entity.ShopType;
import com.zjq.platform.service.IShopTypeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 */
@RestController
@RequestMapping("/shop-type")
public class ShopTypeController {
    @Resource
    private IShopTypeService typeService;


    @GetMapping("list")
    public Result queryTypeList() {
        return typeService.queryList();
    }
}
