package com.javferna.packtpub.mastering.kmeans.common;

// this class is just for clean code
//badal ma kol shwaya a pass args heb2o mawgodeen m3 b3d hena w khalas
public class KMeansConfig {
    private int k;              // Number of clusters
    private int dimension;      // 2 (Income, Score)
    private int seed;           // Random seed for reproducibility
    private int maxIterations;  // Safety stop
    private int threshold;      // For Fork/Join splitting
    private double tolerance;   // Convergence threshold

    public KMeansConfig(int k, int dimension, int seed, int maxIterations, int threshold, double tolerance) {
        this.k = k;
        this.dimension = dimension;
        this.seed = seed;
        this.maxIterations = maxIterations;
        this.threshold = threshold;
        this.tolerance = tolerance;
    }

    public int getK() { return k; }
    public int getDimension() { return dimension; }
    public int getSeed() { return seed; }
    public int getMaxIterations() { return maxIterations; }
    public int getThreshold() { return threshold; }
    public double getTolerance() { return tolerance; }
}
