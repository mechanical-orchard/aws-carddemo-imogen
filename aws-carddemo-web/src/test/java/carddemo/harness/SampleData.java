package carddemo.harness;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * The sample data shipped with CardDemo (the EBCDIC files under {@code app/data/EBCDIC}), for
 * tests that walk through the application the way a user would. All fields of these files are
 * character or zoned-decimal data, so converting the characters converts the records.
 */
public final class SampleData {

    private static final Map<ScreenData.File, String> SOURCES = Map.of(
            ScreenData.File.USRSEC, "AWS.M2.CARDDEMO.USRSEC.PS",
            ScreenData.File.ACCTDAT, "AWS.M2.CARDDEMO.ACCTDATA.PS",
            ScreenData.File.CARDDAT, "AWS.M2.CARDDEMO.CARDDATA.PS",
            ScreenData.File.CCXREF, "AWS.M2.CARDDEMO.CARDXREF.PS",
            ScreenData.File.CUSTDAT, "AWS.M2.CARDDEMO.CUSTDATA.PS",
            ScreenData.File.TRANSACT, "AWS.M2.CARDDEMO.DALYTRAN.PS");

    /** A sample administrator and a sample regular user; every sample password is PASSWORD. */
    public static final String ADMIN = "ADMIN001";

    public static final String USER = "USER0001";
    public static final String PASSWORD = "PASSWORD";

    private SampleData() {}

    /** Adds every record of the sample files to the fixture. */
    public static ScreenData load(ScreenData data) {
        Path dir = directory();
        Charset ebcdic = Charset.forName("IBM037");
        SOURCES.forEach((file, name) -> {
            try {
                byte[] all = Files.readAllBytes(dir.resolve(name));
                int len = file.recordLength();
                if (all.length % len != 0) {
                    throw new IllegalStateException(name + " is not a whole number of " + len + "-byte records");
                }
                for (int at = 0; at < all.length; at += len) {
                    data.add(file, new String(all, at, len, ebcdic).getBytes(StandardCharsets.ISO_8859_1));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        return data;
    }

    /**
     * Where the sample files are: the environment variable {@code CARDDEMO_SAMPLE_DATA_DIR}, else
     * the nearest {@code mainframe-src/app/data/EBCDIC} at or above the working directory (a
     * checkout of AWS's CardDemo beside this repository).
     */
    static Path directory() {
        String env = System.getenv("CARDDEMO_SAMPLE_DATA_DIR");
        if (env != null && !env.isBlank()) {
            return Path.of(env);
        }
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path candidate = p.resolve("mainframe-src/app/data/EBCDIC");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("CardDemo sample data not found; set CARDDEMO_SAMPLE_DATA_DIR");
    }
}
