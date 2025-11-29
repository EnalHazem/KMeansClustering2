package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Collectors;

import com.javferna.packtpub.mastering.kmeans.common.*;
import com.javferna.packtpub.mastering.kmeans.common.Point;

public class ConcurrentMain {

	public static void main(String[] args) throws IOException {


		
		Path pathPoints = Paths.get("data/mall_customers.csv");
		Point[] points = DataSetLoader.load(pathPoints);
		System.out.println("Points Size: "+ points.length);


        KMeansConfig mainConfig = new KMeansConfig(3, 2, 150, 100, 100, 0.0001);

		Date start = new Date();

	    Cluster[] clusters = KMeansParallel.calculate(points, mainConfig);

        Date end = new Date();

        System.out.println("Execution Time: " + (end.getTime() - start.getTime()));
        System.out.println("SSE: " + calculateSSE(clusters));



		System.out.println(
				Arrays.stream(clusters).map(Cluster::getPointCount).sorted(Comparator.reverseOrder())
						.map(Object::toString).collect(Collectors.joining(", ", "Cluster sizes: ", "")));

	}

    // Add this method
    public static double calculateSSE(Cluster[] clusters) {
        double sse = 0;
        for (Cluster cluster : clusters) {
            for (Point doc : cluster.getPoints()) {
                // Calculate distance from doc to centroid
                double dist = DistanceMeasurer
                        .euclideanDistance(doc.getPoint(), cluster.getCentroid());
                sse += (dist * dist); // Square it!
            }
        }
        return sse;
    }




}
