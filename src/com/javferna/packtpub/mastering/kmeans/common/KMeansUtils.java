package com.javferna.packtpub.mastering.kmeans.common;

public final class KMeansUtils {

    private KMeansUtils() {
        // Private constructor to prevent instantiation
    }

    /**
     * Calculates the Sum of Squared Errors (SSE) for a given set of clusters.
     * SSE is a measure of how close the points in a cluster are to the cluster's centroid.
     * @param clusters The array of clusters to evaluate.
     * @return The total Sum of Squared Errors.
     */
    public static double calculateSSE(Cluster[] clusters) {
        double sse = 0;
        for (Cluster cluster : clusters) {
            for (Point p : cluster.getPoints()) {
                double dist = DistanceMeasurer.euclideanDistance(p.getPoint(), cluster.getCentroid());
                sse += (dist * dist); // Square the distance and add to total
            }
        }
        return sse;
    }
}
