package GUI;

import com.javferna.packtpub.mastering.kmeans.common.Coordinate;
import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.DistanceMeasurer;
import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.common.Cluster;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Random;

public class KMeansVisualizer extends JFrame {

    private Point[] points;
    private Cluster[] clusters;
    private int K = 3;
    private Timer timer;
    private int iteration = 0;

    // Modern Color Palette (Flat Design)
    private final Color[] CLUSTER_COLORS = {
        new Color(231, 76, 60), // Red
        new Color(52, 152, 219), // Blue
        new Color(46, 204, 113), // Green
        new Color(155, 89, 182), // Purple
        new Color(241, 196, 15), // Yellow
        new Color(52, 73, 94) // Dark Blue
    };

    private ChartPanel chartPanel;
    private JButton startBtn, resetBtn;
    private JLabel statusLabel;

    public KMeansVisualizer() {
        setTitle("K-Means Clustering - Professional Visualization");
        setSize(1000, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Setup UI Components
        setupToolbar();

        chartPanel = new ChartPanel();
        add(chartPanel, BorderLayout.CENTER);

        statusLabel = new JLabel(" Ready to Start");
        statusLabel.setBorder(BorderFactory.createEtchedBorder());
        add(statusLabel, BorderLayout.SOUTH);

        // Load Data
        loadData();

        // Center on screen
        setLocationRelativeTo(null);
    }

    private void setupToolbar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);

        startBtn = new JButton("Start Animation");
        resetBtn = new JButton("Reset / New Random Seed");

        startBtn.addActionListener(e -> startAnimation());
        resetBtn.addActionListener(e -> reset());

        // Style buttons
        Font btnFont = new Font("Segoe UI", Font.BOLD, 14);
        startBtn.setFont(btnFont);
        resetBtn.setFont(btnFont);

        toolbar.add(Box.createHorizontalStrut(10));
        toolbar.add(startBtn);
        toolbar.add(Box.createHorizontalStrut(10));
        toolbar.add(resetBtn);

