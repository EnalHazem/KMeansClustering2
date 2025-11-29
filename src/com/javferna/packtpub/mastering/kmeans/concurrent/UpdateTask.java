package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.util.concurrent.RecursiveAction;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;

//zay el AssignmentTask bas el far2 loop 3la clusters badal el loops
public class UpdateTask extends RecursiveAction {
    private Cluster[] clusters;
    private int start, end, maxSize;

    public UpdateTask(Cluster[] clusters, int start, int end, int maxSize) {
        this.clusters = clusters;
        this.start = start;
        this.end = end;
        this.maxSize = maxSize;
    }

    @Override
    protected void compute() {
        if (end - start <= maxSize) {
            for (int i = start; i < end; i++) clusters[i].calculateCentroid();
        } else {
            int mid = (start + end) / 2;
            UpdateTask task1 = new UpdateTask(clusters, start, mid, maxSize);
            UpdateTask task2 = new UpdateTask(clusters, start, mid, maxSize);

            invokeAll(task1,task2);
        }
    }
}