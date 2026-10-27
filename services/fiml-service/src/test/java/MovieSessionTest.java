import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.service.moviesession.MovieSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = FilmServiceApplication.class)
public class MovieSessionTest {
    @Autowired
    MovieSession movieSession;

    @Test
    public void getSessionTest(){
        movieSession.getSession(2099711502495973378L);
    }
}
