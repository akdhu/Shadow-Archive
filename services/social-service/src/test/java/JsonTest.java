import cn.hutool.json.JSONUtil;
import com.akdhu.social.SocialServiceApplication;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;

@Slf4j
@SpringBootTest(classes = SocialServiceApplication.class)
public class JsonTest {

    @Test
    public void jsonTest(){
        HashMap<String, Object> map = new HashMap<>();
        map.put("cod",4010);
        map.put("msg","验证错误");
        String jsonStr = JSONUtil.toJsonStr(map);
        System.out.println(jsonStr);
    }
}
