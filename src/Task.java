public class Task implements Runnable {

    private final int start;
    private final int end;
    private final SharedResultCollector collector;

    public Task(int start, int end, SharedResultCollector collector) {
        this.start = start;
        this.end = end;
        this.collector = collector;
    }

    @Override
    public void run() {
        double result = 0;
        for (int i = start; i <= end; i++) {
            result += Math.sqrt(i) * Math.log1p(i);
        }
        collector.add((long) result);
    }
}
