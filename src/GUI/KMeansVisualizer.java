package GUI;

import com.javferna.packtpub.mastering.kmeans.common.Cluster;
import com.javferna.packtpub.mastering.kmeans.common.DataSetLoader;
import com.javferna.packtpub.mastering.kmeans.common.IKMeansAlgorithm;
import com.javferna.packtpub.mastering.kmeans.common.KMeansConfig;
import com.javferna.packtpub.mastering.kmeans.common.Point;
import com.javferna.packtpub.mastering.kmeans.concurrent.KMeansParallel;
import com.javferna.packtpub.mastering.kmeans.serial.KMeansSequential;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class KMeansVisualizer extends JFrame {

    private Point[] points;
    private IKMeansAlgorithm algorithm;
    private int K = 3;
    private Timer timer;
    private int iteration = 0;

    private final Color[] CLUSTER_COLORS = {
            new Color(231, 76, 60), new Color(52, 152, 219), new Color(46, 204, 113),
            new Color(155, 89, 182), new Color(241, 196, 15), new Color(52, 73, 94)
    };

    private ChartPanel chartPanel;
    private JButton startBtn, stopBtn, resetBtn;
    private JLabel statusLabel;
    private JRadioButton serialRadio, parallelRadio;

    public KMeansVisualizer() {
        setTitle("K-Means Clustering - Live Visualization");
        setSize(1000, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        setupToolbar();
        chartPanel = new ChartPanel();
        add(chartPanel, BorderLayout.CENTER);

        statusLabel = new JLabel(" Select an algorithm and click Start.");
        statusLabel.setBorder(BorderFactory.createEtchedBorder());
        add(statusLabel, BorderLayout.SOUTH);

        loadData();
        setLocationRelativeTo(null);
    }

    private void setupToolbar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);

        startBtn = new JButton("Start");
        stopBtn = new JButton("Stop");
        resetBtn = new JButton("Reset");

        serialRadio = new JRadioButton("Serial", true);
        parallelRadio = new JRadioButton("Parallel");
        ButtonGroup group = new ButtonGroup();
        group.add(serialRadio);
        group.add(parallelRadio);

        startBtn.addActionListener(e -> startAnimation());
        stopBtn.addActionListener(e -> stopAnimation());
        resetBtn.addActionListener(e -> reset());

        Font btnFont = new Font("Segoe UI", Font.BOLD, 14);
        startBtn.setFont(btnFont);
        stopBtn.setFont(btnFont);
        resetBtn.setFont(btnFont);
        serialRadio.setFont(btnFont);
        parallelRadio.setFont(btnFont);

        stopBtn.setEnabled(false);

        toolbar.add(new JLabel("  Algorithm: "));
        toolbar.add(serialRadio);
        toolbar.add(parallelRadio);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(startBtn);
        toolbar.add(stopBtn);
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
        stopAnimation();
        iteration = 0;
        statusLabel.setText(" Data Loaded: " + points.length + " points. Ready.");
        startBtn.setEnabled(true);
        startBtn.setText("Start");
        serialRadio.setEnabled(true);
        parallelRadio.setEnabled(true);

        algorithm = null;

        for (Point p : points) {
            p.setCluster(null);
        }

        chartPanel.repaint();
    }

    private void startAnimation() {
        startBtn.setEnabled(false);
        stopBtn.setEnabled(true);
        serialRadio.setEnabled(false);
        parallelRadio.setEnabled(false);

        iteration = 0;
        KMeansConfig config = new KMeansConfig(K, 2, 1, 100, 1000, 0.01);

        if (serialRadio.isSelected()) {
            algorithm = new KMeansSequential();
            statusLabel.setText(" Running Serial K-Means...");
        } else {
            algorithm = new KMeansParallel();
            statusLabel.setText(" Running Parallel K-Means...");
        }

        algorithm.initialize(points, config);

        timer = new Timer(300, e -> step());
        timer.start();
    }

    private void stopAnimation() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        if (algorithm instanceof KMeansParallel) {
            ((KMeansParallel) algorithm).shutdown();
        }
        startBtn.setEnabled(true);
        stopBtn.setEnabled(false);
        serialRadio.setEnabled(true);
        parallelRadio.setEnabled(true);
    }


    private void step() {
        if (algorithm == null) {
            return;
        }

        boolean changed = algorithm.step();
        iteration++;
        statusLabel.setText(" Iteration: " + iteration + " | Clusters Updating...");
        chartPanel.repaint();

        if (!changed || iteration >= 100) {
            stopAnimation();
            statusLabel.setText(" CONVERGED! Total Iterations: " + iteration);
            startBtn.setText("Run Again");
        }
    }

    private class ChartPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 50;

            drawGrid(g2, w, h, pad);

            if (points == null) return;

            double maxX = 0, maxY = 0;
            for (Point p : points) {
                maxX = Math.max(maxX, p.getPoint()[0].getValue());
                maxY = Math.max(maxY, p.getPoint()[1].getValue());
            }
            maxX *= 1.1;
            maxY *= 1.1;

            for (Point p : points) {
                int x = pad + (int) ((p.getPoint()[0].getValue() / maxX) * (w - 2 * pad));
                int y = h - pad - (int) ((p.getPoint()[1].getValue() / maxY) * (h - 2 * pad));

                if (p.getCluster() != null) {
                    int clusterIndex = algorithm.getClusters().indexOf(p.getCluster());
                    Color c = CLUSTER_COLORS[clusterIndex % CLUSTER_COLORS.length];
                    g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                } else {
                    g2.setColor(Color.LIGHT_GRAY);
                }
                g2.fillOval(x - 3, y - 3, 7, 7);
            }

            if (algorithm != null) {
                List<Cluster> clusters = algorithm.getClusters();
                for (int i = 0; i < clusters.size(); i++) {
                    double[] c = clusters.get(i).getCentroid();
                    int x = pad + (int) ((c[0] / maxX) * (w - 2 * pad));
                    int y = h - pad - (int) ((c[1] / maxY) * (h - 2 * pad));

                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(3));
                    g2.drawLine(x - 8, y - 8, x + 8, y + 8);
                    g2.drawLine(x + 8, y - 8, x - 8, y + 8);

                    g2.setColor(CLUSTER_COLORS[i % CLUSTER_COLORS.length]);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawOval(x - 12, y - 12, 24, 24);
                }
            }
        }

        private void drawGrid(Graphics2D g2, int w, int h, int pad) {
            g2.setColor(new Color(240, 240, 240));
            g2.fillRect(0, 0, w, h);
            g2.setColor(Color.WHITE);
            g2.fillRect(pad, pad, w - 2 * pad, h - 2 * pad);
            g2.setColor(new Color(220, 220, 220));
            for (int i = 1; i <= 10; i++) {
                int x = pad + (i * (w - 2 * pad) / 10);
                g2.drawLine(x, pad, x, h - pad);
                int y = pad + (i * (h - 2 * pad) / 10);
                g2.drawLine(pad, y, w - pad, y);
            }
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(pad, h - pad, w - pad, h - pad);
            g2.drawLine(pad, pad, pad, h - pad);
            g2.drawString("Annual Income (Normalized)", w / 2 - 50, h - 15);
            AffineTransform orig = g2.getTransform();
            g2.rotate(-Math.PI / 2);
            g2.drawString("Spending Score", -h / 2 - 50, 20);
            g2.setTransform(orig);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new KMeansVisualizer().setVisible(true));
    }
}
