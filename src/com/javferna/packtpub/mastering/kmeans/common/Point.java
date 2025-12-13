package com.javferna.packtpub.mastering.kmeans.common;

//this class represents the mall customer(data point in 2d space)
public class Point {
    private Coordinate[] data; // array of Coordinate objects (income and score)
    private String name; // mesh hatefre2 fe 7aga fel algorithm bas 3alashan kont ba3mel beha testing
    private Cluster cluster; // what group the customer belongs to
    public int guiClusterIndex = -1; //  GUI Bonus

    public Point(String name, int size) {
        this.name = name;
        data = new Coordinate[size];
        cluster = null;
    }

    public Coordinate[] getPoint() { return data; }
    public void setData(Coordinate[] data) { this.data = data; }
    public String getName() { return name; }
    public Cluster getCluster() { return cluster; }

    //checks if a point is already in a cluster
    public boolean setCluster(Cluster cluster) {
        if (this.cluster == cluster) return false;
        this.cluster = cluster;
        return true;
    }
}
