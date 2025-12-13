# Parallel Implementation with Thread Details

This document provides a comprehensive explanation of the parallel K-Means implementation using Java's Fork/Join framework, with detailed focus on thread management and concurrency.

---

## Overview: Why Parallelization?

### The Problem:
In the serial implementation, the Assignment phase has this bottleneck:
```java
// Serial: Processes ALL points sequentially
for (Point point : points) {  // 200 iterations
    for (Cluster cluster : clusters) {  // 3 iterations
        // Distance calculation
    }
}
```
This runs on a **single CPU core**, leaving other cores idle.

### The Solution:
**Divide the work** among multiple threads using the Fork/Join framework:
- Split the points array into smaller chunks
- Process chunks in parallel on different CPU cores
- Combine results when done

---

## 1. KMeansParallel.java

**Location**: [concurrent/KMeansParallel.java](../src/com/javferna/packtpub/mastering/kmeans/concurrent/KMeansParallel.java)

**Purpose**: Parallel version of K-Means using Fork/Join framework.

---

### Key Differences from Serial Version

#### Thread-Safe Data Structures
```java
// Serial Version
clusters[i] = new Cluster(dimension, new ArrayList<>());

// Parallel Version
clusters[i] = new Cluster(dimension, new ConcurrentLinkedQueue<>());
```

**Why ConcurrentLinkedQueue?**
- Multiple threads will add points to clusters simultaneously
- `ArrayList` is NOT thread-safe (can cause race conditions)
- `ConcurrentLinkedQueue` handles concurrent additions safely

#### Fork/Join Pool Creation
```java
ForkJoinPool pool = new ForkJoinPool();
```
- Creates a pool of worker threads
- **Default size**: Number of available CPU cores
- Example: 4-core CPU = 4 worker threads
- Manages thread lifecycle automatically

---

### Main Method: `calculate()`

```java
public static Cluster[] calculate(Point[] points, KMeansConfig config) {
    Cluster[] clusters = new Cluster[config.getK()];
    Random random = new Random(config.getSeed());

    // Initialize with thread-safe collections
    for (int i = 0; i < config.getK(); i++) {
        clusters[i] = new Cluster(config.getDimension(),
                                  new ConcurrentLinkedQueue<>());
        clusters[i].initialize(random);
    }

    boolean change = true;
    ForkJoinPool pool = new ForkJoinPool();
    int numSteps = 0;

    while (change && numSteps < config.getMaxIterations()) {
        change = assignment(clusters, points, config.getThreshold(), pool);
        update(clusters, config.getThreshold(), pool);
        numSteps++;
    }

    pool.shutdown();  // Clean up threads
    return clusters;
}
```

**Thread Pool Lifecycle**:
1. **Creation**: `ForkJoinPool pool = new ForkJoinPool()`
2. **Usage**: Used throughout all iterations
3. **Cleanup**: `pool.shutdown()` terminates all worker threads
   - Prevents zombie threads
   - Releases system resources

---

### Parallel Assignment Phase

```java
private static boolean assignment(Cluster[] clusters, Point[] points,
                                   int maxSize, ForkJoinPool pool) {
    // Clear previous assignments
    for (Cluster cluster : clusters)
        cluster.clearClusters();

    // Thread-safe counter
    AtomicInteger numChanges = new AtomicInteger(0);

    // Create root task
    AssignmentTask task = new AssignmentTask(
        clusters,
        points,
        0,              // start index
        points.length,  // end index
        numChanges,
        maxSize         // threshold
    );

    // Execute and wait
    pool.execute(task);
    task.join();

    return numChanges.get() > 0;
}
```

#### Key Threading Concepts:

**1. AtomicInteger for Thread-Safe Counting**
```java
AtomicInteger numChanges = new AtomicInteger(0);
```
- Regular `int` would cause race conditions with multiple threads
- `AtomicInteger` guarantees thread-safe increment operations
- Each thread can safely call `numChanges.incrementAndGet()`

**2. Task Execution**
```java
pool.execute(task);  // Submit task to thread pool
task.join();         // Wait for completion
```
- `execute()`: Submits task to the pool (non-blocking)
- `join()`: Blocks until task and all subtasks complete
- Ensures all work is done before checking convergence

---

### Parallel Update Phase

```java
private static void update(Cluster[] clusters, int maxSize, ForkJoinPool pool) {
    UpdateTask task = new UpdateTask(clusters, 0, clusters.length, maxSize);
    pool.execute(task);
    task.join();
}
```

**Simpler than Assignment**:
- No shared counter needed
- Each cluster's centroid is independent
- Just split the clusters array and process in parallel

