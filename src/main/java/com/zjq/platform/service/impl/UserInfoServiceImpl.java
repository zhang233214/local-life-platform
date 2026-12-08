package com.zjq.platform.service.impl;

import com.zjq.platform.entity.UserInfo;
import com.zjq.platform.mapper.UserInfoMapper;
import com.zjq.platform.service.IUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 */
@Service
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo> implements IUserInfoService {

}
