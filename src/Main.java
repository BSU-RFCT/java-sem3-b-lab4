import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

public final class Main extends JFrame {
    private final GraphicsDisplay display = new GraphicsDisplay();
    private final JFileChooser chooser = new JFileChooser();
    private final JMenu graph = new JMenu("График");

    private Main() {
        super("Лабораторная №4 — график функции");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(display);
        setSize(850, 580);
        setLocationRelativeTo(null);

        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("Файл");
        JMenuItem open = new JMenuItem("Открыть файл с графиком");
        open.addActionListener(event -> openGraph());
        file.add(open);
        bar.add(file);

        addOption("Оси координат", true, display::setShowAxes);
        addOption("Маркеры точек", true, display::setShowMarkers);
        addOption("Координатная сетка", false, display::setShowGrid);
        graph.setEnabled(false);
        bar.add(graph);
        setJMenuBar(bar);

        chooser.setFileFilter(new FileNameExtensionFilter("Файлы графика (*.dat)", "dat"));
    }

    private void addOption(String title, boolean selected, Consumer<Boolean> change) {
        JCheckBoxMenuItem item = new JCheckBoxMenuItem(title, selected);
        item.addActionListener(event -> change.accept(item.isSelected()));
        graph.add(item);
    }

    private void openGraph() {
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            display.setPoints(readGraph(chooser.getSelectedFile().toPath()));
            graph.setEnabled(true);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(this, "Не удалось открыть график: " + exception.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    static GraphicsDisplay.Point[] readGraph(Path path) throws IOException {
        int pointBytes = 2 * Double.BYTES;
        long size = Files.size(path);
        if (size == 0 || size % pointBytes != 0) {
            throw new IOException("Ожидается непустой файл с парами координат double.");
        }
        if (size / pointBytes > 1_000_000) {
            throw new IOException("В файле больше 1 000 000 точек.");
        }
        GraphicsDisplay.Point[] points = new GraphicsDisplay.Point[(int) (size / pointBytes)];
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            for (int i = 0; i < points.length; i++) {
                double x = input.readDouble();
                double y = input.readDouble();
                if (!Double.isFinite(x) || !Double.isFinite(y)) {
                    throw new IOException("Неконечная координата в точке №" + (i + 1));
                }
                points[i] = new GraphicsDisplay.Point(x, y);
            }
            if (input.read() != -1) {
                throw new IOException("Файл изменился во время чтения.");
            }
        }
        return points;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
