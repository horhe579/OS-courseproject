import java.util.concurrent.atomic.AtomicLong;

public class SharedResultCollector {

    private final AtomicLong total = new AtomicLong(0);

    public void add(long value) {
        total.addAndGet(value);
    }

    public long getTotal() {
        return total.get();
    }

    public void reset() {
        total.set(0);
    }
}
