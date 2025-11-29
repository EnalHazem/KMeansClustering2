package com.javferna.packtpub.mastering.kmeans.serial;

import com.javferna.packtpub.mastering.kmeans.common.*;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Collectors;

public class SerialMain {

	public static void main(String[] args) throws IOException {



		Path pathPoints = Paths.get("data/mall_customers.csv");
		Point[] points = DataSetLoader.load(pathPoints);
		System.out.println("Data Size: " + points.length);

		KMeansConfig config = new KMeansConfig(3,2,150,100,100,0.0001);

        Date start,end;
        start = new Date();

        Cluster[] clusters = KMeansSequential.calculate(points,config);

        end = new Date();


        System.out.println("Execution Time: " + (end.getTime() - start.getTime()));
        System.out.println("SSE: " + calculateSSE(clusters));

		System.out.println(
				Arrays.stream(clusters).map(Cluster::getPointCount).sorted(Comparator.reverseOrder())
						.map(Object::toString).collect(Collectors.joining(", ", "Cluster sizes: ", "")));

	}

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