---

## 2. AssignmentTask.java (THE CORE PARALLEL LOGIC)

**Location**: [concurrent/AssignmentTask.java](../src/com/javferna/packtpub/mastering/kmeans/concurrent/AssignmentTask.java)

**Purpose**: Recursively divides point assignment work among threads.

---

### Class Structure

```java
public class AssignmentTask extends RecursiveAction {
    private Cluster[] clusters;
    private Point[] points;
    private int start, end, maxSize;
    private AtomicInteger numChanges;

    public AssignmentTask(Cluster[] clusters, Point[] points,
                          int start, int end,
                          AtomicInteger numChanges, int maxSize) {
        this.clusters = clusters;
        this.points = points;
        this.start = start;    // Process points[start:end]
        this.end = end;
        this.numChanges = numChanges;
        this.maxSize = maxSize;  // Threshold for splitting
    }

    @Override
    protected void compute() {
        // Implementation explained below
    }
}
```

**RecursiveAction**:
- Part of Java's Fork/Join framework
- Represents a task that doesn't return a value (void)
- Implements the `compute()` method to define work

---

### The `compute()` Method: Fork/Join Logic

This is where the magic happens!

```java
@Override
protected void compute() {
    if (end - start <= maxSize) {
        // BASE CASE: Small enough, process sequentially
        for (int i = start; i < end; i++) {
            Point point = points[i];
            double minDistance = Double.MAX_VALUE;
            Cluster selectedCluster = null;

            // Find nearest centroid
            for (Cluster cluster : clusters) {
                double curDistance = DistanceMeasurer.euclideanDistance(
                    point.getPoint(),
                    cluster.getCentroid()
                );
                if (curDistance < minDistance) {
                    minDistance = curDistance;
                    selectedCluster = cluster;
                }
            }

            // Thread-safe operations
            selectedCluster.addPoint(point);
            if (point.setCluster(selectedCluster))
                numChanges.incrementAndGet();  // Atomic increment
        }
    } else {
        // RECURSIVE CASE: Split the work
        int mid = (start + end) / 2;

        AssignmentTask task1 = new AssignmentTask(
            clusters, points, start, mid, numChanges, maxSize
        );
        AssignmentTask task2 = new AssignmentTask(
            clusters, points, mid, end, numChanges, maxSize
        );

        // Fork both tasks to run in parallel
        invokeAll(task1, task2);
    }
}
```

---

### Detailed Threading Breakdown

#### **Threshold Decision** (`maxSize = 100`)

```java
if (end - start <= maxSize)
```

**What this means**:
- If chunk has ≤ 100 points: **Process sequentially** (base case)
- If chunk has > 100 points: **Split into subtasks** (recursive case)

**Why have a threshold?**
- Creating threads has overhead
- For small tasks, overhead > benefit
- Process small chunks sequentially for efficiency

---

#### **Base Case: Sequential Processing**

When chunk is small enough:
```java
for (int i = start; i < end; i++) {
    // Same logic as serial version
    // But runs on ONE worker thread for THIS chunk
}
```

**Example with 200 points, threshold=100**:
- Thread 1: Processes points[0:100]
- Thread 2: Processes points[100:200]
- Both run **simultaneously** on different CPU cores

---

#### **Recursive Case: Work Splitting**

When chunk is too large:
```java
int mid = (start + end) / 2;  // Split in half

// Create two subtasks
AssignmentTask task1 = new AssignmentTask(..., start, mid, ...);  // Left half
AssignmentTask task2 = new AssignmentTask(..., mid, end, ...);    // Right half

// Execute both in parallel
invokeAll(task1, task2);
```

**What `invokeAll()` does**:
1. **Forks** both tasks (may create new threads)
2. **Executes** them in parallel
3. **Joins** (waits) for both to complete
4. Then returns

---

### Visual Example: Thread Execution Tree

**Scenario**: 200 points, threshold=100

```
                    [Main Thread]
                AssignmentTask(0, 200)
                200 > 100 → SPLIT
                        |
           ┌────────────┴────────────┐
           ▼                         ▼
     Task1(0, 100)              Task2(100, 200)
     100 ≤ 100                  100 ≤ 100
     BASE CASE                  BASE CASE
           ▼                         ▼
   [Thread 1]                  [Thread 2]
   Process                     Process
   points 0-99                 points 100-199
   (Sequential)                (Sequential)
```

