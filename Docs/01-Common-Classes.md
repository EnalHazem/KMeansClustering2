# Common Classes Documentation

This document explains the foundational data structures used throughout the K-Means clustering implementation.

---

## 1. Point.java

**Location**: [common/Point.java](../src/com/javferna/packtpub/mastering/kmeans/common/Point.java)

**Purpose**: Represents a data point (mall customer) in 2D space.

### Key Components:
- **`Coordinate[] data`**: Array holding the point's coordinates (income and spending score)
- **`String name`**: Customer identifier (used for testing/debugging)
- **`Cluster cluster`**: Reference to the cluster this point belongs to
- **`int guiClusterIndex`**: Index for GUI visualization (bonus feature)

### Key Methods:
```java
public boolean setCluster(Cluster cluster)
```
- Assigns the point to a cluster
- **Returns**: `true` if the point changed clusters, `false` if it's already in that cluster
- This is crucial for detecting convergence in the K-Means algorithm

### Role in Algorithm:
Points are the raw data being clustered. Each point starts without a cluster assignment and gets reassigned to the nearest cluster centroid during each iteration.

---

## 2. Coordinate.java

**Location**: [common/Coordinate.java](../src/com/javferna/packtpub/mastering/kmeans/common/Coordinate.java)

**Purpose**: Represents a single dimensional value (x or y coordinate).

### Key Components:
- **`int index`**: The dimension index (0 for x/income, 1 for y/score)
- **`double value`**: The actual coordinate value

### Key Methods:
```java
public int compareTo(Coordinate o)
```
- Implements `Comparable` interface
- Ensures x coordinates are compared with x, and y with y
- Compares based on `index`, not `value`

### Role in Algorithm:
Coordinate objects are building blocks of Points. They maintain dimensional information to ensure proper distance calculations.

---

## 3. Cluster.java

**Location**: [common/Cluster.java](../src/com/javferna/packtpub/mastering/kmeans/common/Cluster.java)

**Purpose**: Represents a cluster containing a centroid and its assigned points.

### Key Components:
- **`double[] centroid`**: The cluster's center point (mean of all points in cluster)
- **`Collection<Point> points`**: All points currently assigned to this cluster
  - In **serial** version: Uses `ArrayList`
  - In **parallel** version: Uses `ConcurrentLinkedQueue` for thread safety

### Key Methods:

#### `void initialize(Random random)`
- Randomly initializes the centroid coordinates (0-100 range)
- Uses a seeded random generator for reproducibility

#### `void calculateCentroid()`
- Recalculates the centroid as the mean of all assigned points
- **Algorithm**:
  1. Sum all coordinate values across all points
  2. Divide by the number of points
  3. Store result in `centroid` array

#### `void clearClusters()`
- Removes all points from the cluster
- Called at the start of each iteration before reassignment

### Role in Algorithm:
Clusters are the output of K-Means. They evolve over iterations as:
1. Points are assigned to nearest centroid (Assignment phase)
2. Centroids are recalculated based on assigned points (Update phase)

---

## 4. DataSetLoader.java

**Location**: [common/DataSetLoader.java](../src/com/javferna/packtpub/mastering/kmeans/common/DataSetLoader.java)

**Purpose**: Loads customer data from CSV file into Point objects.

### Key Methods:

#### `static Point[] load(Path path)`
- Reads CSV file and converts each row to a Point object
- Skips the header row
- Handles malformed data gracefully (logs warnings and continues)
- **Returns**: Array of valid Point objects
- **Throws**: `IOException` if no valid data points are found

#### `private static Point processItem(String line)`
- Parses a single CSV line
- **CSV Format**: `CustomerID,Gender,Age,Income,SpendingScore`
- **Extracts**: Only columns 4 and 5 (Income and SpendingScore)
- Validates numeric values (rejects NaN, Infinity, empty values)
- **Returns**: Point object with 2 Coordinates, or `null` if invalid

### Data Validation:
- Checks for empty/null lines
- Validates minimum column count (5 columns required)
- Validates numeric parsing
- Rejects NaN and Infinity values
- Reports number of skipped lines

### Role in Algorithm:
This is the entry point for data. It transforms raw CSV data into structured Point objects that the algorithm can process.

---

## 5. DistanceMeasurer.java

**Location**: [common/DistanceMeasurer.java](../src/com/javferna/packtpub/mastering/kmeans/common/DistanceMeasurer.java)

**Purpose**: Calculates Euclidean distance between a point and a centroid.

### Key Method:

#### `static double euclideanDistance(Coordinate[] coordinates, double[] centroid)`
- Computes the Euclidean distance using the formula:
  ```
  distance = √(Σ(coordinate[i] - centroid[i])²)
  ```

### Algorithm Details:
1. For each dimension in the centroid:
   - If the point has a coordinate at that index: calculate squared difference
   - If the point is missing that dimension: use centroid value squared
2. Sum all squared differences
3. Return the square root

### Performance Consideration:
**This is the most computationally intensive operation in the entire project.**

The distance calculation is performed:
- For every point
- Against every centroid
- In every iteration

**Example**: With 200 points, 3 clusters, and 10 iterations:
- Total distance calculations: 200 × 3 × 10 = **6,000 calculations**

This is why parallelizing this operation provides significant performance benefits.

### Role in Algorithm:
Distance calculation is the core of the Assignment phase. Each point must find its nearest centroid by comparing distances to all centroids.

---

## Data Flow Summary

```
CSV File
   ↓
DataSetLoader.load()
   ↓
Point[] (array of data points)
   ↓
K-Means Algorithm
   ↓
   ├→ Assignment Phase: Use DistanceMeasurer to find nearest Cluster
   └→ Update Phase: Recalculate Cluster.centroid
   ↓
Converged Cluster[] (final clustering result)
```

---

## Thread Safety Notes

### Serial Version:
- All collections use standard Java classes (ArrayList)
- No thread safety needed

### Parallel Version:
- **Cluster** uses `ConcurrentLinkedQueue` instead of `ArrayList`
- **Point assignments** are thread-safe because each thread works on different points
- **AtomicInteger** used for counting changes across threads
