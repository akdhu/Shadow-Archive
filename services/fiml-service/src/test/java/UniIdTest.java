import com.akdhu.mvc.FilmServiceApplication;
import net.bytebuddy.asm.Advice;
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

    @Test
    public void timeParse(){
         DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime parse = LocalDateTime.parse("2026-10-03 00:00:27",DATE_TIME_FORMATTER);
        System.out.println(parse);


    }
}
