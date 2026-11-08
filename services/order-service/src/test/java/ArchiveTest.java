import com.akdhu.mvc.OrderServiceApplication;
import com.akdhu.mvc.archive.MovieSchedule;
import com.akdhu.mvc.model.db.MovieScheduleArchiveDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = OrderServiceApplication.class)
public class ArchiveTest {
    @Autowired
    MovieSchedule movieSchedule;

    @Test
    public void archiveTest(){
        movieSchedule.archived();
    }
}
