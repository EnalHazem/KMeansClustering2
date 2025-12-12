# How to Run the K-Means Clustering Project

## Prerequisites
- Java JDK 11 or higher installed
- Dataset file: `data/mall_customers.csv` (already included)

## Compilation

Navigate to the project root directory and compile all Java files:

```bash
javac -d bin -sourcepath src src/GUI/KMeansVisualizer.java src/com/javferna/packtpub/mastering/kmeans/concurrent/ConcurrentMain.java
```

## Running the GUI Application

To launch the interactive K-Means visualization:

```bash
java -cp bin GUI.KMeansVisualizer
```

**GUI Features:**
- Click **"Start Animation"** to watch the clustering algorithm in action
- Click **"Reset / New Random Seed"** to reinitialize with different starting centroids
- The visualization shows data points colored by cluster assignment
- Black X marks represent cluster centroids

## Running the Concurrent (Parallel) Version

To run the parallel K-Means implementation (command-line):

```bash
java -cp bin com.javferna.packtpub.mastering.kmeans.concurrent.ConcurrentMain
```

This will output:
- Number of data points loaded
- Execution time (milliseconds)
- Sum of Squared Errors (SSE)
- Cluster sizes

## Running the Serial Version

To compare with the sequential implementation:

```bash
java -cp bin com.javferna.packtpub.mastering.kmeans.serial.SerialMain
```

## Generating New Dataset (Optional)

To generate a fresh dataset with custom size:

```bash
java -cp bin DataSetGenerator
```

Edit the `rowCount` variable in `DataSetGenerator.java` to change the dataset size.
