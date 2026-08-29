import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.signers.HMacJWTSigner;
import cn.hutool.jwt.signers.JWTSigner;
import com.akdhu.auth.AuthMainApplication;
import com.akdhu.auth.model.clientdto.ClientUserDTO;
import com.akdhu.auth.model.databasedto.DBUserDTO;
import com.akdhu.auth.openfeign.secretpass.SecretPassFeignClient;
import jakarta.annotation.Resource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@SpringBootTest(classes = AuthMainApplication.class)
@Import(TestPass.class)
public class Test {
    @org.junit.jupiter.api.Test
    public void bitCount(){
        long a = 2 << 1;
        System.out.println(a);
    }

    @org.junit.jupiter.api.Test
    public void JWT(){
        HashMap<String, String> map = new HashMap<>();
        map.put("name","akdhu");
        map.put("password","123456");
        JWT jwt = JWT.create();
        HMacJWTSigner signer = new HMacJWTSigner(HmacAlgorithm.HmacMD5.getValue(), "123456".getBytes());
        jwt.setSigner(signer);
        String signToken = jwt.addPayloads(map).sign();
        System.out.println("===========TOKEN====================");
        System.out.println(signToken);


        System.out.println("==================解析TOKEN===============");
        JWT tokenO = JWT.of(signToken).setSigner(signer);
        JWTSigner jwtSigner = tokenO.getSigner();
        boolean verify = tokenO.verify(jwtSigner);

        System.out.println(verify);
        System.out.println(tokenO.getPayload().toString());

    }

    @org.junit.jupiter.api.Test
    public void time(){
        DateTimeFormatter ofPattern = DateTimeFormatter.ofPattern("yyyyMMdd HH:mm:ss");

        String plusHours = LocalDateTime.now().plusHours(1).format(ofPattern).toString();
        System.out.println(plusHours);
        System.out.println(LocalDateTime.parse(plusHours, ofPattern).toString());

    }

    @Resource
    StringRedisTemplate stringRedisTemplate;
    static final long DEFAULT_TWEPOCH=1787678315L;

    public void uniqueId(){

        LocalDateTime now = LocalDateTime.now();
        String format = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        Long increment = stringRedisTemplate.opsForValue().increment("icr:" + format);
        System.out.println("Redis的返回值"+increment);
        long nowSecond = now.toEpochSecond(ZoneOffset.UTC);
        long timeStamp = nowSecond - DEFAULT_TWEPOCH;
        System.out.println(timeStamp << 32 | increment);
    }
    @org.junit.jupiter.api.Test
    public void getId(){
        for (int i = 0; i < 100; i++) {
            uniqueId();
        }

    }



}
