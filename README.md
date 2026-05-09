# Java Thread Pool vs Individual Threads - OS Course Project

Benchmark comparing `ExecutorService` (thread pool) vs `new Thread()` (individual threads) on identical CPU-bound work.

## Build & Run

```bash
javac src/*.java -d out/
java -cp out/ Benchmark
```

## Project Structure

```
src/
  DeliveryGuy.java                  - Runnable work unit
  SharedResultCollector.java - AtomicLong thread-safe aggregator
  IndividualThreadsDemo.java - Creates N new Thread() per run
  ThreadPoolDemo.java        - Uses fixed ExecutorService (pool = CPU cores)
  Benchmark.java             - Main: sweeps task counts, prints comparison table
docs/
  report.md                  - Full project report (Bulgarian)
```

## Key Result

Pool is **3.4x faster** at 500 tasks vs 14 CPU cores. Advantage grows as task count exceeds core count - thread creation overhead dominates.
