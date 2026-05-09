# Курсов проект по Операционни системи

## Имплементация и сравнителен анализ на Java Thread Pool и индивидуална употреба на нишки

---

## 1. Увод

Управлението на нишки е основна задача на операционната система. Всяка нишка изисква:
- заделяне на памет за стека (типично 512KB - 1MB),
- системно извикване за създаване (OS overhead),
- планиране от OS scheduler-а,
- и унищожаване при приключване.

При приложения с голям брой паралелни задачи, тези разходи се натрупват. Thread Pool (пул от нишки) решава проблема, като предварително създава фиксиран брой нишки, които многократно изпълняват задачи от опашка - без да се създава нова нишка за всяка задача.

Целта на проекта е да демонстрира практически разликата между двата подхода чрез измерим benchmark.

---

## 2. Анализ на проблема

### Теория

**Индивидуални нишки (new Thread()):**
- Всяка задача получава нова нишка
- OS извиква `clone()` (Linux) / `CreateThread()` (Windows) - syscall с цена
- При N задачи -> N нишки едновременно
- При N > брой ядра: OS context-switching overhead

**Thread Pool (ExecutorService):**
- Фиксиран брой нишки (= CPU ядра)
- Нишките се създават веднъж, изпълняват много задачи
- Задачите се поставят в `BlockingQueue<Runnable>`
- Без допълнителен OS overhead при изпълнение на нова задача

### Цели
- Имплементация на двата подхода за еднаква задача
- Сравнение на времето за изпълнение при различен брой задачи
- Демонстрация на thread-safe операции с `AtomicLong`

### Ограничения
- CPU-bound задача (не I/O-bound) - разликите при I/O биха били по-драматични
- Тест среда: MacBook с 14 логически ядра

### Технологии
- Java 17+
- `java.util.concurrent.ExecutorService`
- `java.util.concurrent.atomic.AtomicLong`
- `java.lang.Thread`

---

## 3. Архитектура

```
Benchmark.java (main)
    |
    +-- IndividualThreadsDemo.run(numTasks, totalWork, collector)
    |       |
    |       +-- new Thread(DeliveryGuy) x numTasks  -->  Thread.start() / Thread.join()
    |
    +-- ThreadPoolDemo.run(numTasks, totalWork, collector)
            |
            +-- ExecutorService (fixed pool, size = CPU cores)
                    |
                    +-- pool.submit(DeliveryGuy) x numTasks  -->  pool.shutdown() / awaitTermination()

Shared:
    DeliveryGuy (Runnable) --> SharedResultCollector (AtomicLong)
```

**Класове:**

| Клас | Роля |
|------|------|
| `DeliveryGuy` | Единица работа - изчислява sqrt*log сума за диапазон |
| `SharedResultCollector` | Thread-safe агрегация на резултатите (AtomicLong) |
| `IndividualThreadsDemo` | Подход 1: нова нишка за всяка задача |
| `ThreadPoolDemo` | Подход 2: фиксиран пул от нишки |
| `Benchmark` | Оркестрира двата подхода, мери и отпечатва резултатите |

---

## 4. Софтуерна част

### DeliveryGuy.java

Изпълнява `Runnable`. Получава диапазон `[start, end]` и `SharedResultCollector`. В `run()` изчислява:

```java
result += Math.sqrt(i) * Math.log1p(i);
```

Тежка математическа операция - предотвратява JIT оптимизация, дава реалистично CPU натоварване.

### SharedResultCollector.java

```java
private final AtomicLong total = new AtomicLong(0);

public void add(long value) {
    total.addAndGet(value);  // lock-free, compare-and-swap операция
}
```

`AtomicLong` използва CAS (Compare-And-Swap) CPU инструкция - по-бърз от `synchronized` блок, защото не блокира нишки, а повтаря операцията при конкурентен достъп.

### IndividualThreadsDemo.java

Създава масив от `Thread[]`, стартира всички, после `join()`-ва всички. Времето се мери от първия `start()` до последния `join()`.

### ThreadPoolDemo.java

```java
ExecutorService pool = Executors.newFixedThreadPool(POOL_SIZE);
// POOL_SIZE = Runtime.getRuntime().availableProcessors()
```

Пулът ограничава броя нишки до физическия брой ядра. Задачите се изпълняват от опашка без нови OS thread allocations.

### Synchronization

- `AtomicLong.addAndGet()` - lock-free критична секция за агрегация на резултатите
- `Thread.join()` - barrier синхронизация за индивидуалните нишки
- `pool.awaitTermination()` - barrier синхронизация за thread pool

---

## 5. Демонстрация

### Benchmark резултати

Среда: macOS 15 (Sequoia), Apple M3 Max, 14 логически ядра, Java 17
Задача: изчисляване на `sqrt(i) * log(i+1)` за 10,000,000 числа, разделени на N задачи
Измерване: 2 warmup + 6 измерени изпълнения, взета средна стойност. Времето е в микросекунди (µs).

```
=== Java Thread Pool vs Individual Threads Benchmark ===
Total work units : 10000000
CPU cores        : 14
Pool size        : 14 threads (fixed)
Warmup / Measured: 2 / 6

Tasks        | Individual (µs)      | ThreadPool (µs)      | Speedup    | JVM heap post-run (MB)
-------------------------------------------------------------------------------------
1            | 51258                | 51139                | 1.00x      | 4
10           | 7826                 | 9073                 | 0.86x      | 35
50           | 6594                 | 6358                 | 1.04x      | 208
100          | 6731                 | 5896                 | 1.14x      | 104
200          | 9201                 | 5913                 | 1.56x      | 248
500          | 18171                | 6036                 | 3.01x      | 97
```

Резултатите варират между отделните изпълнения (OS scheduler, JVM GC, thermal throttling). Пример за вариация при 500 задачи: speedup между 2.77x и 3.01x.

### Анализ на резултатите

| Наблюдение | Обяснение |
|------------|-----------|
| При 1 задача - ~51ms и двата | Един thread върши всичко сам - нулев паралелизъм |
| При 10 задачи - individual по-бърз (0.86x) | 10 < 14 ядра, pool overhead (BlockingQueue dispatch) > thread creation cost за само 10 нишки |
| При 50-100 задачи - pool започва да печели | Crossover точка - pool overhead се амортизира |
| При 500 задачи - pool ~3x по-бърз | Individual създава 500 нишки (500 OS syscalls), pool преизползва 14 |

### Компилация и изпълнение

```bash
javac src/*.java -d out/
java -cp out/ Benchmark
```

---

## 6. Заключение

### Постигнато

- Имплементирани са двата подхода за паралелно изпълнение на задачи в Java
- Демонстрирана е thread-safe синхронизация с `AtomicLong`
- Измерен е практическият overhead от създаване на нишки
- Резултатите потвърждават теорията: thread pool е по-ефективен при брой задачи > брой ядра

### Проблеми

- При малък брой задачи (10) pool е по-бавен - overhead на `BlockingQueue` превишава cost на thread creation
- Резултатите варират между изпълнения поради OS scheduler, JVM JIT warmup и thermal throttling
- CPU-bound задача не показва пълния потенциал на thread pool (I/O-bound би дало по-голяма разлика)
- JVM heap метриката отразява общото heap след двата теста - не може да атрибутира памет към конкретния подход

### Възможни подобрения

- Добавяне на I/O-bound задача (network requests, file reads)
- Тест с `ForkJoinPool` (work-stealing алгоритъм)
- Мониторинг на OS-ниво с `jstack` / `top -H` за визуализация на нишките
- Тест с виртуални нишки (Java 21 Virtual Threads / Project Loom)
