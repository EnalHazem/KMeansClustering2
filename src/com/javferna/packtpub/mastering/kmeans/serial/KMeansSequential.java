package com.javferna.packtpub.mastering.kmeans.serial;

import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;
import com.javferna.packtpub.mastering.kmeans.common.IKMeansAlgorithm;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Point;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class KMeansSequential implements IKMeansAlgorithm {

    private Cluster[] clusters;
    private Point[] points;
    private KMeansConfig config;
    private int numSteps = 0;

    @Override
    public void initialize(Point[] points, KMeansConfig config) {
        this.config = config;
        this.points = points;
        this.clusters = new Cluster[config.getK()];
        Random random = new Random(config.getSeed());

        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ArrayList<>());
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

    private boolean assignment() {
        for (Cluster cluster : clusters) {
            cluster.clearClusters();
        }

        int numChanges = 0;
        for (Point point : points) {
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
            if (point.setCluster(selectedCluster)) {
                numChanges++;
            }
        }
        return numChanges > 0;
    }

    private void update() {
        for (Cluster cluster : clusters) {
            cluster.calculateCentroid();
        }
    }
}