**Thread Activity**:
1. Main thread creates root task
2. Root task splits into Task1 and Task2
3. Fork/Join pool assigns tasks to worker threads
4. Thread 1 processes first 100 points
5. Thread 2 processes last 100 points
6. Both threads run **simultaneously**
7. Main thread waits for both to finish (`join()`)

---

### Advanced Example: Smaller Threshold

**Scenario**: 200 points, threshold=50

```
                    AssignmentTask(0, 200)
                    200 > 50 → SPLIT
                            |
              ┌─────────────┴─────────────┐
              ▼                           ▼
        Task(0, 100)                 Task(100, 200)
        100 > 50 → SPLIT             100 > 50 → SPLIT
              |                           |
      ┌───────┴───────┐           ┌───────┴───────┐
      ▼               ▼           ▼               ▼
  Task(0,50)    Task(50,100)  Task(100,150)  Task(150,200)
  BASE CASE     BASE CASE     BASE CASE      BASE CASE
      ▼               ▼           ▼               ▼
  [Thread 1]    [Thread 2]    [Thread 3]    [Thread 4]
  points 0-49   points 50-99  points 100-149 points 150-199
```

**Result**: 4 threads processing 50 points each in parallel!

---

### Thread Safety Mechanisms

#### 1. **ConcurrentLinkedQueue** (in Cluster)
```java
selectedCluster.addPoint(point);
```
- Multiple threads can add points to the same cluster
- No locking required
- Non-blocking, wait-free algorithm

#### 2. **AtomicInteger**
```java
if (point.setCluster(selectedCluster))
    numChanges.incrementAndGet();
```
- `incrementAndGet()` is an atomic operation
- Guarantees no race conditions
- Uses CPU-level compare-and-swap (CAS) instructions

#### 3. **Independent Point Processing**
```java
Point point = points[i];  // Each thread reads different points
```
- Each thread works on **different points**
- No two threads process the same point
- Prevents read/write conflicts

#### 4. **Read-Only Centroid Access**
```java
cluster.getCentroid()  // Only reading, not writing
```
- All threads read the same centroids
- Safe because centroids don't change during Assignment phase
- Concurrent reads are always safe

---

## 3. UpdateTask.java

**Location**: [concurrent/UpdateTask.java](../src/com/javferna/packtpub/mastering/kmeans/concurrent/UpdateTask.java)

**Purpose**: Parallelize centroid recalculation.

---

### Implementation

```java
public class UpdateTask extends RecursiveAction {
    private Cluster[] clusters;
    private int start, end, maxSize;

    public UpdateTask(Cluster[] clusters, int start, int end, int maxSize) {
        this.clusters = clusters;
        this.start = start;
        this.end = end;
        this.maxSize = maxSize;
    }

    @Override
    protected void compute() {
        if (end - start <= maxSize) {
            // Base case: Calculate centroids sequentially
            for (int i = start; i < end; i++)
                clusters[i].calculateCentroid();
        } else {
            // Recursive case: Split the work
            int mid = (start + end) / 2;
            UpdateTask task1 = new UpdateTask(clusters, start, mid, maxSize);
            UpdateTask task2 = new UpdateTask(clusters, mid, end, maxSize);
            invokeAll(task1, task2);
        }
    }
}
```

---

### How It Works

**Same pattern as AssignmentTask, but simpler**:

1. **Split clusters array** instead of points array
2. **Each thread** recalculates different clusters' centroids
3. **No shared state** between threads (each cluster is independent)

**Example with 3 clusters, threshold=1**:
```
         UpdateTask(0, 3)
         3 > 1 → SPLIT
               |
      ┌────────┴────────┐
      ▼                 ▼
  Task(0, 2)        Task(2, 3)
  2 > 1 → SPLIT     1 ≤ 1 → BASE
      |                 ▼
  ┌───┴───┐        [Thread 3]
  ▼       ▼        Cluster 2
Task(0,1) Task(1,2)
BASE      BASE
  ▼       ▼
[Thread1] [Thread2]
Cluster0  Cluster1
```

---

### Thread Safety in Update Phase

**Why is this safe?**
```java
clusters[i].calculateCentroid();
```

- Each thread updates **different clusters**
- No overlap in memory writes
- Each cluster's `centroid` array is independent

**No race conditions because**:
1. Thread 1 writes to `clusters[0].centroid`
2. Thread 2 writes to `clusters[1].centroid`
3. Thread 3 writes to `clusters[2].centroid`
4. **Completely different memory locations**

---

## 4. KMeansExperiment.java

**Location**: [concurrent/KMeansExperiment.java](../src/com/javferna/packtpub/mastering/kmeans/concurrent/KMeansExperiment.java)

**Purpose**: Comprehensive testing and performance analysis.

