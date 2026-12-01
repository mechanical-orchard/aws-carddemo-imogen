package carddemo.interest;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Saved copies of what a whole job leaves on one business day, and the comparison of a new run
 * with them.
 *
 * <p>The copies live in the test resources, one folder per day, one text file per output. A run
 * that differs from its copies fails with every difference named. When a change of output is
 * intended, a maintainer regenerates the copies deliberately by running the tests with
 * {@code -Dsnapshots.update=true}, reads them and commits them.
 */
final class Snapshot {

    /** The system property that rewrites the saved copies instead of comparing with them. */
    static final String UPDATE = "snapshots.update";

    private static final Path ROOT = Path.of("src/test/resources/carddemo/jobs/intcalc/snapshots");
    private static final Charset CODE_PAGE_037 = Charset.forName("IBM037");
    private static final int BYTES_PER_LINE = 32;

    private final Path folder;

    private Snapshot(Path folder) {
        this.folder = folder;
    }

    /** The saved copies of one business day. */
    static Snapshot of(String day) {
        return new Snapshot(ROOT.resolve(day));
    }

    /**
     * Compares each output (file name to its text) with its saved copy, or saves them all when
     * {@link #UPDATE} is set. An output that has no saved copy, and a saved copy that no output
     * matches, are differences too.
     */
    void matches(Map<String, String> outputs) throws IOException {
        if (Boolean.getBoolean(UPDATE)) {
            save(outputs);
            return;
        }
        List<String> differences = new ArrayList<>();
        TreeSet<String> saved = savedNames();
        for (String name : new TreeSet<>(outputs.keySet())) {
            Path copy = folder.resolve(name);
            if (!saved.remove(name)) {
                differences.add(name + ": no saved copy at " + copy);
            } else if (!Files.readString(copy, StandardCharsets.UTF_8).equals(outputs.get(name))) {
                differences.add(name + ": differs from " + copy + firstDifference(
                        Files.readString(copy, StandardCharsets.UTF_8), outputs.get(name)));
            }
        }
        for (String name : saved) {
            differences.add(name + ": saved at " + folder.resolve(name) + " but the run no longer leaves it");
        }
        if (!differences.isEmpty()) {
            throw new AssertionError("The run differs from its saved copies in " + folder + ":\n  "
                    + String.join("\n  ", differences)
                    + "\nIf the change is intended, regenerate the copies with -D" + UPDATE
                    + "=true, read them and commit them.");
        }
    }

    /**
     * A dataset as an exact dump: each record in turn, 32 bytes to a line, each line its offset
     * in the record, the bytes in hex and the same bytes as code page 037 text (a byte that is not
     * a printable character shows as a dot).
     */
    static String dump(String dataset, List<byte[]> records) {
        StringBuilder text = new StringBuilder();
        text.append(dataset).append(": ").append(records.size()).append(records.size() == 1 ? " record" : " records")
                .append('\n');
        for (int number = 0; number < records.size(); number++) {
            byte[] record = records.get(number);
            text.append("record ").append(number + 1).append(", ").append(record.length).append(" bytes\n");
            for (int at = 0; at < record.length; at += BYTES_PER_LINE) {
                int end = Math.min(at + BYTES_PER_LINE, record.length);
                StringBuilder hex = new StringBuilder();
                for (int i = at; i < end; i++) {
                    if (i > at && (i - at) % 4 == 0) {
                        hex.append(' ');
                    }
                    hex.append(String.format("%02X", record[i] & 0xFF));
                }
                text.append(String.format("  %04d  %-71s  |%s|%n", at, hex, printable(record, at, end)));
            }
        }
        return text.toString();
    }

    /** A dataset the run did not leave at all. */
    static String absent(String dataset) {
        return dataset + ": not written\n";
    }

    private static String printable(byte[] record, int from, int to) {
        String decoded = new String(record, from, to - from, CODE_PAGE_037);
        StringBuilder text = new StringBuilder();
        for (char c : decoded.toCharArray()) {
            text.append(c >= 0x20 && c < 0x7F ? c : '.');
        }
        return text.toString();
    }

    private static String firstDifference(String saved, String actual) {
        List<String> savedLines = saved.lines().toList();
        List<String> actualLines = actual.lines().toList();
        for (int i = 0; i < Math.max(savedLines.size(), actualLines.size()); i++) {
            String was = i < savedLines.size() ? savedLines.get(i) : "(nothing)";
            String now = i < actualLines.size() ? actualLines.get(i) : "(nothing)";
            if (!was.equals(now)) {
                return String.format(", first at line %d:%n      saved: %s%n      run:   %s", i + 1, was, now);
            }
        }
        return "";
    }

    private TreeSet<String> savedNames() throws IOException {
        TreeSet<String> names = new TreeSet<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                files.filter(Files::isRegularFile).forEach(file -> names.add(file.getFileName().toString()));
            }
        }
        return names;
    }

    private void save(Map<String, String> outputs) throws IOException {
        Files.createDirectories(folder);
        for (String name : savedNames()) {
            if (!outputs.containsKey(name)) {
                Files.delete(folder.resolve(name));
            }
        }
        for (Map.Entry<String, String> output : outputs.entrySet()) {
            Files.writeString(folder.resolve(output.getKey()), output.getValue(), StandardCharsets.UTF_8);
        }
    }
}
