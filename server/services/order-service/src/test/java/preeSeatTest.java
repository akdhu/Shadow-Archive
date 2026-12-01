import com.akdhu.model.model.util.Result;
import com.akdhu.mvc.OrderServiceApplication;
import com.akdhu.mvc.model.client.UserOrderDTO;
import com.akdhu.mvc.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.HashMap;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@SpringBootTest(classes = OrderServiceApplication.class)
public class preeSeatTest {
    @Autowired
    OrderServiceImpl service;

    @Test
    public void test(){
        UserOrderDTO dto = new UserOrderDTO();
        dto.setUserId(2095079228177600513L);
        String[] arr ={"B1","B2"};
        dto.setSeats(arr);
        dto.setMovieId(2099718509374406657L);
        dto.setScheduleId(11);

        HashMap<String, Object> resultMap = new HashMap<>();
//        service.preemSeat(dto,resultMap);
    }

    @Test
    public void hashCodeTest(){
        int i = "流浪".hashCode();
        int bitCompute = i & 0x7fffffff;
        int arrayCompute = i & 0x7fffffff % 256;
        System.out.println("hashCode"+i);
        System.out.println("bit"+bitCompute);
        System.out.println("array"+arrayCompute);
    }

    @Test
    void testSeatStatus(){
        service.rebuildSeatStatus(11);
    }

    // ========== 可调参数 ==========
    private static final int THREADS = 25000;              // 并发线程数
    private static final int REQUESTS_PER_THREAD = 1;  // 每线程请求数
    private static final long BASE_USER_ID = 10000L;    // 起始 userId(避免幂等冲突)
    private static final int SCHEDULE_ID = 11;          // 目标场次

    @Test
    public void concurrentPreempt() throws InterruptedException {
        // 线程安全计数器
        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger fail = new AtomicInteger(0);
        AtomicLong delaySum = new AtomicLong(0);
        AtomicLong maxDelay = new AtomicLong(0);
        int total = THREADS * REQUESTS_PER_THREAD;

        // 两级门闩: 都就绪后再同时放行
        CountDownLatch readyGate = new CountDownLatch(THREADS);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(THREADS);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);

        for (int t = 0; t < THREADS; t++) {
            final int threadIdx = t;
            pool.execute(() -> {
                readyGate.countDown();
                try {
                    startGate.await(); // 等所有线程就绪,统一开跑
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                for (int r = 0; r < REQUESTS_PER_THREAD; r++) {
                    UserOrderDTO dto = buildDto(threadIdx, r);
                    HashMap<String, Object> resultMap = new HashMap<>();
                    long begin = System.nanoTime();
                    try {
                        Result<HashMap<String, Object>> result = service.placeAndOrder(dto);
                        long costNanos = System.nanoTime() - begin;
                        delaySum.addAndGet(costNanos);
                        maxDelay.accumulateAndGet(costNanos, Math::max);
                        if (result == null) success.incrementAndGet();
                        else fail.incrementAndGet();
                    } catch (Exception e) {
                        fail.incrementAndGet();
                    }
                }
                doneGate.countDown();
            });
            // 回到并行, 避免循环中串行启动太慢
        }
        readyGate.await();
        long wallBegin = System.currentTimeMillis();
        startGate.countDown();
        doneGate.await();
        long wallCostMs = System.currentTimeMillis() - wallBegin;
        pool.shutdown();

        // ========== 汇总输出 ==========
        double avgMs = total == 0 ? 0 : delaySum.get() / (double) total / 1_000_000d;
        double qps = wallCostMs == 0 ? 0 : total * 1000d / wallCostMs;
        System.out.println("========== 并发抢座结果 ==========");
        System.out.println("线程数: " + THREADS + ", 每线程请求: " + REQUESTS_PER_THREAD + ", 总请求: " + total);
        System.out.println("成功: " + success.get() + ", 失败: " + fail.get());
        System.out.println("总耗时(ms): " + wallCostMs + ", QPS: " + String.format("%.1f", qps));
        System.out.println("平均延迟(ms): " + String.format("%.2f", avgMs)
                + ", 最大延迟(ms): " + String.format("%.2f", maxDelay.get() / 1_000_000d));
        System.out.println("=================================");
    }

    /**
     * 构造请求: 不同线程/请求使用不同 userId 和不同座位,共用同一个 scheduleId
     */
    private UserOrderDTO buildDto(int threadIdx, int round) {
        UserOrderDTO dto = new UserOrderDTO();
        dto.setUserId(BASE_USER_ID + threadIdx * 1_000_000L + round);
        dto.setMovieId(2099718509374406657L);
        dto.setScheduleId(SCHEDULE_ID);
        // 每个请求选两个不同座位, 按 B列+行号 循环生成, 避免大批量撞同一座位
        int base = threadIdx * 10 + round;
        dto.setSeats(new String[]{"B" + base, "B" + (base + 1)});
        return dto;
    }

}
