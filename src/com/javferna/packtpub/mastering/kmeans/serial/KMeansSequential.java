package com.javferna.packtpub.mastering.kmeans.serial;

import java.util.ArrayList;
import java.util.Random;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;
import com.javferna.packtpub.mastering.kmeans.common.Point;

// K-Means single thread
public class KMeansSequential {

    //maestro
    public static Cluster[] calculate(Point[] points, KMeansConfig config) {
        Cluster[] clusters = new Cluster[config.getK()]; //empty of array of Cluster objects based on config
        Random random = new Random(config.getSeed()); //pick random start positions for centroids
        //3alshan lama neegy ne3mel run yeshtaghal kol mara from same sate

        for (int i = 0; i < config.getK(); i++) {
            clusters[i] = new Cluster(config.getDimension(), new ArrayList<>());
            clusters[i].initialize(random);
        }

        boolean change = true;
        int numSteps = 0;

        while (change && numSteps < config.getMaxIterations()) { //while points are changing clusters we count numSteps
            change = assignment(clusters, points);
            update(clusters);
            numSteps++;
        }
        return clusters; //return array of cluster objects
    }

    //decides what point belongs to what cluster
    private static boolean assignment(Cluster[] clusters, Point[] points) {
        for (Cluster cluster : clusters) cluster.clearClusters();

        int numChanges = 0;
        for (Point point : points) {
            double minDistance = Double.MAX_VALUE; //sets minDistance to the closest thing to infinity
            Cluster selectedCluster = null;

            //loops 3la kol el centroids and measures the distance between them and a point and takes the min
            for (Cluster cluster : clusters) {
                double curDistance = DistanceMeasurer.euclideanDistance(point.getPoint(), cluster.getCentroid());
                if (curDistance < minDistance) {
                    minDistance = curDistance;
                    selectedCluster = cluster;
                }
            }
            selectedCluster.addPoint(point);
            if (point.setCluster(selectedCluster)) //if point was already in the cluster return fasle
                                                   // if it changed cluster return true and increment numChanges
                numChanges++;
        }
        return numChanges > 0;
    }

    //puts centroid exactly in the center of the cluster
    private static void update(Cluster[] clusters) {
        for (Cluster cluster : clusters) cluster.calculateCentroid();
    }
}