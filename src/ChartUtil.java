import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.Chart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.ScatterChart;
import javafx.scene.chart.XYChart;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

/** Draws JavaFX charts and saves them as PNG files in the data/figure folder. */
public final class ChartUtil {
    private static final File FIGURE_DIR = new File("data", "figure");
    private static final int WIDTH = 1000;
    private static final int HEIGHT = 600;
    private static boolean started;

    private ChartUtil() { }

    /** Saves a bar chart whose bars follow the iteration order of {@code data}. */
    public static void saveBarChart(String title, String xLabel, String yLabel,
                                    Map<String, ? extends Number> data, String fileName) {
        save(() -> {
            CategoryAxis x = new CategoryAxis();
            x.setLabel(xLabel);
            x.setAnimated(false);
            NumberAxis y = new NumberAxis();
            y.setLabel(yLabel);
            BarChart<String, Number> chart = new BarChart<>(x, y);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
                series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue()));
            }
            chart.getData().add(series);
            chart.setTitle(title);
            chart.setLegendVisible(false);
            return chart;
        }, fileName);
    }

    /** Saves a pie chart; every group is listed in the legend with its count and share. */
    public static void savePieChart(String title, Map<String, Integer> data, String fileName) {
        save(() -> {
            int total = 0;
            for (int count : data.values()) {
                total += count;
            }
            ObservableList<PieChart.Data> slices = FXCollections.observableArrayList();
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                double percent = total == 0 ? 0 : 100.0 * e.getValue() / total;
                String name = String.format("%s: %d (%.1f%%)", e.getKey(), e.getValue(), percent);
                slices.add(new PieChart.Data(name, e.getValue()));
            }
            PieChart chart = new PieChart(slices);
            chart.setTitle(title);
            chart.setLabelsVisible(false);
            return chart;
        }, fileName);
    }

    /** Saves a scatter chart of points given as {x, y} pairs. */
    public static void saveScatterChart(String title, String xLabel, String yLabel,
                                        double[][] points, String fileName) {
        save(() -> {
            NumberAxis x = new NumberAxis();
            x.setLabel(xLabel);
            NumberAxis y = new NumberAxis();
            y.setLabel(yLabel);
            ScatterChart<Number, Number> chart = new ScatterChart<>(x, y);
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            for (double[] point : points) {
                series.getData().add(new XYChart.Data<>(point[0], point[1]));
            }
            chart.getData().add(series);
            chart.setTitle(title);
            chart.setLegendVisible(false);
            return chart;
        }, fileName);
    }

    /** Stops the JavaFX thread so that the program can end. */
    public static void shutdown() {
        if (started) {
            Platform.exit();
        }
    }

    /** Builds the chart on the JavaFX thread, takes a picture of it and writes the file. */
    private static void save(Supplier<Chart> builder, String fileName) {
        if (!started) {
            Platform.startup(() -> { });
            Platform.setImplicitExit(false);
            started = true;
        }
        FutureTask<Void> task = new FutureTask<>(() -> {
            Chart chart = builder.get();
            chart.setAnimated(false);
            new Scene(chart, WIDTH, HEIGHT);
            writePng(chart.snapshot(null, null), new File(FIGURE_DIR, fileName));
            return null;
        });
        Platform.runLater(task);
        try {
            task.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Chart creation was interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Cannot create " + fileName + ": "
                    + e.getCause().getMessage(), e);
        }
    }

    /** Writes an image as an 8-bit RGB PNG file. */
    private static void writePng(WritableImage image, File file) {
        if (!FIGURE_DIR.isDirectory() && !FIGURE_DIR.mkdirs()) {
            throw new UncheckedIOException(new IOException("Cannot create folder " + FIGURE_DIR));
        }
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        PixelReader pixels = image.getPixelReader();
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.writeLong(0x89504E470D0A1A0AL);

            ByteArrayOutputStream header = new ByteArrayOutputStream();
            DataOutputStream headerData = new DataOutputStream(header);
            headerData.writeInt(width);
            headerData.writeInt(height);
            headerData.write(new byte[] {8, 2, 0, 0, 0});
            writeChunk(out, "IHDR", header.toByteArray());

            ByteArrayOutputStream body = new ByteArrayOutputStream();
            try (OutputStream zip = new DeflaterOutputStream(body)) {
                for (int y = 0; y < height; y++) {
                    zip.write(0);
                    for (int x = 0; x < width; x++) {
                        int argb = pixels.getArgb(x, y);
                        zip.write(argb >> 16);
                        zip.write(argb >> 8);
                        zip.write(argb);
                    }
                }
            }
            writeChunk(out, "IDAT", body.toByteArray());
            writeChunk(out, "IEND", new byte[0]);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file, e);
        }
    }

    private static void writeChunk(DataOutputStream out, String type, byte[] data)
            throws IOException {
        byte[] name = {(byte) type.charAt(0), (byte) type.charAt(1),
                (byte) type.charAt(2), (byte) type.charAt(3)};
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.writeInt(data.length);
        out.write(name);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }
}
