import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Main {

    private static final String SEARCH_TEXT = "ERROR";
    private static final String INPUT_DIR = "logs";
    private static final String OUTPUT_FILE = "results.txt";

    public static void main(String[] args) throws Exception {

        // Create thread pool
        ExecutorService executor = Executors.newFixedThreadPool(8);

        // Get all files recursively from logs folder
        List<Path> files;
        try (Stream<Path> paths = Files.walk(Paths.get(INPUT_DIR))) {
            files = paths
                    .filter(Files::isRegularFile)
                    .collect(Collectors.toList());
        }

        // Submit tasks (each file processed in separate thread)
        List<Future<List<String>>> futures = new ArrayList<>();

        for (Path file : files) {
            futures.add(executor.submit(() -> searchInFile(file)));
        }

        // Write results (single thread → no locking needed)
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(OUTPUT_FILE))) {

            for (Future<List<String>> future : futures) {
                List<String> matches = future.get();

                for (String line : matches) {
                    writer.write(line);
                    writer.newLine();
                }
            }
        }

        executor.shutdown();
        System.out.println("✅ Done. Results written to " + OUTPUT_FILE);
    }

    // Search logic (no IntStream → simpler & safer)
    private static List<String> searchInFile(Path file) {
        List<String> results = new ArrayList<>();

        try {
            List<String> lines = Files.readAllLines(file);

            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).contains(SEARCH_TEXT)) {
                    results.add(file + ":" + (i + 1) + ":" + lines.get(i));
                }
            }

        } catch (IOException e) {
            System.err.println("Error reading file: " + file);
        }

        return results;
    }
}