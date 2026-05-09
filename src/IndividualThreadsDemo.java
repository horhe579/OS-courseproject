public class IndividualThreadsDemo {

    public static long run(int workerCount, int totalHouseCount, SharedResultCollector deliveryHq) throws InterruptedException {
        deliveryHq.newEarningsLogPage();

        int chunkSize = totalHouseCount / workerCount; // 100; 5 -> 20
        Thread[] deliveryGuys = new Thread[workerCount];

        for (int i = 0; i < workerCount; i++) {
            // starting at 0 here so we do not skip iteration 0 and remain semantically accurate
            // keep in mind iteration 0 does no work due to how the maths in DeliveryGuy.doWork work on CPU-level
            // starts at 0 to avoid skipping house 0; house 0 contributes 0 earnings (sqrt(0) * log(1) = 0)
            int startHouseNumber = i * chunkSize;
            int endHouseNumber = (i == workerCount - 1) ? totalHouseCount : startHouseNumber + chunkSize; // 20; 40
            deliveryGuys[i] = new Thread(new DeliveryGuy(startHouseNumber, endHouseNumber, deliveryHq));
        }

        long startTime = System.nanoTime();

        for (Thread t : deliveryGuys) {
            t.start();
        }
        for (Thread t : deliveryGuys) {
            t.join(); // slowest thread defines wait time
        }

        // return time taken in µs
        return (System.nanoTime() - startTime) / 1_000;
    }
}
