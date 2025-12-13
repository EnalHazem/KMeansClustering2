# K-Means Clustering Documentation

This folder contains comprehensive documentation for the K-Means Clustering project, covering both serial and parallel implementations.

---

## Documentation Structure

### [01-Common-Classes.md](01-Common-Classes.md)
**Core Data Structures**

Explains the foundational classes used throughout the project:
- **Point**: Represents a customer data point in 2D space
- **Coordinate**: Holds a single dimensional value (x or y)
- **Cluster**: Represents a cluster with centroid and assigned points
- **DataSetLoader**: Loads customer data from CSV files
- **DistanceMeasurer**: Calculates Euclidean distance (the performance bottleneck)

**Read this first** to understand the basic building blocks.

---

### [02-Serial-Implementation.md](02-Serial-Implementation.md)
**Single-Threaded K-Means**

Covers the sequential implementation:
- **KMeansSequential**: The core K-Means algorithm (single thread)
  - Initialization phase
  - Assignment phase (finding nearest centroid)
  - Update phase (recalculating centroids)
  - Convergence detection
- **SerialMain**: Entry point with timing and quality metrics
- **SSE Calculation**: Sum of Squared Errors metric

**Read this second** to understand the algorithm flow before diving into parallelization.

---

### [03-Parallel-Implementation-Threading.md](03-Parallel-Implementation-Threading.md)
**Multi-Threaded K-Means with Detailed Thread Analysis**

Comprehensive coverage of the parallel implementation:
- **KMeansParallel**: Parallel version using Fork/Join framework
  - Thread pool management
  - Thread-safe data structures (ConcurrentLinkedQueue, AtomicInteger)
- **AssignmentTask**: Recursive parallel point assignment
  - Fork/Join pattern explained
  - Work splitting with threshold
  - Thread execution tree diagrams
  - Thread safety mechanisms
- **UpdateTask**: Parallel centroid recalculation
- **KMeansExperiment**: Performance testing and analysis
  - Verification (Serial vs Parallel)
  - Threshold tuning
  - Multiple restarts optimization

**Read this third** for in-depth understanding of parallel programming concepts.

Includes:
- Visual thread execution diagrams
- Performance comparisons
- Common threading mistakes and solutions
- Detailed explanations of Fork/Join framework

---

## Quick Reference

### File Dependencies

```
Common Classes (Data Structures)
    ↓
Serial Implementation (Single Thread)
    ↓
Parallel Implementation (Multi-Thread)
```

---

### Class Hierarchy

```
Common Layer:
├── Point.java (Data point)
├── Coordinate.java (Dimension value)
├── Cluster.java (Cluster container)
├── DataSetLoader.java (CSV reader)
├── DistanceMeasurer.java (Distance calculator)
└── KMeansConfig.java (Configuration object)

Serial Layer:
├── KMeansSequential.java (Algorithm)
└── SerialMain.java (Entry point)

Parallel Layer:
├── KMeansParallel.java (Parallel algorithm)
├── AssignmentTask.java (Parallel assignment)
├── UpdateTask.java (Parallel update)
└── KMeansExperiment.java (Testing & benchmarking)
```

---

### Key Threading Concepts

| Concept | Description | Used In |
|---------|-------------|---------|
| **ForkJoinPool** | Thread pool manager | KMeansParallel |
| **RecursiveAction** | Task without return value | AssignmentTask, UpdateTask |
| **ConcurrentLinkedQueue** | Thread-safe collection | Cluster (parallel version) |
| **AtomicInteger** | Thread-safe counter | AssignmentTask |
| **invokeAll()** | Fork and join subtasks | Both tasks |
| **Threshold** | Work splitting decision point | Both tasks |

---

### Algorithm Flow Comparison

#### Serial Flow:
```
Initialize clusters
↓
While not converged:
  │
  ├─ Assignment (Sequential)
  │  └─ For each point:
  │     └─ Find nearest centroid
  │
  └─ Update (Sequential)
     └─ For each cluster:
        └─ Recalculate centroid
```

#### Parallel Flow:
```
Initialize clusters
Create ForkJoinPool
↓
While not converged:
  │
  ├─ Assignment (Parallel)
  │  ├─ Split points array
  │  ├─ Fork tasks to threads
  │  ├─ Each thread: find nearest centroids
  │  └─ Join results
  │
  └─ Update (Parallel)
     ├─ Split clusters array
     ├─ Fork tasks to threads
     ├─ Each thread: recalculate centroids
     └─ Join results
↓
Shutdown thread pool
```

---

## Performance Summary

### Typical Results (4-core CPU, 200 points, 3 clusters):

| Metric | Serial | Parallel | Speedup |
|--------|--------|----------|---------|
| **Execution Time** | 45ms | 18ms | 2.5× |
| **CPU Utilization** | 25% (1 core) | 80%+ (4 cores) | - |
| **SSE (Quality)** | 44448.23 | 44448.23 | Same |

### Speedup Factors:
- **Dataset size**: Larger datasets → better speedup
- **Number of cores**: More cores → potentially faster
- **Threshold setting**: Optimal threshold = balanced parallelism
- **Overhead**: Thread management reduces theoretical max speedup

