import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.service.movielist.search.getfilm.SearchKeyWord;
import com.akdhu.mvc.service.movielist.search.getfilm.impl.FilmListServiceImpl;
import com.akdhu.mvc.service.schedules.Schedule;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = FilmServiceApplication.class)
public class ScheduledTest {

    @Autowired
    FilmListServiceImpl listService;

    @Autowired
    SearchKeyWord searchkeyWord;

    @Autowired
    Schedule schedule;

    @Test
    public void getFilm() throws JsonProcessingException {
        listService.getSchedulFilmList(1);
    }

    @Test
    public void searchFilm(){
        searchkeyWord.ScheduleSearch("紫罗兰",1);
    }

    @Test
    public void delFilm(){
        schedule.delete(21);
    }
}
