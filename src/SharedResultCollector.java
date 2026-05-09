import java.util.concurrent.atomic.AtomicLong;

public class SharedResultCollector {

    private static final int INITIAL_AMOUNT = 0;

    private final AtomicLong earningsLog = new AtomicLong(INITIAL_AMOUNT);

    public void add(long amount) {
        earningsLog.addAndGet(amount);
    }

    public long getEarningsLog() {
        return earningsLog.get();
    }

    public void newEarningsLogPage() {
        earningsLog.set(0);
    }
}
