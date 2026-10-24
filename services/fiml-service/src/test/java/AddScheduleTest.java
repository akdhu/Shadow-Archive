import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.model.client.AddScheduleDTO;
import com.akdhu.mvc.service.schedules.Schedule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@SpringBootTest(classes = FilmServiceApplication.class)
public class AddScheduleTest {

    @Autowired
    Schedule schedule;

    @Test
    public void test(){
        AddScheduleDTO clientDTO = new AddScheduleDTO();
        clientDTO.setHallName("激光厅");
        clientDTO.setDate(LocalDate.of(2026,10,15));
        clientDTO.setTime(LocalTime.of(14, 0));
        clientDTO.setMovieId(6331354L);
        clientDTO.setPrice(BigDecimal.valueOf(26.5));
        schedule.put(clientDTO);
    }
}
