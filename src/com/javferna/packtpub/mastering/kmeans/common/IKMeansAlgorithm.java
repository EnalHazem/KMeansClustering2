package com.javferna.packtpub.mastering.kmeans.common;

import java.util.List;

public interface IKMeansAlgorithm {
    void initialize(Point[] points, KMeansConfig config);

    boolean step();
    List<Cluster> getClusters();
}