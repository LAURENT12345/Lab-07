import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small helper for the text files in the data folder (one JSON-like object per line). */
public final class DataStore {
    public static final Path DATA_DIR = Paths.get("data");
    public static final Path USERS = DATA_DIR.resolve("users.txt");
    public static final Path PRODUCTS = DATA_DIR.resolve("products.txt");
    public static final Path ORDERS = DATA_DIR.resolve("orders.txt");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy_HH:mm:ss");
    private static final Pattern FIELD =
            Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}\\s]+))");

    private DataStore() { }

    public static String now() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    public static String format(LocalDateTime time) {
        return time.format(TIME_FORMAT);
    }

    /** Returns the non-empty lines of a file, or an empty list if the file does not exist. */
    public static List<String> readLines(Path file) {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try {
            List<String> result = new ArrayList<>();
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    result.add(line.trim());
                }
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    public static void writeLines(Path file, List<String> lines) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file, e);
        }
    }

    /** Reads the "key":"value" or "key":number pairs of one line. */
    public static Map<String, String> parse(String line) {
        Map<String, String> map = new HashMap<>();
        Matcher m = FIELD.matcher(line);
        while (m.find()) {
            map.put(m.group(1), m.group(2) != null ? m.group(2) : m.group(3));
        }
        return map;
    }
}