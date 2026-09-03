package com.akdhu.auth.service;


import cn.hutool.crypto.digest.BCrypt;
import com.akdhu.auth.authtoken.AuthToken;
import com.akdhu.auth.authtoken.TokenIssuer;
import com.akdhu.auth.constant.Constants;
import com.akdhu.auth.dao.UserDao;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.model.databasedto.DBUserDTO;
import com.akdhu.auth.util.Result;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class LoginServiceImpl implements LoginService {
    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    UserDao userDao;

    @Resource
    private TokenIssuer tokenIssuer;


    @Override
    public Result login(ClientUserDTO clientU) {
        String password = clientU.getPassword();
        String userName = clientU.getUserName();

        // 查询缓存
        String cache = stringRedisTemplate.opsForValue().get(Constants.USER_LOGIN_CACHE_PREFIX + userName);
        if (cache != null){
            // 命中防止缓存穿透的用户直接返回错误信息
            return Result.fail(HttpStatus.NOT_FOUND,"没有找到用户");
        }
        // 查询数据库
        DBUserDTO user = userDao.selectOne(new QueryWrapper<DBUserDTO>().eq("username", userName));
        if (user == null){
            // 缓存穿透，将空值缓存到Redis存中
            stringRedisTemplate.opsForValue().set(
                    Constants.USER_LOGIN_CACHE_PREFIX + userName,
                    "",
                    2, TimeUnit.MINUTES
            );
            // 没有找到用户，返回错误信息
            return Result.fail(HttpStatus.NOT_FOUND,"没有找到用户");
        }
        // 判断用户状态
        if (user.getStatus() == 1 || user.getIsDeleted()==1){
            return Result.fail(HttpStatus.NOT_FOUND,"没有找到用户");
        }

        // 判断密码是否正确
        boolean checkpw = BCrypt.checkpw(password, user.getPassword());
        if (!checkpw){
            return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR,"密码错误");
        }

        DateTimeFormatter pattern = DateTimeFormatter.ofPattern(Constants.TIME_PATTERN);
        String passTime = LocalDateTime.now().plusHours(1).format(pattern);


        // 载荷
        HashMap<String, String> accessPayLoad = new HashMap<>();
        accessPayLoad.put("passTime",passTime);
        accessPayLoad.put("userName", userName);
        accessPayLoad.put("userId", user.getId().toString());
        accessPayLoad.put("role", user.getRole().toString());

        Result<Map<String, String>> token = tokenIssuer.grant(user.getUserName(), accessPayLoad,3L);
        token.getBackData().put("role",user.getRole().toString());

        return token;
    }

}