---

### Experiment Structure

The program runs three major experiments:

---

### PART 1: Verification (Serial vs Parallel)

**Goal**: Ensure parallel version produces same results as serial.

```java
// Config with stable seed
KMeansConfig mainConfig = new KMeansConfig(3, 2, 900, 100, 100, 0.0001);

// Run Serial
Cluster[] seqClusters = KMeansSequential.calculate(points, mainConfig);
double sseSeq = calculateSSE(seqClusters);

// Reload data (CRITICAL!)
points = DataSetLoader.load(pathPoints);

// Run Parallel
Cluster[] parClusters = KMeansParallel.calculate(points, mainConfig);
double ssePar = calculateSSE(parClusters);

// Compare results
double errorPercent = (Math.abs(sseSeq - ssePar) / sseSeq) * 100;
if (errorPercent < 5.0) {
    System.out.println("PASS");
} else {
    System.err.println("FAIL");
}
```

**Why reload data?**
```java
points = DataSetLoader.load(pathPoints);
```
- Running an algorithm modifies `Point` objects (sets their cluster)
- Parallel version needs fresh, unmodified data
- Ensures fair comparison

**Sample Output**:
```
PART 1: VERIFICATION (Sequential vs Parallel)
Running Sequential... Done. Time: 45ms | SSE: 44448.23
Running Parallel...   Done. Time: 18ms | SSE: 44448.23
Difference: 0.0000 (0.0000%)
RESULT: PASS (Results match within 5% tolerance).
```

---

### PART 2: Threshold Tuning

**Goal**: Find optimal threshold for best performance.

```java
int[] thresholds = {10, 100, 1000};

for (int t : thresholds) {
    KMeansConfig tuneConfig = new KMeansConfig(3, 2, 400, 100, t, 0.0001);

    points = DataSetLoader.load(pathPoints);  // Fresh data

    long start = System.currentTimeMillis();
    KMeansParallel.calculate(points, tuneConfig);
    long end = System.currentTimeMillis();

    System.out.printf("%-15d %-15d%n", t, (end - start));
}
```

**What threshold affects**:
- **Too low** (e.g., 10): Creates too many threads, high overhead
- **Too high** (e.g., 1000): Not enough parallelism
- **Sweet spot** (e.g., 100): Balances parallelism and overhead

**Sample Output**:
```
PART 2: TUNING (Threshold Impact)
Threshold       Time (ms)
10              35
100             18
1000            42
```
**Interpretation**: Threshold=100 is optimal for this dataset.

---

### PART 3: Multiple Restarts (Best of N)

**Goal**: Find best clustering by running with different random seeds.

```java
int restarts = 10;
double bestSSE = Double.MAX_VALUE;
int bestSeed = -1;

for (int i = 0; i < restarts; i++) {
    int currentSeed = i * 100;
    KMeansConfig config = new KMeansConfig(3, 2, currentSeed, 100, 100, 0.001);

    points = DataSetLoader.load(pathPoints);
    Cluster[] clusters = KMeansParallel.calculate(points, config);
    double currentSSE = calculateSSE(clusters);

    if (currentSSE < bestSSE) {
        bestSSE = currentSSE;
        bestClusters = clusters;
        bestSeed = currentSeed;
    }
}
```

**Why multiple restarts?**
- K-Means is sensitive to initial centroid positions
- Different seeds produce different results
- Running multiple times finds global minimum (or close to it)

**Sample Output**:
```
PART 3: BONUS (Multiple Restarts - Best of 10)
Run 1 (Seed 0):   SSE = 45220.34
Run 2 (Seed 100): SSE = 44890.12
Run 3 (Seed 200): SSE = 44448.23  ← Best!
...
Run 10 (Seed 900): SSE = 44892.56

Best Seed Found: 200
Lowest SSE:      44448.23
Total Bonus Time: 180 ms

Final Centroids (From Best Run):
Cluster 0: Income=55.30, Score=49.52 (Size: 81)
Cluster 1: Income=25.73, Score=79.36 (Size: 77)
Cluster 2: Income=86.54, Score=17.11 (Size: 42)
```

---

## Thread Implementation Summary

### Fork/Join Framework Components

| Component | Purpose |
|-----------|---------|
| **ForkJoinPool** | Manages worker threads |
| **RecursiveAction** | Task that performs work (no return value) |
| **compute()** | Defines the task's work logic |
| **invokeAll()** | Forks and joins multiple subtasks |
| **join()** | Waits for task completion |

---

### Threading Flow Diagram

