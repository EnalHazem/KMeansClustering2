package GUI;

import com.javferna.packtpub.mastering.kmeans.common.*;
import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.concurrent.KMeansParallel;
import com.javferna.packtpub.mastering.kmeans.serial.KMeansSequential;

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
    private Cluster[] currentClusters;
    private int K = 5;
    private int maxIterations = 100;
    private double threshold = 0.0001;
    private int randomSeed = 150;

    // Results tracking
    private long sequentialTime = 0;
    private long parallelTime = 0;
    private double sequentialSSE = 0;
    private double parallelSSE = 0;
    private int currentIteration = 0;
    private String currentMode = "";

    private volatile boolean isRunning = false;

    // Modern Color Palette
    private final Color[] CLUSTER_COLORS = {
            new Color(231, 76, 60),   // Red
            new Color(52, 152, 219),  // Blue
            new Color(46, 204, 113),  // Green
            new Color(155, 89, 182),  // Purple
            new Color(241, 196, 15),  // Yellow
            new Color(52, 73, 94),    // Dark Blue
            new Color(230, 126, 34),  // Orange
            new Color(26, 188, 156)   // Turquoise
    };

    private ChartPanel chartPanel;
    private JButton sequentialBtn, parallelBtn, compareBtn, resetBtn;
    private JLabel statusLabel, iterLabel, sseLabel, timeLabel, resultsLabel;
    private JSpinner kSpinner;
    private JProgressBar progressBar;

    public KMeansVisualizer() {
        setTitle("K-Means Clustering - Sequential vs Parallel Comparison");
        setSize(1400, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        setupControlPanel();
        setupVisualizationPanel();
        setupStatusPanel();

        loadData();
        setLocationRelativeTo(null);
    }

    private void setupControlPanel() {
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        controlPanel.setPreferredSize(new Dimension(280, 0));
        controlPanel.setBackground(new Color(245, 245, 245));

        // Title
        JLabel titleLabel = new JLabel("K-Means Control Panel");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        controlPanel.add(titleLabel);
        controlPanel.add(Box.createVerticalStrut(20));

        // K Value Selector
        JPanel kPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        kPanel.setBackground(new Color(245, 245, 245));
        kPanel.add(new JLabel("Number of Clusters (K):"));
        kSpinner = new JSpinner(new SpinnerNumberModel(5, 2, 10, 1));
        kSpinner.setPreferredSize(new Dimension(60, 25));
        kSpinner.addChangeListener(e -> {
            K = (int) kSpinner.getValue();
            reset();
        });
        kPanel.add(kSpinner);
        controlPanel.add(kPanel);
        controlPanel.add(Box.createVerticalStrut(20));

        // Buttons
        Font btnFont = new Font("Segoe UI", Font.BOLD, 13);

        sequentialBtn = createStyledButton("▶ Run Sequential", new Color(52, 152, 219), btnFont);
        sequentialBtn.addActionListener(e -> runSequential());
        controlPanel.add(sequentialBtn);
        controlPanel.add(Box.createVerticalStrut(10));

        parallelBtn = createStyledButton("⚡ Run Parallel", new Color(46, 204, 113), btnFont);
        parallelBtn.addActionListener(e -> runParallel());
        controlPanel.add(parallelBtn);
        controlPanel.add(Box.createVerticalStrut(10));

        compareBtn = createStyledButton("⚖ Compare Both", new Color(155, 89, 182), btnFont);
        compareBtn.setVisible(false);
        compareBtn.addActionListener(e -> runComparison());
        controlPanel.add(compareBtn);
        controlPanel.add(Box.createVerticalStrut(10));

        resetBtn = createStyledButton("↻ Reset", new Color(231, 76, 60), btnFont);
        resetBtn.addActionListener(e -> reset());
        controlPanel.add(resetBtn);
        controlPanel.add(Box.createVerticalStrut(30));

        // Progress Bar
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setString("Ready");
        progressBar.setMaximumSize(new Dimension(250, 25));
        controlPanel.add(progressBar);
        controlPanel.add(Box.createVerticalStrut(20));

        // Info Labels
        iterLabel = createInfoLabel("Iteration: 0");
        sseLabel = createInfoLabel("SSE: N/A");
        timeLabel = createInfoLabel("Time: N/A");

        controlPanel.add(iterLabel);
        controlPanel.add(Box.createVerticalStrut(5));
        controlPanel.add(sseLabel);
        controlPanel.add(Box.createVerticalStrut(5));
        controlPanel.add(timeLabel);
        controlPanel.add(Box.createVerticalStrut(20));

        // Results Panel
        JPanel resultsPanel = new JPanel();
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setBackground(Color.WHITE);
        resultsPanel.setBorder(BorderFactory.createTitledBorder("Comparison Results"));
        resultsPanel.setMaximumSize(new Dimension(260, 200));

        resultsLabel = new JLabel("<html><body style='padding:10px'>"
                + "Run comparison to see results..."
                + "</body></html>");
        resultsLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        resultsPanel.add(resultsLabel);

        controlPanel.add(resultsPanel);
        controlPanel.add(Box.createVerticalGlue());

        add(controlPanel, BorderLayout.WEST);
    }

    private JButton createStyledButton(String text, Color color, Font font) {
        JButton btn = new JButton(text);
        btn.setFont(font);
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(250, 40));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JLabel createInfoLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private void setupVisualizationPanel() {
        chartPanel = new ChartPanel();
        add(chartPanel, BorderLayout.CENTER);
    }

    private void setupStatusPanel() {
        statusLabel = new JLabel(" Ready - Load data and start clustering");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private void loadData() {
        try {
            Path pathPoints = Paths.get("data", "mall_customers.csv");
            points = DataSetLoader.load(pathPoints);
            reset();
            statusLabel.setText(" Data Loaded: " + points.length + " points. Ready to cluster.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Error loading data: " + e.getMessage() +
                            "\nMake sure 'data/mall_customers.csv' exists.",
                    "Data Loading Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void reset() {
        if (isRunning) {
            JOptionPane.showMessageDialog(this, "Please wait for current operation to complete.");
            return;
        }

        currentIteration = 0;
        sequentialTime = 0;
        parallelTime = 0;
        sequentialSSE = 0;
        parallelSSE = 0;
        currentMode = "";

        currentClusters = null;
        progressBar.setValue(0);
        progressBar.setString("Ready");
        iterLabel.setText("Iteration: 0");
        sseLabel.setText("SSE: N/A");
        timeLabel.setText("Time: N/A");

        resultsLabel.setText("<html><body style='padding:10px'>"
                + "Run comparison to see results..."
                + "</body></html>");

        chartPanel.repaint();
        statusLabel.setText(" Reset complete. Ready to cluster " + points.length + " points into K=" + K + " clusters.");
    }

    private void setButtonsEnabled(boolean enabled) {
        sequentialBtn.setEnabled(enabled);
        parallelBtn.setEnabled(enabled);
        compareBtn.setEnabled(enabled);
        resetBtn.setEnabled(enabled);
        kSpinner.setEnabled(enabled);
    }

    private void runSequential() {
        if (isRunning) return;
        isRunning = true;
        setButtonsEnabled(false);
        currentMode = "Sequential";
        statusLabel.setText(" Running Sequential K-Means...");
        progressBar.setString("Running Sequential...");

        new Thread(() -> {
            try {
                // Reload data for clean state
                Point[] freshPoints = DataSetLoader.load(Paths.get("data", "mall_customers.csv"));

                // Create config
                KMeansConfig config = new KMeansConfig(K, 2, randomSeed, maxIterations, 100, threshold);

                long startTime = System.currentTimeMillis();

                // Run with listener callback
                KMeansSequential.calculateWithListener(freshPoints, config, (clusters, iteration, sse) -> {
                    // Update GUI on EDT
                    SwingUtilities.invokeLater(() -> {
                        currentClusters = clusters;
                        currentIteration = iteration;
                        sequentialSSE = sse;

                        iterLabel.setText("Iteration: " + iteration);
                        sseLabel.setText(String.format("SSE: %.2f", sse));
                        progressBar.setValue((iteration * 100) / maxIterations);
                        progressBar.setString("Iteration " + iteration + "/" + maxIterations);

                        chartPanel.repaint();
                    });

                    // Slow down for visualization
                    try { Thread.sleep(200); } catch (InterruptedException e) {}
                });

                sequentialTime = System.currentTimeMillis() - startTime;

                SwingUtilities.invokeLater(() -> {
                    timeLabel.setText(String.format("Time: %.2f ms", (double) sequentialTime));
                    statusLabel.setText(" Sequential K-Means completed in " + currentIteration + " iterations.");
                    progressBar.setString("Completed");
                    isRunning = false;
                    setButtonsEnabled(true);
                });

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(KMeansVisualizer.this,
                            "Error: " + e.getMessage(), "Execution Error", JOptionPane.ERROR_MESSAGE);
                    isRunning = false;
                    setButtonsEnabled(true);
                });
            }
        }).start();
    }

    private void runParallel() {
        if (isRunning) return;
        isRunning = true;
        setButtonsEnabled(false);
        currentMode = "Parallel";
        statusLabel.setText(" Running Parallel K-Means (Fork/Join)...");
        progressBar.setString("Running Parallel...");

        new Thread(() -> {
            try {
                // Reload data for clean state
                Point[] freshPoints = DataSetLoader.load(Paths.get("data", "mall_customers.csv"));

                // Create config
                KMeansConfig config = new KMeansConfig(K, 2, randomSeed, maxIterations, 100, threshold);

                long startTime = System.currentTimeMillis();

                // Run with listener callback
                KMeansParallel.calculateWithListener(freshPoints, config, (clusters, iteration, sse) -> {
                    // Update GUI on EDT
                    SwingUtilities.invokeLater(() -> {
                        currentClusters = clusters;
                        currentIteration = iteration;
                        parallelSSE = sse;

                        iterLabel.setText("Iteration: " + iteration);
                        sseLabel.setText(String.format("SSE: %.2f", sse));
                        progressBar.setValue((iteration * 100) / maxIterations);
                        progressBar.setString("Iteration " + iteration + "/" + maxIterations);

                        chartPanel.repaint();
                    });

                    // Slow down for visualization
                    try { Thread.sleep(200); } catch (InterruptedException e) {}
                });

                parallelTime = System.currentTimeMillis() - startTime;

                SwingUtilities.invokeLater(() -> {
                    timeLabel.setText(String.format("Time: %.2f ms", (double) parallelTime));
                    statusLabel.setText(" Parallel K-Means completed in " + currentIteration + " iterations.");
                    progressBar.setString("Completed");
                    isRunning = false;
                    setButtonsEnabled(true);
                });

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(KMeansVisualizer.this,
                            "Error: " + e.getMessage(), "Execution Error", JOptionPane.ERROR_MESSAGE);
                    isRunning = false;
                    setButtonsEnabled(true);
                });
            }
        }).start();
    }

    private void runComparison() {
        if (isRunning) return;
        isRunning = true;
        setButtonsEnabled(false);
        statusLabel.setText(" Running comparison: Sequential then Parallel...");
        progressBar.setString("Running Comparison...");

        new Thread(() -> {
            try {
                // Run Sequential
                currentMode = "Sequential";
                SwingUtilities.invokeLater(() -> statusLabel.setText(" [1/2] Running Sequential..."));

                Point[] freshPoints = DataSetLoader.load(Paths.get("data", "mall_customers.csv"));
                KMeansConfig config = new KMeansConfig(K, 2, randomSeed, maxIterations, 100, threshold);

                long seqStart = System.currentTimeMillis();

                KMeansSequential.calculateWithListener(freshPoints, config, (clusters, iteration, sse) -> {
                    SwingUtilities.invokeLater(() -> {
                        currentClusters = clusters;
                        currentIteration = iteration;
                        sequentialSSE = sse;
                        progressBar.setValue((iteration * 50) / maxIterations);
                        chartPanel.repaint();
                    });
                    try { Thread.sleep(150); } catch (InterruptedException e) {}
                });

                sequentialTime = System.currentTimeMillis() - seqStart;

                // Small pause between runs
                Thread.sleep(500);

                // Run Parallel
                currentMode = "Parallel";
                SwingUtilities.invokeLater(() -> statusLabel.setText(" [2/2] Running Parallel..."));

                freshPoints = DataSetLoader.load(Paths.get("data", "mall_customers.csv"));

                long parStart = System.currentTimeMillis();

                KMeansParallel.calculateWithListener(freshPoints, config, (clusters, iteration, sse) -> {
                    SwingUtilities.invokeLater(() -> {
                        currentClusters = clusters;
                        currentIteration = iteration;
                        parallelSSE = sse;
                        progressBar.setValue(50 + (iteration * 50) / maxIterations);
                        chartPanel.repaint();
                    });
                    try { Thread.sleep(150); } catch (InterruptedException e) {}
                });

                parallelTime = System.currentTimeMillis() - parStart;

                // Display Results
                SwingUtilities.invokeLater(() -> {
                    double speedup = (double) sequentialTime / parallelTime;
                    double sseDiff = Math.abs(sequentialSSE - parallelSSE);
                    double ssePercent = (sseDiff / sequentialSSE) * 100;

                    String results = String.format(
                            "<html><body style='padding:10px; font-family:monospaced; font-size:11px'>" +
                                    "<b>COMPARISON RESULTS:</b><br><br>" +
                                    "<b>Sequential:</b><br>" +
                                    "  Time: %.2f ms<br>" +
                                    "  SSE: %.2f<br><br>" +
                                    "<b>Parallel (Fork/Join):</b><br>" +
                                    "  Time: %.2f ms<br>" +
                                    "  SSE: %.2f<br><br>" +
                                    "<b>Performance:</b><br>" +
                                    "  Speedup: %.2fx<br>" +
                                    "  SSE Diff: %.2f%%<br><br>" +
                                    "<b>Status:</b> %s" +
                                    "</body></html>",
                            (double) sequentialTime,
                            sequentialSSE,
                            (double) parallelTime,
                            parallelSSE,
                            speedup,
                            ssePercent,
                            (ssePercent < 5.0 ? "✓ PASS" : "✗ FAIL")
                    );

                    resultsLabel.setText(results);
                    statusLabel.setText(" Comparison complete! Speedup: " + String.format("%.2fx", speedup));
                    progressBar.setValue(100);
                    progressBar.setString("Comparison Complete");
                    isRunning = false;
                    setButtonsEnabled(true);
                });

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(KMeansVisualizer.this,
                            "Error during comparison: " + e.getMessage(),
                            "Execution Error",
                            JOptionPane.ERROR_MESSAGE);
                    isRunning = false;
                    setButtonsEnabled(true);
                });
            }
        }).start();
    }

    // --- CHART PANEL ---
    private class ChartPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 60;

            drawGrid(g2, w, h, pad);

            if (points == null || points.length == 0) {
                g2.setColor(Color.GRAY);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                String msg = "No data loaded";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                return;
            }

            // Find bounds
            double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
            double minY = Double.MAX_VALUE, maxY = Double.MIN_VALUE;

            for (Point p : points) {
                double px = p.getPoint()[0].getValue();
                double py = p.getPoint()[1].getValue();
                if (px < minX) minX = px;
                if (px > maxX) maxX = px;
                if (py < minY) minY = py;
                if (py > maxY) maxY = py;
            }

            // Add 10% padding
            double rangeX = maxX - minX;
            double rangeY = maxY - minY;
            minX -= rangeX * 0.1;
            maxX += rangeX * 0.1;
            minY -= rangeY * 0.1;
            maxY += rangeY * 0.1;

            // Draw points
            for (Point p : points) {
                double valX = p.getPoint()[0].getValue();
                double valY = p.getPoint()[1].getValue();

                int x = pad + (int) (((valX - minX) / (maxX - minX)) * (w - 2 * pad));
                int y = h - pad - (int) (((valY - minY) / (maxY - minY)) * (h - 2 * pad));

                if (currentClusters != null && p.getCluster() != null) {
                    int clusterIdx = -1;
                    for (int i = 0; i < currentClusters.length; i++) {
                        if (currentClusters[i] == p.getCluster()) {
                            clusterIdx = i;
                            break;
                        }
                    }

                    if (clusterIdx >= 0) {
                        Color c = CLUSTER_COLORS[clusterIdx % CLUSTER_COLORS.length];
                        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 180));
                    } else {
                        g2.setColor(new Color(150, 150, 150, 150));
                    }
                } else {
                    g2.setColor(new Color(150, 150, 150, 150));
                }

                g2.fillOval(x - 4, y - 4, 8, 8);
            }

            // Draw centroids
            if (currentClusters != null) {
                for (int i = 0; i < currentClusters.length; i++) {
                    double[] c = currentClusters[i].getCentroid();
                    int x = pad + (int) (((c[0] - minX) / (maxX - minX)) * (w - 2 * pad));
                    int y = h - pad - (int) (((c[1] - minY) / (maxY - minY)) * (h - 2 * pad));

                    // Draw X mark
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(4));
                    g2.drawLine(x - 10, y - 10, x + 10, y + 10);
                    g2.drawLine(x + 10, y - 10, x - 10, y + 10);

                    // Draw circle
                    g2.setColor(CLUSTER_COLORS[i % CLUSTER_COLORS.length]);
                    g2.setStroke(new BasicStroke(3));
                    g2.drawOval(x - 15, y - 15, 30, 30);
                }
            }

            // Draw mode indicator
            if (!currentMode.isEmpty()) {
                g2.setColor(new Color(0, 0, 0, 100));
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                g2.drawString("Mode: " + currentMode, pad + 10, pad + 20);
            }
        }

        private void drawGrid(Graphics2D g2, int w, int h, int pad) {
            // Background
            g2.setColor(new Color(250, 250, 250));
            g2.fillRect(0, 0, w, h);

            // Plot area
            g2.setColor(Color.WHITE);
            g2.fillRect(pad, pad, w - 2 * pad, h - 2 * pad);

            // Grid lines
            g2.setColor(new Color(230, 230, 230));
            g2.setStroke(new BasicStroke(1));
            for (int i = 1; i < 10; i++) {
                int x = pad + (i * (w - 2 * pad) / 10);
                int y = pad + (i * (h - 2 * pad) / 10);
                g2.drawLine(x, pad, x, h - pad);
                g2.drawLine(pad, y, w - pad, y);
            }

            // Axes
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(pad, h - pad, w - pad, h - pad); // X
            g2.drawLine(pad, pad, pad, h - pad);          // Y

            // Labels
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g2.drawString("Annual Income (Normalized)", w / 2 - 80, h - 15);

            AffineTransform orig = g2.getTransform();
            g2.rotate(-Math.PI / 2);
            g2.drawString("Spending Score", -h / 2 - 50, 25);
            g2.setTransform(orig);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new KMeansVisualizer().setVisible(true));
    }
}