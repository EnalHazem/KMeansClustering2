package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Collectors;

import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.KMeansUtils;

public class ConcurrentMain {

	public static void main(String[] args) throws IOException {


		
		Path pathPoints = Paths.get("data/mall_customers.csv");
		Point[] points = DataSetLoader.load(pathPoints);
		System.out.println("Points Size: "+ points.length);


        KMeansConfig mainConfig = new KMeansConfig(3, 2, 150, 100, 100, 0.0001);

		Date start = new Date();

	    KMeansParallel parallelAlgo = new KMeansParallel();
	    parallelAlgo.initialize(points, mainConfig);
	    while(parallelAlgo.step());
	    Cluster[] clusters = parallelAlgo.getClusters().toArray(new Cluster[0]);
	    parallelAlgo.shutdown();

        Date end = new Date();

        System.out.println("Execution Time: " + (end.getTime() - start.getTime()));
        System.out.println("SSE: " + KMeansUtils.calculateSSE(clusters));



		System.out.println(
				Arrays.stream(clusters).map(Cluster::getPointCount).sorted(Comparator.reverseOrder())
						.map(Object::toString).collect(Collectors.joining(", ", "Cluster sizes: ", "")));

	}

}
