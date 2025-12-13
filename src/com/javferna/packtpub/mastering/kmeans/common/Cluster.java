package com.javferna.packtpub.mastering.kmeans.common;

import java.util.Arrays;
import java.util.Collection;
import java.util.Random;

public class Cluster {
    private double[] centroid;
    private Collection<Point> points;

    //in parallel this constructor uses ConcurrentLinkedQueue for thread safety
    public Cluster(int size, Collection<Point> points) {
        this.points = points;
        centroid = new double[size];
    }

    public void addPoint(Point point) { points.add(point); }
    public void clearClusters() { points.clear(); }
    public double[] getCentroid() { return centroid; }
    public Collection<Point> getPoints() { return points; }
    public int getPointCount() { return points.size(); }

    public void initialize(Random random) {
        for (int i = 0; i < centroid.length; i++) {
            centroid[i] = random.nextDouble() * 100; // Random 0-100 range
        }
    }

    public void calculateCentroid() {
        Arrays.fill(centroid, 0);
        if (points.isEmpty()) return;

        for (Point point : points) {
            for (Coordinate coord : point.getPoint()) {
                centroid[coord.getIndex()] += coord.getValue();
            }
        }
        for (int i = 0; i < centroid.length; i++) {
            centroid[i] /= points.size();
        }
    }

    public boolean updateCentroid() {
        // 1. SAFETY CHECK: Empty Cluster Handling
        // If no points were assigned to this cluster, we cannot calculate an average.
        // Returning 'false' keeps the centroid where it is and prevents a crash (NaN).
        if (points.isEmpty()) {
            return false;
        }

        // 2. RESET ACCUMULATORS
        double sumX = 0;
        double sumY = 0;

        // 3. SUM ALL POINTS (Thread-safe iteration over the Queue)
        for (Point p : points) {
            sumX += p.getPoint()[0].getValue();
            sumY += p.getPoint()[1].getValue();
        }

        // 4. CALCULATE AVERAGE (Mean)
        int size = points.size();
        double newX = sumX / size;
        double newY = sumY / size;

        // 5. CHECK CONVERGENCE (Did it move?)
        // We compare the new position against the old centroid position.
        // If the difference is tiny, we consider it "stable".
        double diffX = Math.abs(centroid[0] - newX);
        double diffY = Math.abs(centroid[1] - newY);

        // If the movement is extremely small, we say "No Change" (false)
        if (diffX < 0.0001 && diffY < 0.0001) {
            return false;
        }

        // 6. UPDATE THE CENTROID
        centroid[0] = newX;
        centroid[1] = newY;

        // Return true because the centroid actually moved
        return true;
    }
}
