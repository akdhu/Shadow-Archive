import cn.hutool.json.ObjectMapper;
import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.service.FilmSynchorizes;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest(classes = FilmServiceApplication.class)
public class SynchTest {
    @Autowired
    FilmSynchorizes filmSynchorizes;

    @Test
    public void filmSynch(){
        filmSynchorizes.syncFilmFromDBByRecent();
    }
}
