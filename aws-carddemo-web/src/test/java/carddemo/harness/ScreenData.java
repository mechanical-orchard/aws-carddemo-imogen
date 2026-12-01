package carddemo.harness;

import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Writes the data files a test starts from. Each test names the records it needs; {@link
 * #write()} replaces every file, so a test never sees another test's data.
 *
 * <p>Both sides read the same files. The two alternate indexes of the original (cards by
 * account, cross-references by account) allow several records per account. The COBOL side reads
 * an alternate index as a separate file keyed by account, which can hold only one record per
 * account: when a fixture has more, the extra records are left out of that separate file and
 * reported by {@link #recordsLeftOutOfAlternateIndexFiles()}.
 */
public final class ScreenData {

    /** The data files of the application. */
    public enum File {
        USRSEC("usrsec", 80, 0, 8),
        ACCTDAT("acctdat", 300, 0, 11),
        CARDDAT("carddat", 150, 0, 16),
        CCXREF("ccxref", 50, 0, 16),
        CUSTDAT("custdat", 500, 0, 9),
        TRANSACT("transact", 350, 0, 16);

        final String fileName;
        final int recordLength;
        final int keyOffset;
        final int keyLength;

        File(String fileName, int recordLength, int keyOffset, int keyLength) {
            this.fileName = fileName;
            this.recordLength = recordLength;
            this.keyOffset = keyOffset;
            this.keyLength = keyLength;
        }

        public Path in(Path dir) {
            return dir.resolve(fileName + ".sqlite");
        }

        public int recordLength() {
            return recordLength;
        }
    }

    /** An alternate index: the same records, found by another key that need not be unique. */
    public enum AlternateIndex {
        CARDAIX("cardaix", File.CARDDAT, 16, 11),
        CXACAIX("cxacaix", File.CCXREF, 25, 11);

        final String fileName;
        final File base;
        final int keyOffset;
        final int keyLength;

        AlternateIndex(String fileName, File base, int keyOffset, int keyLength) {
            this.fileName = fileName;
            this.base = base;
            this.keyOffset = keyOffset;
            this.keyLength = keyLength;
        }
    }

    private final Path dir;
    private final Map<File, List<byte[]>> records = new EnumMap<>(File.class);
    private final List<String> leftOut = new ArrayList<>();

    public ScreenData(Path dir) {
        this.dir = dir;
        for (File f : File.values()) {
            records.put(f, new ArrayList<>());
        }
    }

    /** Adds a record given as text; it is padded with blanks to the file's record length. */
    public ScreenData add(File file, String text) {
        return add(file, text.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** Adds a record given as bytes; a short record is padded with blanks. */
    public ScreenData add(File file, byte[] record) {
        if (record.length > file.recordLength) {
            throw new IllegalArgumentException(
                    file + " record is " + record.length + " bytes, longer than " + file.recordLength);
        }
        byte[] full = new byte[file.recordLength];
        Arrays.fill(full, (byte) ' ');
        System.arraycopy(record, 0, full, 0, record.length);
        records.get(file).add(full);
        return this;
    }

    public List<String> recordsLeftOutOfAlternateIndexFiles() {
        return List.copyOf(leftOut);
    }

    /** Replaces every data file with the records added so far. */
    public void write() {
        try {
            Files.createDirectories(dir);
            for (File f : File.values()) {
                writeCluster(f.in(dir), f.fileName, f.keyOffset, f.keyLength, sorted(records.get(f), f.keyOffset, f.keyLength));
            }
            for (AlternateIndex ix : AlternateIndex.values()) {
                Set<String> seen = new LinkedHashSet<>();
                List<byte[]> unique = new ArrayList<>();
                for (byte[] r : sorted(records.get(ix.base), ix.base.keyOffset, ix.base.keyLength)) {
                    String key = HexFormat.of().formatHex(r, ix.keyOffset, ix.keyOffset + ix.keyLength);
                    if (seen.add(key)) {
                        unique.add(r);
                    } else {
                        leftOut.add(ix + " " + new String(r, ix.keyOffset, ix.keyLength, StandardCharsets.ISO_8859_1));
                    }
                }
                writeCluster(dir.resolve(ix.fileName + ".sqlite"), ix.fileName, ix.keyOffset, ix.keyLength,
                        sorted(unique, ix.keyOffset, ix.keyLength));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (Exception e) {
            throw new IllegalStateException("could not write the test data files in " + dir, e);
        }
    }

    private static List<byte[]> sorted(List<byte[]> in, int off, int len) {
        List<byte[]> out = new ArrayList<>(in);
        out.sort(Comparator.comparing((byte[] r) -> HexFormat.of().formatHex(r, off, off + len)));
        return out;
    }

    private static void writeCluster(Path file, String name, int keyOffset, int keyLength, List<byte[]> rows)
            throws Exception {
        String table = name.toUpperCase(java.util.Locale.ROOT);
        VsamClusterDefinition cluster =
                VsamClusterDefinition.builder(table).primaryKey("pk", keyOffset, keyLength).build();
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(file.toString())) {
            if (admin.clusterExists(table)) {
                admin.deleteCluster(table);
            }
            admin.defineCluster(cluster);
        }
        try (VsamSqliteFile out = new VsamSqliteFile(file.toString())) {
            out.openOutput(table);
            for (byte[] row : rows) {
                out.write(row);
            }
        }
    }
}