---

## Understanding the Code

### Recommended Reading Order:

1. **Start here**: [01-Common-Classes.md](01-Common-Classes.md)
   - Learn the data structures
   - Understand Point, Cluster, Coordinate

2. **Then read**: [02-Serial-Implementation.md](02-Serial-Implementation.md)
   - Understand K-Means algorithm
   - Follow Assignment and Update phases

3. **Finally read**: [03-Parallel-Implementation-Threading.md](03-Parallel-Implementation-Threading.md)
   - See how parallelization works
   - Understand Fork/Join framework
   - Learn thread safety concepts

---

### For Different Audiences:

#### **Beginners** (Learning K-Means):
- Read: [01-Common-Classes.md](01-Common-Classes.md) + [02-Serial-Implementation.md](02-Serial-Implementation.md)
- Focus on algorithm flow and data structures
- Skip threading details initially

#### **Intermediate** (Learning Parallel Programming):
- Read all three documents in order
- Pay attention to thread safety sections
- Study the visual diagrams in parallel implementation

#### **Advanced** (Performance Optimization):
- Focus on: [03-Parallel-Implementation-Threading.md](03-Parallel-Implementation-Threading.md)
- Study threshold tuning
- Analyze performance comparisons
- Review Fork/Join patterns

---

## Key Takeaways

### What Makes This Parallel?
1. **Work Division**: Points array split among threads
2. **Independent Processing**: Each thread works on different data
3. **Thread-Safe Combining**: Results merged using concurrent data structures

### Why Fork/Join Framework?
- **Automatic load balancing**: Framework distributes work efficiently
- **Work stealing**: Idle threads help busy threads
- **Recursive decomposition**: Natural fit for divide-and-conquer algorithms

### Critical Success Factors:
1. **Thread-safe collections**: ConcurrentLinkedQueue prevents race conditions
2. **Atomic operations**: AtomicInteger for safe counter updates
3. **Proper threshold**: Balances parallelism vs overhead
4. **Pool reuse**: Create thread pool once, use many times

---

## Common Questions

### Q: Why not 4× speedup on 4 cores?
**A**: Overhead from thread management, synchronization, and non-parallelizable code (Amdahl's Law).

### Q: When should I use parallel version?
**A**: For large datasets (1000+ points) or many clusters. Small datasets don't benefit much.

### Q: What's the optimal threshold?
**A**: Depends on dataset size and CPU. Run Part 2 of KMeansExperiment to tune.

### Q: Why reload data between runs?
**A**: Running K-Means modifies Point objects (cluster assignment). Fresh data ensures fair comparison.

### Q: Can I use more threads than CPU cores?
**A**: ForkJoinPool defaults to core count. Creating more threads doesn't help (context switching overhead).

---

## Further Exploration

### To Run the Code:
```bash
# Serial version
java com.javferna.packtpub.mastering.kmeans.serial.SerialMain

# Parallel experiment
java com.javferna.packtpub.mastering.kmeans.concurrent.KMeansExperiment
```

### To Modify:
- **Change cluster count**: Modify `k` parameter in KMeansConfig
- **Adjust threshold**: Modify `threshold` parameter
- **Use different dataset**: Change path in DataSetLoader.load()

### To Experiment:
- Try different threshold values (10, 50, 100, 500, 1000)
- Run with different CPU core counts
- Test with larger datasets
- Compare multiple random seeds

---

## Project Structure

```
KMeansClustering2/
├── data/
│   └── mall_customers.csv
├── src/com/javferna/packtpub/mastering/kmeans/
│   ├── common/
│   │   ├── Point.java
│   │   ├── Coordinate.java
│   │   ├── Cluster.java
│   │   ├── DataSetLoader.java
│   │   ├── DistanceMeasurer.java
│   │   └── KMeansConfig.java
│   ├── serial/
│   │   ├── KMeansSequential.java
│   │   └── SerialMain.java
│   └── concurrent/
│       ├── KMeansParallel.java
│       ├── AssignmentTask.java
│       ├── UpdateTask.java
│       └── KMeansExperiment.java
└── Docs/
    ├── README.md (this file)
    ├── 01-Common-Classes.md
    ├── 02-Serial-Implementation.md
    └── 03-Parallel-Implementation-Threading.md
```

---

## Credits

This documentation explains the K-Means clustering implementation with a focus on parallel programming using Java's Fork/Join framework.

**Technologies Used**:
- Java Fork/Join Framework
- ConcurrentLinkedQueue
- AtomicInteger
- RecursiveAction

**Algorithm**: K-Means Clustering (Lloyd's Algorithm)

**Dataset**: Mall Customer Segmentation Data (200 customers, 2D features)

---

## Need Help?

- **Algorithm questions**: Start with [02-Serial-Implementation.md](02-Serial-Implementation.md)
- **Threading questions**: Read [03-Parallel-Implementation-Threading.md](03-Parallel-Implementation-Threading.md)
- **Data structure questions**: Check [01-Common-Classes.md](01-Common-Classes.md)

**Happy Learning!** 🚀
