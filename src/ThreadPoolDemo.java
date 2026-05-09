import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ThreadPoolDemo {

    // Pool size = number of logical CPU cores - mirrors what OS scheduler can actually parallelize
    private static final int POOL_SIZE = Runtime.getRuntime().availableProcessors();

    public static long run(int workerCount, int totalWork, SharedResultCollector deliveryHq) throws InterruptedException {
        deliveryHq.newEarningsLogPage();

        int chunkSize = totalWork / workerCount;
        ExecutorService pool = Executors.newFixedThreadPool(POOL_SIZE);

        long startTime = System.nanoTime();

        for (int i = 0; i < workerCount; i++) {
            int startHouseNumber = i * chunkSize;
            int endHouseNumber = (i == workerCount - 1) ? totalWork : startHouseNumber + chunkSize;
            pool.submit(new DeliveryGuy(startHouseNumber, endHouseNumber, deliveryHq));
        }

        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        // return time taken in µs

        return (System.nanoTime() - startTime) / 1_000;
    }

    public static int getPoolSize() {
        return POOL_SIZE;
    }
}
