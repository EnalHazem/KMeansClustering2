package com.javferna.packtpub.mastering.kmeans.concurrent;

import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.IKMeansAlgorithm;

import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Point;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicInteger;

public class KMeansParallel implements IKMeansAlgorithm {

    private Cluster[] clusters;
    private Point[] points;
    private KMeansConfig config;
    private int numSteps = 0;
    private ForkJoinPool pool;

    @Override
    public void initialize(Point[] points, KMeansConfig config) {
        this.config = config;
        this.points = points;
        this.clusters = new Cluster[config.getK()];
        this.pool = new ForkJoinPool();
        Random random = new Random(config.getSeed());

        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ConcurrentLinkedQueue<>());
            clusters[i].initialize(random);
        }
    }

    @Override
    public boolean step() {
        if (numSteps < config.getMaxIterations()) {
            boolean change = assignment();
            update();
            numSteps++;
            return change;
        }
        return false;
    }

    @Override
    public List<Cluster> getClusters() {
        return Arrays.asList(clusters);
    }

    public void shutdown() {
        if (pool != null) {
            pool.shutdown();
        }
    }

    private boolean assignment() {
        for (Cluster cluster : clusters) {
            cluster.clearClusters();
        }
        AtomicInteger numChanges = new AtomicInteger(0);
        AssignmentTask task = new AssignmentTask(clusters, points, 0, points.length, numChanges, config.getThreshold());
        pool.invoke(task);
        return numChanges.get() > 0;
    }

    private void update() {
        UpdateTask task = new UpdateTask(clusters, 0, clusters.length, config.getThreshold());
        pool.invoke(task);
    }
}
