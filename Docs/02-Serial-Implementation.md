# Serial Implementation Documentation

This document explains the single-threaded (sequential) K-Means implementation.

---

## 1. KMeansSequential.java

**Location**: [serial/KMeansSequential.java](../src/com/javferna/packtpub/mastering/kmeans/serial/KMeansSequential.java)

**Purpose**: Implements the K-Means clustering algorithm using a single thread.

---

### Main Method: `calculate()`

```java
public static Cluster[] calculate(Point[] points, KMeansConfig config)
```

**Parameters**:
- `Point[] points`: The dataset to cluster
- `KMeansConfig config`: Configuration object containing:
  - `k`: Number of clusters
  - `dimension`: Number of dimensions (2 for this project)
  - `seed`: Random seed for reproducibility
  - `maxIterations`: Maximum iterations before stopping

**Returns**: Array of `Cluster` objects with final assignments

**Algorithm Flow**:

#### 1. Initialization Phase
```java
Cluster[] clusters = new Cluster[config.getK()];
Random random = new Random(config.getSeed());

for (int i = 0; i < config.getK(); i++) {
    clusters[i] = new Cluster(config.getDimension(), new ArrayList<>());
    clusters[i].initialize(random);
}
```
- Creates K empty clusters
- Uses seeded random generator for reproducibility
- Initializes each centroid with random coordinates (0-100 range)

#### 2. Iteration Loop
```java
boolean change = true;
int numSteps = 0;

while (change && numSteps < config.getMaxIterations()) {
    change = assignment(clusters, points);
    update(clusters);
    numSteps++;
}
```
- Repeats until convergence or max iterations reached
- **Convergence**: When no points change clusters (`change = false`)
- Each iteration has two phases: Assignment and Update

---

### Assignment Phase: `assignment()`

```java
private static boolean assignment(Cluster[] clusters, Point[] points)
```

**Purpose**: Assign each point to its nearest cluster centroid.

**Algorithm**:

#### Step 1: Clear Previous Assignments
```java
for (Cluster cluster : clusters)
    cluster.clearClusters();
```
- Remove all points from all clusters
- Start fresh for this iteration

#### Step 2: Assign Each Point
```java
int numChanges = 0;
for (Point point : points) {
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

    // Assign point to nearest cluster
    selectedCluster.addPoint(point);
    if (point.setCluster(selectedCluster))
        numChanges++;
}
```

**For each point**:
1. Initialize `minDistance` to infinity
2. Loop through all K centroids
3. Calculate Euclidean distance to each centroid
4. Track the centroid with minimum distance
5. Assign point to that cluster
6. Count if the assignment changed from previous iteration

**Returns**: `true` if any point changed clusters, `false` if converged

**Complexity**: O(N × K × D) where:
- N = number of points
- K = number of clusters
- D = number of dimensions

---

### Update Phase: `update()`

```java
private static void update(Cluster[] clusters)
```

**Purpose**: Recalculate centroid positions based on assigned points.

**Algorithm**:
```java
for (Cluster cluster : clusters)
    cluster.calculateCentroid();
```

**For each cluster**:
1. Sum all coordinate values of assigned points
2. Divide by number of points to get mean
3. Update centroid to this mean position

**Complexity**: O(K × M × D) where:
- K = number of clusters
- M = average points per cluster (N/K)
- D = number of dimensions

---

## 2. SerialMain.java

**Location**: [serial/SerialMain.java](../src/com/javferna/packtpub/mastering/kmeans/serial/SerialMain.java)

**Purpose**: Entry point for running the serial K-Means algorithm.

---

### Main Method Flow

#### 1. Data Loading
```java
Path pathPoints = Paths.get("data/mall_customers.csv");
Point[] points = DataSetLoader.load(pathPoints);
System.out.println("Data Size: " + points.length);
```
- Loads customer data from CSV
- Prints dataset size for verification

