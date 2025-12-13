package com.javferna.packtpub.mastering.kmeans.common;

public class Coordinate implements Comparable<Coordinate> {
    private int index;
    private double value;
    // holds a single value x or y

    public int getIndex() { return index; }
    public void setIndex(int index) { this.index = index; }
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    //this method is to make sure that x is compared with x and y is compared with y
    @Override
    public int compareTo(Coordinate o) {
        return Integer.compare(this.index, o.index);
    }
}
