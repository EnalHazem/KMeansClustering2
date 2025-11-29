package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.util.concurrent.RecursiveAction;
import java.util.concurrent.atomic.AtomicInteger;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;
import com.javferna.packtpub.mastering.kmeans.common.Point;

//the class that does RecursiveAction
public class AssignmentTask extends RecursiveAction {
    private Cluster[] clusters;
    private Point[] points;
    private int start, end, maxSize;
    private AtomicInteger numChanges;

    public AssignmentTask(Cluster[] clusters, Point[] points, int start, int end, AtomicInteger numChanges, int maxSize) {
        this.clusters = clusters;
        this.points = points;
        this.start = start;
        this.end = end;
        this.numChanges = numChanges;
        this.maxSize = maxSize;
    }

    @Override
    protected void compute() {
        //checks threshold
        if (end - start <= maxSize) {
            //run sequential logic
            for (int i = start; i < end; i++) {
                Point point = points[i];
                double minDistance = Double.MAX_VALUE;
                Cluster selectedCluster = null;

                for (Cluster cluster : clusters) {
                    double curDistance = DistanceMeasurer.euclideanDistance(point.getPoint(), cluster.getCentroid());
                    if (curDistance < minDistance) {
                        minDistance = curDistance;
                        selectedCluster = cluster;
                    }
                }
                selectedCluster.addPoint(point);
                if (point.setCluster(selectedCluster)) numChanges.incrementAndGet();
            }
        } else {
            //recursion step / divide tasks(fork tasks)
            int mid = (start + end) / 2;
            AssignmentTask task1 = new AssignmentTask(clusters, points, start, mid, numChanges, maxSize);
            AssignmentTask task2 = new AssignmentTask(clusters, points, start, mid, numChanges, maxSize);
            invokeAll(task1,task2);

        }
    }
}