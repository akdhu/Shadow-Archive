import cn.hutool.core.lang.UUID;
import org.springframework.boot.test.context.SpringBootTest;

public class Test {

    @org.junit.jupiter.api.Test
    public void getRundomkey(){
        byte[] bytes = UUID.randomUUID(true).toString().getBytes();
        byte[] b ={'a'};
        for (byte aByte : b) {
            System.out.println(aByte);
        }
    }
}
