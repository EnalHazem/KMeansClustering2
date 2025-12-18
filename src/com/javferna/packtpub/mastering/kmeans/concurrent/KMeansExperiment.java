package com.javferna.packtpub.mastering.kmeans.concurrent;

import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.KMeansUtils;
import com.javferna.packtpub.mastering.kmeans.serial.KMeansSequential;

import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

// Standard imports


public class KMeansExperiment {

    public static void main(String[] args) throws IOException {

        // 1. SETUP: Load Data & Config
        // Make sure "mall_customers_1000.csv" exists or change to your big file
        Path pathPoints = Paths.get("data", "mall_customers.csv");
        Point[] points = DataSetLoader.load(pathPoints);

        // Standard Config: K=3, Seed=900, Threshold=1000
        KMeansConfig mainConfig = new KMeansConfig(3, 2, 900, 100, 1000, 0.0001);

        // =============================================================
        // 🔥 WARM-UP PHASE (CRITICAL FOR ACCURATE TIMING)
        // =============================================================
        System.out.println("Warming up JVM... (Please Wait)");
        // Run Parallel once silently to wake up the ForkJoinPool and JIT Compiler
        // We pass 'mainConfig' here. Do NOT pass null!
        KMeansParallel warmup_algo = new KMeansParallel();
        warmup_algo.initialize(points, mainConfig);
        while(warmup_algo.step());
        warmup_algo.shutdown();

        // Reload data so the real test starts fresh
        points = DataSetLoader.load(pathPoints);

        System.out.println("Dataset loaded: " + points.length + " points.");
        System.out.println("==================================================");

        // -----------------------------------------------------------------------
        // PART 1: VERIFICATION (Sequential vs Parallel)
        // -----------------------------------------------------------------------
        System.out.println("PART 1: VERIFICATION (Sequential vs Parallel)");

        // A. Run Sequential
        System.out.print("Running Sequential... ");
        long startSeq = System.currentTimeMillis();
        KMeansSequential seqAlgo = new KMeansSequential();
        seqAlgo.initialize(points, mainConfig);
        while(seqAlgo.step());
        Cluster[] seqClusters = seqAlgo.getClusters().toArray(new Cluster[0]);
        long endSeq = System.currentTimeMillis();
        double sseSeq = KMeansUtils.calculateSSE(seqClusters);
        System.out.println("Done. Time: " + (endSeq - startSeq) + "ms | SSE: " + sseSeq);

        // RELOAD DATA (Critical Step)
        points = DataSetLoader.load(pathPoints);

        // B. Run Parallel
        System.out.print("Running Parallel...   ");
        long startPar = System.currentTimeMillis();
        KMeansParallel parAlgo = new KMeansParallel();
        parAlgo.initialize(points, mainConfig);
        while(parAlgo.step());
        Cluster[] parClusters = parAlgo.getClusters().toArray(new Cluster[0]);
        parAlgo.shutdown();
        long endPar = System.currentTimeMillis();
        double ssePar = KMeansUtils.calculateSSE(parClusters);
        System.out.println("Done. Time: " + (endPar - startPar) + "ms | SSE: " + ssePar);

        // C. Verify Match
        double diff = Math.abs(sseSeq - ssePar);
        double errorPercent = (sseSeq == 0) ? 0 : (diff / sseSeq) * 100;

        System.out.printf("Difference: %.4f (%.4f%%)%n", diff, errorPercent);

        if (errorPercent < 0.1) {
            System.out.println("RESULT: PASS (Results match within tolerance).");
        } else {
            System.err.println("RESULT: FAIL (Results do not match!)");
        }
        System.out.println("==================================================");


        // -----------------------------------------------------------------------
        // PART 2: TUNING (Threshold Impact)
        // -----------------------------------------------------------------------
        System.out.println("PART 2: TUNING (Threshold Impact)");
        int[] thresholds = {10, 100, 1000};

        System.out.printf("%-15s %-15s%n", "Threshold", "Time (ms)");
        for (int t : thresholds) {
            // Create config with dynamic threshold
            KMeansConfig tuneConfig = new KMeansConfig(3, 2, 900, 100, t, 0.0001);

            // Reload data for fair timing test every loop
            points = DataSetLoader.load(pathPoints);

            KMeansParallel tuneAlgo = new KMeansParallel();
            tuneAlgo.initialize(points, tuneConfig);
            long start = System.currentTimeMillis();
            while(tuneAlgo.step());
            long end = System.currentTimeMillis();
            tuneAlgo.shutdown();
            System.out.printf("%-15d %-15d%n", t, (end - start));
        }
        System.out.println("==================================================");


        // -----------------------------------------------------------------------
        // PART 3: BONUS (Multiple Restarts - Best of 10)
        // -----------------------------------------------------------------------
        System.out.println("PART 3: BONUS (Multiple Restarts - Best of 10)");

        int restarts = 10;
        double bestSSE = Double.MAX_VALUE;
        Cluster[] bestClusters = null;
        int bestSeed = -1;

        long startBonus = System.currentTimeMillis();

        for (int i = 0; i < restarts; i++) {
            int currentSeed = i * 100; // 0, 100, 200...
            // Use different seed every time
            KMeansConfig bonusConfig = new KMeansConfig(3, 2, currentSeed, 100, 1000, 0.001);

            // Reload data
            points = DataSetLoader.load(pathPoints);

            KMeansParallel bonusAlgo = new KMeansParallel();
            bonusAlgo.initialize(points, bonusConfig);
            while(bonusAlgo.step());
            Cluster[] clusters = bonusAlgo.getClusters().toArray(new Cluster[0]);
            bonusAlgo.shutdown();
            double currentSSE = KMeansUtils.calculateSSE(clusters);

            System.out.printf("Run %d (Seed %d): SSE = %.2f%n", i + 1, currentSeed, currentSSE);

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
}
