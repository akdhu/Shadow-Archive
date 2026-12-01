import com.akdhu.social.SocialServiceApplication;
import com.akdhu.social.model.db.PageCommentDTO;
import com.akdhu.social.service.FilmComment;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@SpringBootTest(classes = SocialServiceApplication.class)
public class CommentTest {
    @Autowired
    FilmComment filmComment;

    @Test
    public void getComment() {
        PageCommentDTO comment = filmComment.getComment(2099719737533726721L, 1);
        if (comment.getRecords().isEmpty()) {
            System.out.println("没有查出数据");
        }
        System.out.println(comment.getRecords().toString());
    }

    private static final int THREADS = 50; // 并发线程数
    private static final int REQUESTS_COUNT = 50; // 每线程请求


    @Test
    public void threadComment() throws InterruptedException {
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        AtomicInteger success = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        for (int i = 0; i < THREADS; i++) {
            pool.execute(() -> {
                ready.countDown();

                try {
                    start.await();
                } catch (InterruptedException e) {
                    log.error("线程等待被打断");
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }

                for (int r = 0; r < REQUESTS_COUNT; r++) {
                    try {
                        PageCommentDTO comment = filmComment.getComment(2099718509374406657L, 1);
                        if (null ==comment) {
                            failed.incrementAndGet();
                        }
                        success.incrementAndGet();
                    } catch (Exception e) {
                        failed.incrementAndGet();
                        throw new RuntimeException(e);
                    }
                }
                done.countDown();
            });
        }
        ready.await();
        start.countDown();
        done.await();
        pool.shutdown();

        System.out.println("======================");
        System.out.println("线程数:" + THREADS + ",每线程请求:" + REQUESTS_COUNT);
        System.out.println("成功：" + success.get() + ",失败：" + failed.get());
        System.out.println("=========================");
    }
}
