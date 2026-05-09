import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ThreadPoolDemo {

    // Pool size = number of logical CPU cores - mirrors what OS scheduler can actually parallelize
    private static final int POOL_SIZE = Runtime.getRuntime().availableProcessors();

    public static long run(int numTasks, int totalWork, SharedResultCollector collector) throws InterruptedException {
        collector.reset();

        int chunkSize = totalWork / numTasks;
        ExecutorService pool = Executors.newFixedThreadPool(POOL_SIZE);

        long startTime = System.nanoTime();

        for (int i = 0; i < numTasks; i++) {
            int start = i * chunkSize + 1;
            int end = (i == numTasks - 1) ? totalWork : start + chunkSize - 1;
            pool.submit(new Task(start, end, collector));
        }

        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        return (System.nanoTime() - startTime) / 1_000_000;
    }

    public static int getPoolSize() {
        return POOL_SIZE;
    }
}
