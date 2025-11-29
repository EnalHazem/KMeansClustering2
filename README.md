# Parallel K-Means Clustering with Java Fork/Join 🚀

## 📌 Project Overview
This project implements the **K-Means Clustering Algorithm** to group "Mall Customer" data based on **Annual Income** and **Spending Score**.

The core objective is to demonstrate **High-Performance Computing (HPC)** concepts by comparing a standard **Sequential** implementation against an optimized **Parallel** implementation using the **Java Fork/Join Framework**.

## ✨ Key Features
* **Parallel Processing:** Utilizes `RecursiveAction` and `ForkJoinPool` to parallelize the computationally intensive "Assignment" phase.
* **Thread Safety:** Implements `ConcurrentLinkedQueue` and `AtomicInteger` to prevent race conditions during concurrent cluster assignments.
* **Performance Tuning:** Includes an experimental harness to test different "Threshold" values for optimal task granularity.
* **Correctness Verification:** Automatically verifies that Parallel SSE (Sum of Squared Errors) matches Sequential SSE to within 5% tolerance.
* **GUI Visualization:** A real-time Java Swing application to visualize centroids converging on data clusters.
* **Optimization:** Includes a "Multiple Random Restarts" feature to avoid local minima and find the global best cluster configuration.

## 📂 Project Structure
The code is architected into three main packages to ensure separation of concerns:

```text
src/com/javferna/packtpub/mastering/kmeans/
├── common/             # Shared Data Structures
│   ├── KMeansConfig.java    // Configuration DTO
│   └── data/
│       ├── Point.java       // 2D Data Representation
│       ├── Cluster.java     // Thread-Safe Cluster Container
│       └── DataSetLoader.java // CSV Parser
├── serial/             # Baseline Implementation
│   └── KMeansSequential.java // Single-threaded Logic
└── concurrent/         # Optimized Implementation
    ├── AssignmentTask.java   // The Parallel Worker (RecursiveAction)
    ├── KMeansParallel.java   // ForkJoinPool Manager
    ├── KMeansExperiment.java // Main Benchmark Runner
    └── KMeansVisualizer.java // Bonus GUI

🛠️ Prerequisites
Java JDK 8 or higher (Java 9+ recommended for Fork/Join optimizations).

IntelliJ IDEA (or Eclipse/NetBeans).

Git.

🚀 How to Run
1. The Main Experiment (Benchmarks & Verification)
To see the comparison between Sequential and Parallel performance, along with the correctness check and threshold tuning:

Open src/.../concurrent/KMeansExperiment.java.

Run the main method.

Output: You will see the Execution Time, SSE Comparison (Pass/Fail), and the "Best of 10" runs.

2. The GUI Visualizer (Bonus)
To watch the algorithm work in real-time:

Open src/.../concurrent/KMeansVisualizer.java.

Run the main method.

Click "Start Animation".

Watch the centroids (X marks) move to the center of the colored clusters.

📊 Performance Analysis
Our experiments yielded the following insights:

Small Data (N=1,000): Parallel execution is slower due to thread management overhead (context switching).

Large Data (N=100,000): Parallel execution achieves a speedup of approximately 1.25x, validating the efficiency of the Fork/Join framework for large workloads.

Synchronization: The cost of using ConcurrentLinkedQueue is significant but necessary to ensure 100% thread safety without using blocking locks.
