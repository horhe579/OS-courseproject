public class Benchmark {

    private static final int TOTAL_HOUSES = 10_000_000;
    private static final int[] DELIVERY_GUYS_COUNT = {1, 10, 50, 100, 200, 500};
    private static final int WARMUP_RUNS = 2;
    private static final int MEASURED_RUNS = 6;

    public static void main(String[] args) throws InterruptedException {
        SharedResultCollector collector = new SharedResultCollector();
        int cpuCores = ThreadPoolDemo.getPoolSize();

        System.out.println("=== Java Thread Pool vs Individual Threads Benchmark ===");
        System.out.println("Total work units : " + TOTAL_HOUSES);
        System.out.println("CPU cores        : " + cpuCores);
        System.out.println("Pool size        : " + cpuCores + " threads (fixed)");
        System.out.println("Warmup / Measured: " + WARMUP_RUNS + " / " + MEASURED_RUNS);
        System.out.println();
        System.out.printf("%-12s | %-20s | %-20s | %-10s | %-12s%n".formatted(
                "Tasks", "Individual (µs)", "ThreadPool (µs)", "Speedup", "JVM heap post-run (MB)"));
        System.out.println("-".repeat(85));

        for (int n : DELIVERY_GUYS_COUNT) {
            for (int i = 0; i < WARMUP_RUNS; i++) {
                IndividualThreadsDemo.run(n, TOTAL_HOUSES, collector);
                ThreadPoolDemo.run(n, TOTAL_HOUSES, collector);
            }

            long indivTotal = 0;
            long poolTotal = 0;

            for (int i = 0; i < MEASURED_RUNS; i++) {
                indivTotal += IndividualThreadsDemo.run(n, TOTAL_HOUSES, collector);
                poolTotal += ThreadPoolDemo.run(n, TOTAL_HOUSES, collector);
            }

            long indivAvg = indivTotal / MEASURED_RUNS;
            long poolAvg = poolTotal / MEASURED_RUNS;

            double speedup = (double) indivAvg / poolAvg;

            long usedMemory = (Runtime.getRuntime().totalMemory()
                    - Runtime.getRuntime().freeMemory()) / (1024 * 1024);

            System.out.printf("%-12d | %-20d | %-20d | %-10s | %-12d%n",
                    n, indivAvg, poolAvg, String.format("%.2fx", speedup), usedMemory);
        }

        System.out.println();
        System.out.println("Note: Individual approach creates N new threads per run.");
        System.out.println("      ThreadPool reuses " + cpuCores + " threads across all " + DELIVERY_GUYS_COUNT[DELIVERY_GUYS_COUNT.length - 1] + " tasks.");
    }
}
