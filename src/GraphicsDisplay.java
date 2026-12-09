import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.math.BigDecimal;

public final class GraphicsDisplay extends JPanel {
    record Point(double x, double y) {}

    private static final int MARGIN = 28;
    private static final double MARKER_RADIUS = 5;
    private static final BasicStroke GRAPH_STROKE = new BasicStroke(2, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_ROUND, 10, new float[]{20, 5, 5, 5, 5, 5, 10, 5, 10, 5}, 0);
    private static final Color GRAPH_COLOR = new Color(28, 54, 94);
    private static final Color HIGHLIGHT = new Color(200, 39, 38);

    private Point[] points = new Point[0];
    private boolean[] highlighted = new boolean[0];
    private double minX;
    private double maxX;
    private double minY;
    private double maxY;
    private boolean showAxes = true;
    private boolean showMarkers = true;
    private boolean showGrid;

    public GraphicsDisplay() {
        setBackground(Color.WHITE);
    }

    void setPoints(Point[] points) {
        this.points = points;
        highlighted = new boolean[points.length];
        minX = maxX = points[0].x();
        minY = maxY = points[0].y();
        for (int i = 0; i < points.length; i++) {
            Point point = points[i];
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minY = Math.min(minY, point.y());
            maxY = Math.max(maxY, point.y());
            highlighted[i] = hasAscendingDigits(point.y());
        }
        repaint();
    }

    void setShowAxes(boolean showAxes) {
        this.showAxes = showAxes;
        repaint();
    }

    void setShowMarkers(boolean showMarkers) {
        this.showMarkers = showMarkers;
        repaint();
    }

    void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        repaint();
    }

    static boolean hasAscendingDigits(double value) {
        String text = BigDecimal.valueOf(Math.abs(value)).stripTrailingZeros().toPlainString();
        char previous = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '.') {
                continue;
            }
            if (previous != 0 && current != previous + 1) {
                return false;
            }
            previous = current;
        }
        return true;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = getWidth() - 2 * MARGIN;
        int height = getHeight() - 2 * MARGIN;
        if (points.length == 0 || width <= 0 || height <= 0) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(MARGIN, MARGIN);
            if (showGrid) {
                paintGrid(g, width, height);
            }
            if (showAxes) {
                paintAxes(g, width, height);
            }
            paintCurve(g, width, height);
        } finally {
            g.dispose();
        }
    }

    private void paintGrid(Graphics2D g, int width, int height) {
        g.setColor(new Color(218, 227, 236));
        int verticalDivisions = minX == maxX ? 0 : 10;
        int horizontalDivisions = minY == maxY ? 0 : 10;
        for (int i = 0; i <= verticalDivisions; i++) {
            double x = verticalDivisions == 0 ? width / 2.0 : width * i / 10.0;
            g.draw(new Line2D.Double(x, 0, x, height));
        }
        for (int i = 0; i <= horizontalDivisions; i++) {
            double y = horizontalDivisions == 0 ? height / 2.0 : height * i / 10.0;
            g.draw(new Line2D.Double(0, y, width, y));
        }
    }

    private void paintAxes(Graphics2D g, int width, int height) {
        g.setColor(Color.DARK_GRAY);
        if (minY <= 0 && maxY >= 0) {
            double y = screenY(0, height);
            g.draw(new Line2D.Double(-8, y, width + 8, y));
            g.draw(new Line2D.Double(width + 2, y - 4, width + 8, y));
            g.draw(new Line2D.Double(width + 2, y + 4, width + 8, y));
            g.drawString("x", width + 12, (float) y + 4);
        }
        if (minX <= 0 && maxX >= 0) {
            double x = screenX(0, width);
            g.draw(new Line2D.Double(x, height + 8, x, -8));
            g.draw(new Line2D.Double(x - 4, -2, x, -8));
            g.draw(new Line2D.Double(x + 4, -2, x, -8));
            g.drawString("y", (float) x + 5, -12);
        }
    }

    private void paintCurve(Graphics2D g, int width, int height) {
        Path2D curve = new Path2D.Double();
        curve.moveTo(screenX(points[0].x(), width), screenY(points[0].y(), height));
        for (int i = 1; i < points.length; i++) {
            curve.lineTo(screenX(points[i].x(), width), screenY(points[i].y(), height));
        }
        g.setColor(GRAPH_COLOR);
        g.setStroke(GRAPH_STROKE);
        g.draw(curve);

        if (showMarkers) {
            g.setStroke(new BasicStroke(1));
            for (int i = 0; i < points.length; i++) {
                g.setColor(highlighted[i] ? HIGHLIGHT : GRAPH_COLOR);
                paintMarker(g, screenX(points[i].x(), width), screenY(points[i].y(), height));
            }
        }
    }

    private static void paintMarker(Graphics2D g, double x, double y) {
        double r = MARKER_RADIUS;
        double diagonal = r / Math.sqrt(2);
        Path2D star = new Path2D.Double();
        star.moveTo(x - r, y);
        star.lineTo(x + r, y);
        star.moveTo(x, y - r);
        star.lineTo(x, y + r);
        star.moveTo(x - diagonal, y - diagonal);
        star.lineTo(x + diagonal, y + diagonal);
        star.moveTo(x - diagonal, y + diagonal);
        star.lineTo(x + diagonal, y - diagonal);
        g.draw(star);
    }

    private double screenX(double x, int width) {
        return fraction(x, minX, maxX) * width;
    }

    private double screenY(double y, int height) {
        return (1 - fraction(y, minY, maxY)) * height;
    }

    private static double fraction(double value, double min, double max) {
        if (min == max) {
            return 0.5;
        }
        double range = max - min;
        if (Double.isInfinite(range)) {
            return (value / 2 - min / 2) / (max / 2 - min / 2);
        }
        return (value - min) / range;
    }
}