        add(toolbar, BorderLayout.NORTH);
    }

    private void loadData() {
        try {
            Path pathPoints = Paths.get("data", "mall_customers.csv");
            points = DataSetLoader.load(pathPoints);
            reset();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage());
        }
    }

    private void reset() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        iteration = 0;
        statusLabel.setText(" Data Loaded: " + points.length + " points. Ready.");
        startBtn.setEnabled(true);

        // Re-initialize random centroids
        clusters = new Cluster[K];
        Random random = new Random(); // New random seed every time
        for (int i = 0; i < K; i++) {
            clusters[i] = new Cluster(2, new ArrayList<>());
            // Pick a random point from data as starting centroid (K-Means Forgy Init)
            Point p = points[random.nextInt(points.length)];
            // Create centroid at that position
            Point centroidP = new Point("Centroid", 2);
            Coordinate[] data = centroidP.getPoint();
            data[0] = new Coordinate();
            data[0].setIndex(0);
            data[0].setValue(p.getPoint()[0].getValue());
            data[1] = new Coordinate();
            data[1].setIndex(1);
            data[1].setValue(p.getPoint()[1].getValue());

            // Hacky way to set centroid internal array since Cluster expects random init usually
            // We just override the cluster's centroid array manually for visualization
            double[] cArr = clusters[i].getCentroid();
            cArr[0] = p.getPoint()[0].getValue();
            cArr[1] = p.getPoint()[1].getValue();
        }

        // Reset point colors
        for (Point p : points) {
            p.guiClusterIndex = -1;
        }

        chartPanel.repaint();
    }

    private void startAnimation() {
        startBtn.setEnabled(false);
        timer = new Timer(300, e -> step()); // Speed: 300ms
        timer.start();
    }

    private void step() {
        for (Cluster cluster : clusters) {
            cluster.clearClusters();
        }
        boolean changed = false;

        // Assignment Step
        for (Point point : points) {
            double minDistance = Double.MAX_VALUE;
            Cluster bestCluster = null;
            int bestIndex = -1;

            for (int i = 0; i < clusters.length; i++) {
                double dist = DistanceMeasurer.euclideanDistance(point.getPoint(), clusters[i].getCentroid());
                if (dist < minDistance) {
                    minDistance = dist;
                    bestCluster = clusters[i];
                    bestIndex = i;
                }
            }
            bestCluster.addPoint(point);
            if (point.setCluster(bestCluster)) {
                changed = true;
            }
            point.guiClusterIndex = bestIndex;
        }

        // Update Step
        for (Cluster cluster : clusters) {
            cluster.calculateCentroid();
        }

        iteration++;
        statusLabel.setText(" Iteration: " + iteration + " | Clusters Updating...");
        chartPanel.repaint();

        if (!changed) {
            timer.stop();
            statusLabel.setText(" CONVERGED! Total Iterations: " + iteration);
            startBtn.setEnabled(true);
            startBtn.setText("Run Again");
        }
    }

    // --- INNER CLASS FOR DRAWING ---
    private class ChartPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            // Enable Anti-Aliasing (Smooth edges)
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 50;

            // Draw Background Grid
            drawGrid(g2, w, h, pad);

            if (points == null) {
                return;
            }

            // Find Min/Max for Auto-Scaling
            double minX = 0, maxX = 0, minY = 0, maxY = 0;
            for (Point p : points) {
                double px = p.getPoint()[0].getValue();
                double py = p.getPoint()[1].getValue();
                if (px > maxX) {
                    maxX = px;
                }
                if (py > maxY) {
                    maxY = py;
                }
            }
            // Add slight buffer
            maxX *= 1.1;
            maxY *= 1.1;

            // Draw Points
            for (Point p : points) {
                double valX = p.getPoint()[0].getValue();
                double valY = p.getPoint()[1].getValue();

                // Map values to screen coordinates
                int x = pad + (int) ((valX / maxX) * (w - 2 * pad));
                int y = h - pad - (int) ((valY / maxY) * (h - 2 * pad));

                if (p.guiClusterIndex >= 0) {
                    Color c = CLUSTER_COLORS[p.guiClusterIndex % CLUSTER_COLORS.length];
                    // Make points slightly transparent
                    g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                } else {
                    g2.setColor(Color.LIGHT_GRAY);
                }
                g2.fillOval(x - 3, y - 3, 7, 7);
            }

            // Draw Centroids (Big X marks)
            if (clusters == null) {
                return;
            }
            for (int i = 0; i < clusters.length; i++) {
                double[] c = clusters[i].getCentroid();
                int x = pad + (int) ((c[0] / maxX) * (w - 2 * pad));
                int y = h - pad - (int) ((c[1] / maxY) * (h - 2 * pad));

                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3));
                g2.drawLine(x - 8, y - 8, x + 8, y + 8);
                g2.drawLine(x + 8, y - 8, x - 8, y + 8);

                g2.setColor(CLUSTER_COLORS[i % CLUSTER_COLORS.length]);
                g2.setStroke(new BasicStroke(2));
                g2.drawOval(x - 12, y - 12, 24, 24); // Circle around centroid
            }
        }

        private void drawGrid(Graphics2D g2, int w, int h, int pad) {
            g2.setColor(new Color(240, 240, 240));
            g2.fillRect(0, 0, w, h);

            g2.setColor(Color.WHITE);
            g2.fillRect(pad, pad, w - 2 * pad, h - 2 * pad);

            g2.setColor(new Color(220, 220, 220));
            // Draw vertical lines
            for (int i = 1; i <= 10; i++) {
                int x = pad + (i * (w - 2 * pad) / 10);
                g2.drawLine(x, pad, x, h - pad);
            }
            // Draw horizontal lines
            for (int i = 1; i <= 10; i++) {
                int y = pad + (i * (h - 2 * pad) / 10);
                g2.drawLine(pad, y, w - pad, y);
            }

            // Draw Axes
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(pad, h - pad, w - pad, h - pad); // X Axis
            g2.drawLine(pad, pad, pad, h - pad);          // Y Axis

            g2.drawString("Annual Income (Normalized)", w / 2 - 50, h - 15);

            // Rotate text for Y axis
            AffineTransform orig = g2.getTransform();
            g2.rotate(-Math.PI / 2);
            g2.drawString("Spending Score", -h / 2 - 50, 20);
            g2.setTransform(orig);
        }
    }

    public static void main(String[] args) {
        // Set System Look and Feel for prettier buttons
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            new KMeansVisualizer().setVisible(true);
        });
    }
}