```
┌─────────────────────────────────────────────────┐
│              Main Thread                        │
│  ┌──────────────────────────────────────────┐  │
│  │ ForkJoinPool pool = new ForkJoinPool()   │  │
│  │ (Creates worker threads = CPU cores)     │  │
│  └──────────────────────────────────────────┘  │
└─────────────────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────┐
│           Create Root Task                       │
│  AssignmentTask(points, 0, 200)                 │
└─────────────────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────┐
│             pool.execute(task)                   │
│  (Submits task to thread pool)                  │
└─────────────────────────────────────────────────┘
                      │
        ┌─────────────┴─────────────┐
        ▼                           ▼
┌───────────────┐           ┌───────────────┐
│  Worker       │           │  Worker       │
│  Thread 1     │           │  Thread 2     │
│               │           │               │
│ Task(0, 100)  │           │ Task(100,200) │
│ Process pts   │           │ Process pts   │
│ 0-99          │           │ 100-199       │
└───────────────┘           └───────────────┘
        │                           │
        └─────────────┬─────────────┘
                      ▼
┌─────────────────────────────────────────────────┐
│              task.join()                         │
│  (Wait for all threads to finish)               │
└─────────────────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────┐
│         Return to main thread                    │
│  numChanges is updated with total changes       │
└─────────────────────────────────────────────────┘
```

---

## Performance Comparison

### Serial vs Parallel Execution Time

**Typical Results** (4-core CPU):

| Version | Time | Speedup |
|---------|------|---------|
| **Serial** | 45ms | 1.0× (baseline) |
| **Parallel** | 18ms | 2.5× faster |

**Why not 4× speedup on 4 cores?**
1. **Overhead**: Thread creation and management
2. **Synchronization**: Atomic operations have small cost
3. **Amdahl's Law**: Some parts can't be parallelized (initialization, convergence check)
4. **Small Dataset**: With 200 points, overhead is proportionally higher

**On larger datasets (10,000+ points)**:
- Speedup approaches 3-4× on 4-core systems
- Overhead becomes negligible
- Better utilization of parallel resources

---

## Critical Threading Concepts

### 1. **Thread Safety**
- **Problem**: Multiple threads accessing same data
- **Solution**: Use thread-safe data structures
  - `ConcurrentLinkedQueue` for cluster points
  - `AtomicInteger` for shared counters
  - Separate array ranges for each thread

### 2. **Work Splitting (Divide & Conquer)**
- Recursively split array into smaller chunks
- Each chunk processed by different thread
- Threshold prevents excessive splitting

### 3. **Fork/Join Pattern**
```java
if (small_enough) {
    process_directly();
} else {
    split_into_subtasks();
    fork_subtasks();
    join_subtasks();
}
```

### 4. **Thread Pool Management**
- Create once, reuse for all iterations
- Clean up with `shutdown()` when done
- Prevents thread creation overhead in loop

---

## Common Threading Mistakes (AVOIDED in this implementation)

### ❌ Mistake 1: Using ArrayList
```java
// WRONG - Race condition!
Cluster cluster = new Cluster(dimension, new ArrayList<>());
// Multiple threads calling addPoint() → data corruption
```

### ✅ Fixed with ConcurrentLinkedQueue
```java
// CORRECT
Cluster cluster = new Cluster(dimension, new ConcurrentLinkedQueue<>());
```

---

### ❌ Mistake 2: Using regular int
```java
// WRONG - Lost updates!
int numChanges = 0;  // Thread 1 and 2 both read 0
numChanges++;        // Both write 1 (should be 2!)
```

### ✅ Fixed with AtomicInteger
```java
// CORRECT
AtomicInteger numChanges = new AtomicInteger(0);
numChanges.incrementAndGet();  // Atomic operation
```

---

### ❌ Mistake 3: Creating ForkJoinPool in loop
```java
// WRONG - Creates new threads every iteration!
while (change) {
    ForkJoinPool pool = new ForkJoinPool();  // Expensive!
    // ... use pool
    pool.shutdown();
}
```

### ✅ Fixed by reusing pool
```java
// CORRECT
ForkJoinPool pool = new ForkJoinPool();  // Create once
while (change) {
    // ... reuse pool
}
pool.shutdown();  // Clean up once at end
```

---

## Conclusion

The parallel implementation achieves speedup by:
1. **Dividing** point assignments across threads
2. **Conquering** each chunk independently
3. **Combining** results using thread-safe operations
4. **Reusing** thread pool across iterations

This demonstrates the power of the Fork/Join framework for **data-parallel** algorithms where independent work can be distributed across multiple CPU cores.
