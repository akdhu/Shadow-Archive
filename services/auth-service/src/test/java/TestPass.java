import com.akdhu.auth.openfeign.secretpass.SecretPassFeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.mockito.Mockito.mock;

@Configuration
public class TestPass {

    @Bean
    SecretPassFeignClient secretPassFeignClient() {
        return mock(SecretPassFeignClient.class);
    }
}
