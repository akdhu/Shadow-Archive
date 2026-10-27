import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.component.FilmRateConsumer;
import com.akdhu.mvc.dao.database.MovieCommentMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;

@SpringBootTest(classes = FilmServiceApplication.class, properties = {
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
public class RateSynchTest {
    @Resource
    MovieCommentMapper commentMapper;
    @Resource
    ElasticsearchClient esClient;

    @Test
    public void test() {
/*        FilmRateConsumer.ConsumeLoop loop = new FilmRateConsumer().new ConsumeLoop();
        // 2. 手动注入内部类里的两个 Mapper 依赖
        ReflectionTestUtils.setField(loop, "commentMapper", commentMapper);
        ReflectionTestUtils.setField(loop, "esClient", esClient);
        // 3. 反射调用私有方法
        ReflectionTestUtils.invokeMethod(loop, "computeRateAvg", 2099719737533726721L);*/

    }
}
