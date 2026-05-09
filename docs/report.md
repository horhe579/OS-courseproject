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
    |       +-- new Thread(Task) x numTasks  -->  Thread.start() / Thread.join()
    |
    +-- ThreadPoolDemo.run(numTasks, totalWork, collector)
            |
            +-- ExecutorService (fixed pool, size = CPU cores)
                    |
                    +-- pool.submit(Task) x numTasks  -->  pool.shutdown() / awaitTermination()

Shared:
    Task (Runnable) --> SharedResultCollector (AtomicLong)
```

**Класове:**

| Клас | Роля |
|------|------|
| `Task` | Единица работа - изчислява sqrt*log сума за диапазон |
| `SharedResultCollector` | Thread-safe агрегация на резултатите (AtomicLong) |
| `IndividualThreadsDemo` | Подход 1: нова нишка за всяка задача |
| `ThreadPoolDemo` | Подход 2: фиксиран пул от нишки |
| `Benchmark` | Оркестрира двата подхода, мери и отпечатва резултатите |

---

## 4. Софтуерна част

### Task.java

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

Среда: macOS, 14 логически ядра, Java 17
Задача: изчисляване на `sqrt(i) * log(i+1)` за 10,000,000 числа, разделени на N задачи

```
=== Java Thread Pool vs Individual Threads Benchmark ===
Total work units : 10000000
CPU cores        : 14
Pool size        : 14 threads (fixed)
Warmup / Measured: 2 / 5

Tasks        | Individual (ms)      | ThreadPool (ms)      | Speedup    | Memory (MB)
-------------------------------------------------------------------------------------
10           | 6                    | 6                    | 1.00x      | 25
50           | 8                    | 9                    | 0.89x      | 217
100          | 6                    | 5                    | 1.20x      | 185
200          | 9                    | 5                    | 1.80x      | 128
500          | 17                   | 5                    | 3.40x      | 323
```

### Анализ на резултатите

| Наблюдение | Обяснение |
|------------|-----------|
| При 10 задачи - без разлика | 10 < 14 ядра, и двата подхода работят напълно паралелно |
| При 200+ задачи - pool печели | Индивидуалните нишки превишават ядрата, OS overhead нараства |
| При 500 задачи - 3.4x разлика | Individual създава 500 нишки, pool преизползва 14 |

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

- При малък брой задачи резултатите са под 10ms - трудно разграничими
- CPU-bound задача не показва пълния потенциал на thread pool (I/O-bound би дало по-голяма разлика)

### Възможни подобрения

- Добавяне на I/O-bound задача (network requests, file reads)
- Тест с `ForkJoinPool` (work-stealing алгоритъм)
- Мониторинг на OS-ниво с `jstack` / `top -H` за визуализация на нишките
- Тест с виртуални нишки (Java 21 Virtual Threads / Project Loom)
