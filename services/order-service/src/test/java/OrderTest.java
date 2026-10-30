import com.akdhu.mvc.OrderServiceApplication;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.OrderService;
import com.akdhu.mvc.service.impl.OrderServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = OrderServiceApplication.class)
public class OrderTest {

    @Autowired
    OrderServiceImpl orderService;

    @Test
    public void placeAndOrderTest(){
        UserOrderDTO dto = new UserOrderDTO();
        String[] seats ={"A1","A2","A3"};
        dto.setSeats(seats);
        dto.setSessionId(1);
        dto.setUserId(13545L);
        dto.setFilmId(61354L);
        orderService.placeAndOrder(dto);

//        System.out.println(orderService.createOrderNum(1354644654));
    }
}
