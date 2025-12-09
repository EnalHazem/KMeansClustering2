package com.javferna.packtpub.mastering.kmeans.serial;

import java.util.ArrayList;
import java.util.Random;

import com.javferna.packtpub.mastering.kmeans.common.*;

// K-Means single thread
public class KMeansSequential {

    /**
     * ORIGINAL METHOD: maestro - unchanged for backward compatibility
     * Used by KMeansExperiment and other existing code
     */
    public static Cluster[] calculate(Point[] points, KMeansConfig config) {
        Cluster[] clusters = new Cluster[config.getK()]; // empty array of Cluster objects based on config
        Random random = new Random(config.getSeed()); // pick random start positions for centroids
        // 3alshan lama neegy ne3mel run yeshtaghal kol mara from same state

        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ArrayList<>());
            clusters[i].initialize(random);
        }

        boolean change = true;
        int numSteps = 0;

        while (change && numSteps < config.getMaxIterations()) { // while points are changing clusters we count numSteps
            change = assignment(clusters, points);
            update(clusters);
            numSteps++;
        }

        return clusters; // return array of cluster objects
    }

    /**
     * NEW METHOD: Calculate with real-time GUI callback support
     * Same logic as calculate() but calls listener after each iteration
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

        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ArrayList<>());
            clusters[i].initialize(random);
        }

        boolean change = true;
        int numSteps = 0;

        while (change && numSteps < config.getMaxIterations()) {
            change = assignment(clusters, points);
            update(clusters);
            numSteps++;

            // NEW: Callback for GUI visualization
            if (listener != null) {
                // Calculate SSE for this iteration
                double sse = calculateSSE(clusters);

                // Create a snapshot to avoid modifications during GUI rendering
                Cluster[] clusterSnapshot = clusters.clone();

                // Notify listener (GUI will update on EDT)
                listener.onIterationComplete(clusterSnapshot, numSteps, sse);
            }
        }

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
     * Decides what point belongs to what cluster
     */
    private static boolean assignment(Cluster[] clusters, Point[] points) {
        for (Cluster cluster : clusters) {
            cluster.clearClusters();
        }

        int numChanges = 0;

        for (Point point : points) {
            double minDistance = Double.MAX_VALUE; // sets minDistance to the closest thing to infinity
            Cluster selectedCluster = null;

            // loops 3la kol el centroids and measures the distance between them and a point and takes the min
            for (Cluster cluster : clusters) {
                double curDistance = DistanceMeasurer.euclideanDistance(point.getPoint(), cluster.getCentroid());
                if (curDistance < minDistance) {
                    minDistance = curDistance;
                    selectedCluster = cluster;
                }
            }

            selectedCluster.addPoint(point);

            if (point.setCluster(selectedCluster)) { // if point was already in the cluster return false
                // if it changed cluster return true and increment numChanges
                numChanges++;
            }
        }

        return numChanges > 0;
    }

    /**
     * Puts centroid exactly in the center of the cluster
     */
    private static void update(Cluster[] clusters) {
        for (Cluster cluster : clusters) {
            cluster.calculateCentroid();
        }
    }
}