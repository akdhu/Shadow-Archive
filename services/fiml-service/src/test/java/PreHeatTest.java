import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.component.PreHeatSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = FilmServiceApplication.class)
public class PreHeatTest {
    @Autowired
    PreHeatSession preHeatSession;

    @Test
    public void preheat(){
        preHeatSession.preHeat();
    }
}
