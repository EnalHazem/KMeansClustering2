package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicInteger;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.Point;

public class KMeansParallel {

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
        pool.shutdown(); //best for performance to make sure not to have zombie threads
        return clusters;
    }

    private static boolean assignment(Cluster[] clusters, Point[] points, int maxSize, ForkJoinPool pool) {
        for (Cluster cluster : clusters) cluster.clearClusters();
        AtomicInteger numChanges = new AtomicInteger(0);
        AssignmentTask task = new AssignmentTask(clusters, points, 0, points.length, numChanges, maxSize);
        //pool executes and waits for threads to finish
        pool.execute(task);
        task.join();
        return numChanges.get() > 0;
    }

    private static void update(Cluster[] clusters, int maxSize, ForkJoinPool pool) {
        UpdateTask task = new UpdateTask(clusters, 0, clusters.length, maxSize);
        pool.execute(task);
        task.join();
    }
}
