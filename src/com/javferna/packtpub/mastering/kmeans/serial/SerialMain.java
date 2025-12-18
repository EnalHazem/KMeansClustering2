package com.javferna.packtpub.mastering.kmeans.serial;

import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.KMeansUtils;
import com.javferna.packtpub.mastering.kmeans.common.Point;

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

        KMeansSequential serialAlgo = new KMeansSequential();
        serialAlgo.initialize(points, config);
        while(serialAlgo.step());
        Cluster[] clusters = serialAlgo.getClusters().toArray(new Cluster[0]);

        end = new Date();


        System.out.println("Execution Time: " + (end.getTime() - start.getTime()));
        System.out.println("SSE: " + KMeansUtils.calculateSSE(clusters));

		System.out.println(
				Arrays.stream(clusters).map(Cluster::getPointCount).sorted(Comparator.reverseOrder())
						.map(Object::toString).collect(Collectors.joining(", ", "Cluster sizes: ", "")));

	}

}
