package com.akdhu.auth.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.akdhu.auth.authtoken.AuthToken;
import com.akdhu.auth.constant.Constants;
import com.akdhu.auth.dao.UserDao;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.model.databasedto.DBUserDTO;
import com.akdhu.auth.openfeign.secretpass.SecretPassFeignClient;
import com.akdhu.auth.util.Result;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
@Slf4j
@Service
public class SignUpServiceImpl implements SignUpService {

    @Resource
    UserDao userDao;

    @Resource
    AuthToken token;

    @Resource
    SecretPassFeignClient secretPassFeignClient;

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Override
    public Result signUp(ClientUserDTO clientU) {
        String phoneNum = clientU.getPhone();
        String pw = clientU.getPassword();
        String userName = clientU.getUserName();

        // 查看用户是否存在
        DBUserDTO selectDBUDTO = userDao.selectOne(new QueryWrapper<DBUserDTO>()
                .eq("username", userName));
        if(selectDBUDTO != null){
            return Result.fail(HttpStatus.NOT_FOUND);
        }
        // 生成唯一ID
        long userId = createUniqueId("userId");
        clientU.setUserId(userId);

        // 将密码和手机号加密
        String gensalt = BCrypt.gensalt(6);
        String hashphone = BCrypt.hashpw(phoneNum, gensalt);
        String hashpw = BCrypt.hashpw(pw, gensalt);
        clientU.setPhone(hashphone);
        clientU.setPassword(hashpw);

        // =======写入数据库=========
        DBUserDTO insertDBUDTO = BeanUtil.copyProperties(clientU, DBUserDTO.class);

        int insert = userDao.insert(insertDBUDTO);
        if (insert ==0){
            log.error("数据库写入失败");
            return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR);
        }

        // 生成accessTOKEN
        Map<String, String> accessPayloadMap = new HashMap<>();
        accessPayloadMap.put("userId",String.valueOf(userId));
        accessPayloadMap.put("userName",userName);
        accessPayloadMap.put("phone",hashphone);
        // 生成TTL时间戳
        DateTimeFormatter pattern = DateTimeFormatter.ofPattern(Constants.TIME_PATTERN);
        String passTime = LocalDateTime.now().plusHours(1).format(pattern);
        accessPayloadMap.put("passTime",passTime);

        String signKey = secretPassFeignClient.getSignKey();

        String accessToken =token.getToken(accessPayloadMap,signKey);

        // refreshToken存redis
        String refreshToken = token.getToken(signKey);

        if (accessToken == null || refreshToken == null ) return Result.fail(HttpStatus.INTERNAL_SERVER_ERROR);

        stringRedisTemplate.opsForValue().set(Constants.USER_TOKEN_PREFIX+userName,refreshToken,3, TimeUnit.DAYS);




        HashMap<String, String> returnData = new HashMap<>();
        returnData.put("accessToken",accessToken);
        returnData.put("refreshToken",refreshToken);

        return Result.ok(HttpStatus.OK,returnData);
    }

    public long createUniqueId(String keyPrefix) {
        // 时间戳
        LocalDateTime now = LocalDateTime.now();
        long nowSecond = now.toEpochSecond(ZoneOffset.UTC);
        long timeStamp = nowSecond - Constants.BEGIN_TIMESTAMP;
        // 序列号
        String serialTime = now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd"));
        Long serialNum = stringRedisTemplate.opsForValue().increment("icr:" + keyPrefix + ":" + serialTime);

        return timeStamp << Constants.MOVE_BIT | serialNum;

    }



}
