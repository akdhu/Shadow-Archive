import com.akdhu.mvc.FilmServiceApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@SpringBootTest(classes = FilmServiceApplication.class)
public class UniIdTest {

    @Test
    public void createUniESId(){
        LocalDateTime now = LocalDateTime.now();
        long epoch = now.toEpochSecond(ZoneOffset.UTC);
        now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"));

        long l = epoch - 1787678315L;
    }
}
