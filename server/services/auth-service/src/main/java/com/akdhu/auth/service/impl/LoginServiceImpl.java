package com.akdhu.auth.service.impl;


import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.jwt.JWT;
import com.akdhu.auth.authtoken.TokenIssuer;
import com.akdhu.auth.constant.Constants;
import com.akdhu.auth.dao.UserMapper;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.service.LoginService;
import com.akdhu.model.model.util.Result;
import com.akdhu.model.model.databasedto.DBUserDTO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class LoginServiceImpl implements LoginService {
    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    UserMapper userMapper;

    @Resource
    private TokenIssuer tokenIssuer;
    @Autowired
    private RedisTemplate<Object, Object> redisTemplate;


    @Override
    public Result login(ClientUserDTO clientU) {
        String password = clientU.getPassword();
        String userName = clientU.getUserName();

        // 查询缓存
        String cache = stringRedisTemplate.opsForValue().get(Constants.USER_LOGIN_CACHE_PREFIX + userName);
        if (cache != null) {
            // 命中防止缓存穿透的用户直接返回错误信息
            return Result.fail(HttpStatus.NOT_FOUND, "没有找到用户");
        }
        // 查询数据库
        DBUserDTO user = userMapper.selectOne(new QueryWrapper<DBUserDTO>().eq("username", userName));
        if (user == null) {
            // 缓存穿透，将空值缓存到Redis存中
            stringRedisTemplate.opsForValue().set(
                    Constants.USER_LOGIN_CACHE_PREFIX + userName,
                    "",
                    2, TimeUnit.MINUTES
            );
            // 没有找到用户，返回错误信息
            return Result.fail(HttpStatus.NOT_FOUND, "没有找到用户");
        }
        // 判断用户状态
        if (user.getStatus() == 1 || user.getIsDeleted() == 1) {
            return Result.fail(HttpStatus.NOT_FOUND, "没有找到用户");
        }

        // 判断密码是否正确
        boolean checkpw = BCrypt.checkpw(password, user.getPassword());
        if (!checkpw) {
            return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR, "密码错误");
        }


        // 载荷
        HashMap<String, String> accessPayLoad = new HashMap<>();
        accessPayLoad.put("jti", UUID.randomUUID().toString().replace("-", ""));
        accessPayLoad.put("userName", userName);
        accessPayLoad.put("userId", user.getId().toString());
        accessPayLoad.put("role", user.getRole().toString());

        Result<Map<String, String>> token = tokenIssuer.grant(user.getUserName(), accessPayLoad, 3L);
        token.getBackData().put("role", user.getRole().toString());

        return token;
    }

    @Override
    public Result<String> logOut(String auth) {
        String token = auth.startsWith("Bearer") ? auth.substring(7) : auth;
        JWT jwt = JWT.of(token);
        String jti = jwt.getPayload(JWT.JWT_ID).toString();
        if (null == jti) {
            log.error("无法获取jti");
            return Result.fail(HttpStatus.UNAUTHORIZED, "无效Token");
        }
        LocalDateTime exp = (LocalDateTime) jwt.getPayload(JWT.EXPIRES_AT);
        int remain = exp.getSecond() - LocalDateTime.now().getSecond();
        log.info("access剩余时间：{}", remain);
        long userId = (long) jwt.getPayload("userId");
        stringRedisTemplate.opsForValue().set(Constants.JTI_BLACKLIST + jti, "1", remain, TimeUnit.SECONDS); // 短暂token黑名单

        String userName = jwt.getPayload("userName").toString();
        stringRedisTemplate.delete(Constants.USER_TOKEN_PREFIX+userName); // 删除refresh

        return Result.ok();
    }

}
