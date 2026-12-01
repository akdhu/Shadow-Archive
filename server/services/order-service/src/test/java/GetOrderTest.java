import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.OrderServiceApplication;
import com.akdhu.mvc.model.client.MyOrderDTO;
import com.akdhu.mvc.service.GetOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;

@SpringBootTest(classes = OrderServiceApplication.class)
public class GetOrderTest {

    @Autowired
    private GetOrderService getOrderService;

    @Test
    public void getOrder(){
        MyOrderDTO myOrderDTO = new MyOrderDTO();
        myOrderDTO.setUserId(2095079228177600513L);
        myOrderDTO.setStatus(0);
        Result<HashMap<String, Object>> result = getOrderService.getOrder(myOrderDTO);
    }

    @Test
    public void timeTest(){
        long l = System.currentTimeMillis();
        long lr = System.currentTimeMillis() / 1000;
        System.out.println("不除以1000"+l);
        System.out.println("除以1000"+lr);
    }
}
