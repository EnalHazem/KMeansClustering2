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
        int lineNumber = 0;
        int skippedLines = 0;

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            reader.readLine(); // Skip Header
            lineNumber++;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    Point item = processItem(line);
                    if (item != null) {
                        list.add(item);
                    } else {
                        skippedLines++;
                    }
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.err.println("Warning: Skipping malformed data at line " + lineNumber + ": " + e.getMessage());
                    skippedLines++;
                }
            }
        }

        if (skippedLines > 0) {
            System.out.println("Data load completed: " + list.size() + " points loaded, " + skippedLines + " lines skipped");
        }

        if (list.isEmpty()) {
            throw new IOException("No valid data points found in file: " + path);
        }

        return list.toArray(new Point[0]);
    }

    //read line by line and splits by ","
    //ignores first 3 columns
    //keeps col 3 & 4 and converts them into a Point
    private static Point processItem(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }

        String[] tokens = line.split(",");
        if (tokens.length < 5) {
            return null;
        }

        // Validate that tokens[3] and tokens[4] are valid numbers
        String xValue = tokens[3].trim();
        String yValue = tokens[4].trim();

        if (xValue.isEmpty() || yValue.isEmpty()) {
            return null;
        }

        // Parse and validate numeric values (throws NumberFormatException if invalid)
        double xCoord = Double.parseDouble(xValue);
        double yCoord = Double.parseDouble(yValue);

        // Validate that parsed values are valid numbers (not NaN or Infinity)
        if (Double.isNaN(xCoord) || Double.isInfinite(xCoord) ||
            Double.isNaN(yCoord) || Double.isInfinite(yCoord)) {
            return null;
        }

        Point point = new Point(tokens[0], 2);
        Coordinate[] data = point.getPoint();

        Coordinate x = new Coordinate();
        x.setIndex(0);
        x.setValue(xCoord);
        data[0] = x;

        Coordinate y = new Coordinate();
        y.setIndex(1);
        y.setValue(yCoord);
        data[1] = y;

        return point;
    }
}
