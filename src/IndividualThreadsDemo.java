public class IndividualThreadsDemo {

    public static long run(int numTasks, int totalWork, SharedResultCollector collector) throws InterruptedException {
        collector.reset();

        int chunkSize = totalWork / numTasks;
        Thread[] threads = new Thread[numTasks];

        for (int i = 0; i < numTasks; i++) {
            int start = i * chunkSize + 1;
            int end = (i == numTasks - 1) ? totalWork : start + chunkSize - 1;
            threads[i] = new Thread(new Task(start, end, collector));
        }

        long startTime = System.nanoTime();

        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }

        return (System.nanoTime() - startTime) / 1_000_000;
    }
}