#### 2. Configuration Setup
```java
KMeansConfig config = new KMeansConfig(
    3,      // k: 3 clusters
    2,      // dimension: 2D (Income, Score)
    150,    // seed: for reproducibility
    100,    // maxIterations: safety limit
    100,    // threshold: (not used in serial)
    0.0001  // tolerance: (not used in this version)
);
```

#### 3. Algorithm Execution with Timing
```java
Date start, end;
start = new Date();

Cluster[] clusters = KMeansSequential.calculate(points, config);

end = new Date();
```
- Records execution time in milliseconds
- Runs the K-Means algorithm

#### 4. Results Display
```java
System.out.println("Execution Time: " + (end.getTime() - start.getTime()));
System.out.println("SSE: " + calculateSSE(clusters));

System.out.println(
    Arrays.stream(clusters)
        .map(Cluster::getPointCount)
        .sorted(Comparator.reverseOrder())
        .map(Object::toString)
        .collect(Collectors.joining(", ", "Cluster sizes: ", ""))
);
```

**Output includes**:
- Execution time in milliseconds
- SSE (Sum of Squared Errors) - clustering quality metric
- Cluster sizes sorted in descending order

---

### Quality Metric: `calculateSSE()`

```java
public static double calculateSSE(Cluster[] clusters)
```

**Purpose**: Measures clustering quality. Lower SSE = better clustering.

**Algorithm**:
```java
double sse = 0;
for (Cluster cluster : clusters) {
    for (Point doc : cluster.getPoints()) {
        double dist = DistanceMeasurer.euclideanDistance(
            doc.getPoint(),
            cluster.getCentroid()
        );
        sse += (dist * dist);  // Square the distance
    }
}
return sse;
```

**SSE Formula**:
```
SSE = Σ(distance from point to its centroid)²
```

**What it means**:
- Measures how compact/tight the clusters are
- Lower SSE = points are closer to their centroids
- Used to compare different clustering results

---

## K-Means Algorithm Summary

### Complete Flow:

```
1. INITIALIZATION
   ├─ Create K empty clusters
   └─ Randomly initialize K centroids

2. ITERATION (repeat until convergence)
   │
   ├─ ASSIGNMENT PHASE
   │  ├─ Clear all cluster memberships
   │  ├─ For each point:
   │  │  ├─ Calculate distance to all centroids
   │  │  └─ Assign to nearest centroid
   │  └─ Track if any assignments changed
   │
   └─ UPDATE PHASE
      └─ For each cluster:
         └─ Recalculate centroid as mean of points

3. CONVERGENCE CHECK
   ├─ If no points changed clusters → DONE
   └─ If max iterations reached → DONE

4. RETURN final clusters
```

---

## Example Execution

**Sample Output**:
```
Data Size: 200
Execution Time: 45ms
SSE: 44448.23
Cluster sizes: 81, 77, 42
```

**Interpretation**:
- 200 customer data points loaded
- Algorithm took 45 milliseconds
- SSE value of 44,448.23 (lower is better)
- Cluster distribution: 81, 77, and 42 customers

---

## Performance Characteristics

### Time Complexity:
- **Per iteration**: O(N × K × D)
- **Total**: O(I × N × K × D) where I = number of iterations

### Typical Values for this Project:
- N = 200 points
- K = 3 clusters
- D = 2 dimensions
- I ≈ 10-20 iterations

### Bottleneck:
The **distance calculations** in the Assignment phase dominate execution time:
- 200 points × 3 clusters × 2 dimensions × 15 iterations
- = **18,000 distance calculations**

This is why parallelization provides significant speedup!

---

## Limitations of Serial Implementation

1. **Single Thread**: Uses only one CPU core
2. **No Parallelism**: Processes points sequentially
3. **Slower on Large Datasets**: Time increases linearly with data size
4. **Underutilized Hardware**: Modern CPUs have multiple cores sitting idle

**Solution**: Parallel implementation using Fork/Join framework (see next document)
