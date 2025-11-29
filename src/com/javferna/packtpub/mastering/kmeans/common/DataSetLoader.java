package com.javferna.packtpub.mastering.kmeans.common;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

//class reads csv file
public class DataSetLoader {
    public static Point[] load(Path path) throws IOException {
        List<Point> list = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            reader.readLine(); // Skip Header
            while ((line = reader.readLine()) != null) {
                Point item = processItem(line);
                if (item != null) list.add(item);
            }
        }
        return list.toArray(new Point[0]);
    }

    //read line by line and splits by ","
    //ignores first 3 columns
    //keeps col 3 & $ and converts them into a Point
    private static Point processItem(String line) {
        String[] tokens = line.split(",");
        if (tokens.length < 5) return null;

        Point point = new Point(tokens[0], 2);
        Coordinate[] data = point.getPoint();

        Coordinate x = new Coordinate(); x.setIndex(0); x.setValue(Double.parseDouble(tokens[3]));
        data[0] = x;

        Coordinate y = new Coordinate(); y.setIndex(1); y.setValue(Double.parseDouble(tokens[4]));
        data[1] = y;

        return point;
    }
}