import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.akdhu.mvc.service.movielist.search.getfilm.FilmDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest(classes = FilmServiceApplication.class)
public class RebuildCacheTest {

    @Autowired
    private FilmDetails filmDetails;

    private static final int THREADS = 50; // 线程数量
    private static final int SEND_REQUEST = 1; // 请求数

    private static final long[] MOVIE_ID = {
            2099711502495973378L,
            2099718509374406657L,
    };

    @Test
    public void rebuild() throws InterruptedException {
        AtomicInteger success = new AtomicInteger();
        AtomicInteger fail = new AtomicInteger();

        CountDownLatch readyGate = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);

        for (int i = 0; i < THREADS; i++) {
            pool.execute(() -> {
                readyGate.countDown();
                try {
                    start.await();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                for (int j = 0; j < SEND_REQUEST; j++) {
                    long id = MOVIE_ID[0];
                    try {
                        ESFilmDTO details = filmDetails.getDetails(id);
                        if (null != details)
                            success.incrementAndGet();
                        else fail.incrementAndGet();
                    } catch (Exception e) {
                        fail.incrementAndGet();
                    }
                }
                done.countDown();
            });
        }
        readyGate.await();
        start.countDown();
        done.await();

        pool.shutdown();

        System.out.println("======================");
        System.out.println("线程数:"+THREADS+",每线程请求:"+SEND_REQUEST);
        System.out.println("成功："+success.get()+",失败："+fail.get());
        System.out.println("=========================");

    }
}
