package com.javferna.packtpub.mastering.kmeans.concurrent;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

// Standard imports (Adjust if your package names are slightly different)
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;
import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.serial.KMeansSequential;

public class KMeansExperiment {

    public static void main(String[] args) throws IOException {

        // 1. Load Data
        Path pathPoints = Paths.get("data", "mall_customers.csv"); // Make sure this matches your file name
        Point[] points = DataSetLoader.load(pathPoints);
        System.out.println("Dataset loaded: " + points.length + " points.");
        System.out.println("==================================================");

        // -----------------------------------------------------------------------
        // PART 1: VERIFICATION (Sequential vs Parallel)
        // -----------------------------------------------------------------------
        System.out.println("PART 1: VERIFICATION (Sequential vs Parallel)");

        // Config: Seed 900 is stable based on your tests
        KMeansConfig mainConfig = new KMeansConfig(3, 2, 900, 100, 100, 0.0001);

        // A. Run Sequential
        System.out.print("Running Sequential... ");
        long startSeq = System.currentTimeMillis();
        Cluster[] seqClusters = KMeansSequential.calculate(points, mainConfig);
        long endSeq = System.currentTimeMillis();
        double sseSeq = calculateSSE(seqClusters);
        System.out.println("Done. Time: " + (endSeq - startSeq) + "ms | SSE: " + sseSeq);

        // --- CRITICAL FIX: RELOAD DATA ---
        // We must reload points so Parallel runs on a fresh, clean dataset
        points = DataSetLoader.load(pathPoints);
        // ---------------------------------

        // B. Run Parallel
        System.out.print("Running Parallel...   ");
        long startPar = System.currentTimeMillis();
        Cluster[] parClusters = KMeansParallel.calculate(points, mainConfig);
        long endPar = System.currentTimeMillis();
        double ssePar = calculateSSE(parClusters);
        System.out.println("Done. Time: " + (endPar - startPar) + "ms | SSE: " + ssePar);

        // C. Verify Match
        double diff = Math.abs(sseSeq - ssePar);
        double errorPercent = (diff / sseSeq) * 100;

        System.out.printf("Difference: %.4f (%.4f%%)%n", diff, errorPercent);

        if (errorPercent < 5.0) {
            System.out.println("RESULT: PASS (Results match within 5% tolerance).");
        } else {
            System.err.println("RESULT: FAIL (Results do not match!)");
        }
        System.out.println("==================================================");


        System.out.println("PART 2: TUNING (Threshold Impact)");
        int[] thresholds = {10, 100, 1000};

        System.out.printf("%-15s %-15s%n", "Threshold", "Time (ms)");
        for (int t : thresholds) {

            KMeansConfig tuneConfig = new KMeansConfig(3, 2, 400, 100, t, 0.0001);

            // Reload data for fair timing test every loop
            points = DataSetLoader.load(pathPoints);

            long start = System.currentTimeMillis();
            KMeansParallel.calculate(points, tuneConfig);
            long end = System.currentTimeMillis();
            System.out.printf("%-15d %-15d%n", t, (end - start));
        }
        System.out.println("==================================================");


        System.out.println("PART 3: BONUS (Multiple Restarts - Best of 10)");

        int restarts = 10;
        double bestSSE = Double.MAX_VALUE;
        Cluster[] bestClusters = null;
        int bestSeed = -1;

        long startBonus = System.currentTimeMillis();

        for (int i = 0; i < restarts; i++) {
            int currentSeed = i * 100;
            KMeansConfig config = new KMeansConfig(3, 2, currentSeed, 100, 100, 0.001);

            // Reload data
            points = DataSetLoader.load(pathPoints);

            Cluster[] clusters = KMeansParallel.calculate(points, config);
            double currentSSE = calculateSSE(clusters);

            System.out.printf("Run %d (Seed %d): SSE = %.2f%n", i+1, currentSeed, currentSSE);

            if (currentSSE < bestSSE) {
                bestSSE = currentSSE;
                bestClusters = clusters;
                bestSeed = currentSeed;
            }
        }
        long endBonus = System.currentTimeMillis();

        System.out.println("--------------------------------------------------");
        System.out.println("Best Seed Found: " + bestSeed);
        System.out.println("Lowest SSE:      " + bestSSE);
        System.out.println("Total Bonus Time:" + (endBonus - startBonus) + " ms");

        // Print Centroids
        System.out.println("\nFinal Centroids (From Best Run):");
        if (bestClusters != null) {
            for (int i = 0; i < bestClusters.length; i++) {
                double[] c = bestClusters[i].getCentroid();
                System.out.printf("Cluster %d: Income=%.2f, Score=%.2f (Size: %d)%n",
                        i, c[0], c[1], bestClusters[i].getPointCount());
            }
        }
        System.out.println("==================================================");
    }

    private static double calculateSSE(Cluster[] clusters) {
        double sse = 0;
        for (Cluster cluster : clusters) {
            for (Point p : cluster.getPoints()) {
                double dist = DistanceMeasurer.euclideanDistance(p.getPoint(), cluster.getCentroid());
                sse += (dist * dist);
            }
        }
        return sse;
    }
}