package com.zjq.platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zjq.platform.dto.LoginFormDTO;
import com.zjq.platform.dto.Result;
import com.zjq.platform.dto.UserDTO;
import com.zjq.platform.entity.User;
import com.zjq.platform.mapper.UserMapper;
import com.zjq.platform.service.IUserService;
import com.zjq.platform.utils.RegexUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.zjq.platform.utils.RedisConstants.*;
import static com.zjq.platform.utils.SystemConstants.USER_NICK_NAME_PREFIX;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;


    @Override
    public Result sendCode(String phone, HttpSession session) {
        //1 校验手机号
        if (RegexUtils.isPhoneInvalid(phone)){
            //2 如果不符合，返回错误信息
            return Result.fail("手机号格式错误！");
        }
        //3 符合，生成验证码
        String code = RandomUtil.randomNumbers(6);

        /*//4 保存验证码带session
        session.setAttribute("code",code);*/

        //4 保存验证码到Redis
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_KEY + phone, code, LOGIN_CODE_TTL, TimeUnit.MINUTES);
        //5 发送验证码
        log.debug("发送短信验证码成功，验证码：{}",code);
        //返回ok
        return Result.ok();
    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        //1 校验手机号
        String phone = loginForm.getPhone();
        if (RegexUtils.isPhoneInvalid(phone)){
            //2 如果不符合，返回错误信息
            return Result.fail("手机号格式错误！");
        }
        //3 校验验证码
        String sessionCode = stringRedisTemplate.opsForValue().get(LOGIN_CODE_KEY + phone);
        String code = loginForm.getCode();
        if (sessionCode == null || !sessionCode.equals(code)){
            //4 如果不符合，返回错误信息
            return Result.fail("验证码错误！");
        }
        //5 一致，根据手机号查询用户
        User user = query().eq("phone", phone).one();
        //6 判断用户是否存在
        if (user == null){
            //7 不存在，创建新用户
           user = createUserWithPhone(phone);
        }
        /*//将用户存入到session
        session.setAttribute("user", BeanUtil.copyProperties(user, UserDTO.class));*/

        //8 将用户存入到redis中
        //8.1 生成token
        String token = UUID.randomUUID().toString(true);
        //8.2 将User对象转为HashMap存储
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        Map<String, Object> userMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create()
                        .setIgnoreNullValue(true)
                        .setFieldValueEditor((fieldName, fieldValue) -> fieldValue.toString()));
        //8.3 存储
        stringRedisTemplate.opsForHash().putAll(LOGIN_USER_KEY + token, userMap);
        //8.4 设置过期时间
        stringRedisTemplate.expire(LOGIN_USER_KEY + token, LOGIN_USER_TTL, TimeUnit.MINUTES);
        //9 返回token
        return Result.ok(token);
    }

    private User createUserWithPhone(String phone) {
        User user = new User();
        user.setPhone(phone);
        user.setNickName(USER_NICK_NAME_PREFIX + RandomUtil.randomString(7));
        save(user);
        return user;
    }

}
