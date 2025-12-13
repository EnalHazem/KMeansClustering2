package com.javferna.packtpub.mastering.kmeans.common;

//calculates euclidean distance between point and centroid
//de aktar 7aga bta5od time fel project de elly e7na 3amleen parallelize 3alashanha
public class DistanceMeasurer {
    public static double euclideanDistance(Coordinate[] coordinates, double[] centroid) {
        double distance = 0;
        int coordIndex = 0;
        for (int i = 0; i < centroid.length; i++) {
            if ((coordIndex < coordinates.length) && (coordinates[coordIndex].getIndex() == i)) {
                distance += Math.pow((coordinates[coordIndex].getValue() - centroid[i]), 2);
                coordIndex++;
            } else {
                distance += centroid[i] * centroid[i];
            }
        }
        return Math.sqrt(distance);
    }
}
