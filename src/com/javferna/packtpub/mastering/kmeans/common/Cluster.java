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
}