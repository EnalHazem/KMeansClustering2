package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.atomic.AtomicInteger;

import com.javferna.packtpub.mastering.kmeans.common.*;


public class KMeansParallel {

    /**
     * ORIGINAL METHOD: Static calculate for benchmarking (no GUI updates)
     * Kept unchanged for backward compatibility with KMeansExperiment
     */
    public static Cluster[] calculate(Point[] points, KMeansConfig config) {
        Cluster[] clusters = new Cluster[config.getK()];
        Random random = new Random(config.getSeed());

        // Use ConcurrentLinkedQueue for thread safety
        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ConcurrentLinkedQueue<>());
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

        pool.shutdown(); // best for performance to make sure not to have zombie threads
        return clusters;
    }

    /**
     * NEW METHOD: Calculate with real-time GUI callback support
     * This version calls the listener after each iteration for visualization
     *
     * @param points The data points to cluster
     * @param config Configuration for K-means
     * @param listener Callback for iteration updates (can be null)
     * @return Final clusters
     */
    public static Cluster[] calculateWithListener(Point[] points, KMeansConfig config,
                                                  IterationListener listener) {
        Cluster[] clusters = new Cluster[config.getK()];
        Random random = new Random(config.getSeed());

        // Use ConcurrentLinkedQueue for thread safety
        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ConcurrentLinkedQueue<>());
            clusters[i].initialize(random);
        }

        boolean change = true;
        ForkJoinPool pool = new ForkJoinPool();
        int numSteps = 0;

        while (change && numSteps < config.getMaxIterations()) {
            // Assignment step (parallel)
            change = assignment(clusters, points, config.getThreshold(), pool);

            // Update step (parallel)
            update(clusters, config.getThreshold(), pool);

            numSteps++;

            // NEW: Callback for GUI visualization
            if (listener != null) {
                // Calculate SSE for this iteration
                double sse = calculateSSE(clusters);

                // Create a snapshot to avoid race conditions
                // (GUI thread will read this while we continue computing)
                Cluster[] clusterSnapshot = clusters.clone();

                // Notify listener (GUI will update on EDT)
                listener.onIterationComplete(clusterSnapshot, numSteps, sse);
            }
        }

        pool.shutdown();
        return clusters;
    }

    /**
     * Helper method: Calculate Sum of Squared Errors
     * Used for GUI display and correctness verification
     */
    private static double calculateSSE(Cluster[] clusters) {
        double sse = 0.0;

        for (Cluster cluster : clusters) {
            for (Point point : cluster.getPoints()) {
                double distance = DistanceMeasurer.euclideanDistance(
                        point.getPoint(),
                        cluster.getCentroid()
                );
                sse += distance * distance;
            }
        }

        return sse;
    }

    /**
     * Assignment step: Assign each point to nearest cluster (parallel)
     */
    private static boolean assignment(Cluster[] clusters, Point[] points, int maxSize, ForkJoinPool pool) {
        for (Cluster cluster : clusters) {
            cluster.clearClusters();
        }

        AtomicInteger numChanges = new AtomicInteger(0);
        AssignmentTask task = new AssignmentTask(clusters, points, 0, points.length, numChanges, maxSize);

        // pool executes and waits for threads to finish
        pool.execute(task);
        task.join();

        return numChanges.get() > 0;
    }

    /**
     * Update step: Recalculate centroids (parallel)
     */
    private static void update(Cluster[] clusters, int maxSize, ForkJoinPool pool) {
        UpdateTask task = new UpdateTask(clusters, 0, clusters.length, maxSize);
        pool.execute(task);
        task.join();
    }
}