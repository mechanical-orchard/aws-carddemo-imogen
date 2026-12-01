package carddemo.harness;

import com.mechanicalorchard.screentest.oracle.MocobcOracle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Base class of the screen tests. Starts the two sides once per test class — the COBOL program
 * as a 3270 application and the Java web application — on the same data files and with the same
 * fixed clock, and writes fresh data files before every run of every test.
 *
 * <p>A test class extends this class, carries {@code @ScreenTest(config = HarnessConfig.class)},
 * overrides {@link #seed(ScreenData)} with the records its tests start from, and declares its
 * tests as {@code @TestTemplate void name(ScreenTestContext screen)}. Every test starts at the
 * sign-on screen unless it carries {@link StartAt}, which starts both sides at another program
 * with nothing carried over, and at {@link #FIXED_INSTANT} unless it carries {@link ClockAt}.
 * What the two sides show and write is compared by {@link CrossLegExtension}; assertions in the
 * test body state what the behavior under test is.
 *
 * <p>Each test runs twice, once on each side, and one such run is called a leg. In the names of
 * this package the "legacy" leg is the run on the COBOL program and the "replica" leg is the run
 * on the Java.
 */
@ExtendWith(CrossLegExtension.class)
public abstract class DualLegTest {

    /** The moment both sides believe it is unless a test carries {@link ClockAt}: 15 January 2024, 08:30:00. */
    public static final String FIXED_INSTANT = "2024-01-15T08:30:00Z";

    /** The CICS region names the screens show (in the Java, on the sign-on screen). */
    public static final String APPLID = "CARDDEMO";

    public static final String SYSID = "CICS";

    /** The program every test starts at unless it carries {@link StartAt}. */
    public static final String SIGN_ON = "COSGN00C";

    private static Path dataDir;
    private static MocobcOracle cobol;
    private static AutoCloseable java;

    /** COBOL regions that open on another program or run at another moment; started on first use. */
    private static final Map<String, MocobcOracle> otherCobol = new LinkedHashMap<>();

    /** Java applications running at another moment, by moment; started on first use. */
    private static final Map<String, WebApp> otherJava = new LinkedHashMap<>();

    /** The program and transaction id of the tests' own clear screen for a start with a key (COLDKEY.cbl). */
    private static final String CLEAR_SCREEN_PROGRAM = "COLDKEY";

    private static final String CLEAR_SCREEN_TRANSACTION = "CKEY";

    private static String startProgram = SIGN_ON;
    private static String startKey = "";
    private static String clock = FIXED_INSTANT;

    /** Sets where the next test starts: a program or its transaction id; null for the sign-on screen. */
    static void startAt(String programOrTransaction, String key) {
        startKey = "";
        if (programOrTransaction == null) {
            startProgram = SIGN_ON;
            return;
        }
        if (!key.matches("|ENTER|CLEAR|PA1|PA2|F([1-9]|1[0-9]|2[0-4])")) {
            startProgram = SIGN_ON;
            throw new IllegalArgumentException(
                    "@StartAt(key = \"" + key + "\"): not ENTER, F1 to F24, CLEAR, PA1 or PA2");
        }
        ScreenCatalog catalog = ScreenCatalog.get();
        for (String program : catalog.screens().keySet()) {
            if (program.equals(programOrTransaction) || programOrTransaction.equals(catalog.transactionId(program))) {
                if (catalog.url(program) == null || catalog.transactionId(program) == null) {
                    break;
                }
                startProgram = program;
                startKey = key;
                return;
            }
        }
        startProgram = SIGN_ON;
        throw new IllegalArgumentException("@StartAt(\"" + programOrTransaction
                + "\"): not a program or transaction id of harness/routes.json");
    }

    /** Sets the moment the next test runs at, as {@code 2024-12-31T23:59:30Z}; null for {@link #FIXED_INSTANT}. */
    static void clockAt(String instant) {
        clock = FIXED_INSTANT;
        if (instant != null) {
            try {
                clock = Instant.parse(instant).toString();
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "@ClockAt(\"" + instant + "\"): not a moment of the form 2024-12-31T23:59:30Z", e);
            }
        }
    }

    /** The program the running test starts at. */
    static String startProgram() {
        return startProgram;
    }

    /** The key the running test starts its program with; empty when it starts as a terminal connecting does. */
    static String startKey() {
        return startKey;
    }

    /** True when the Java side of the running test starts with a posted key instead of opening a page. */
    static boolean javaStartsWithAKey() {
        return !startKey.isEmpty() && !startKey.equals("ENTER");
    }

    /** The moment the running test runs at. */
    static String clock() {
        return clock;
    }

    /** True when the running test starts at the sign-on screen at {@link #FIXED_INSTANT}. */
    static boolean startsAsUsual() {
        return startProgram.equals(SIGN_ON) && clock.equals(FIXED_INSTANT) && startKey.isEmpty();
    }

    /** The port of a COBOL region, on the data files of this class, for the running test. */
    static int cobolPort() {
        if (startsAsUsual()) {
            return cobol.port();
        }
        String program = startProgram;
        String at = clock;
        boolean clearScreen = !startKey.isEmpty();
        return otherCobol.computeIfAbsent(program + " " + at + (clearScreen ? " clear screen" : ""),
                k -> startCobol(dataDir, program, at, clearScreen)).port();
    }

    /** The address the browser opens for the running test: no page when the test starts with a posted key. */
    static String javaUrl() {
        return javaStartsWithAKey() ? "about:blank" : javaStartAddress();
    }

    /** The address of the program the running test starts at, in the Java application for its moment. */
    static String javaStartAddress() {
        String at = clock;
        String base = at.equals(FIXED_INSTANT)
                ? HarnessConfig.replicaUrl()
                : otherJava.computeIfAbsent(
                        at, k -> WebApp.start(dataDir, Map.of("carddemo.clock.fixed-instant", at))).baseUrl();
        return startProgram.equals(SIGN_ON) && startKey.isEmpty() ? base : base + ScreenCatalog.get().url(startProgram);
    }

    /** The directory holding the data files of the running test class. */
    public static Path dataDir() {
        return dataDir;
    }

    /** The records every test of the class starts from. */
    protected void seed(ScreenData data) {}

    /** Replaces the data files inside a test, before its first key press. */
    protected final void reseed(Consumer<ScreenData> records) {
        ScreenData data = new ScreenData(dataDir);
        records.accept(data);
        data.write();
        resetQueues();
    }

    @BeforeEach
    void writeDataFiles() {
        ScreenData data = new ScreenData(dataDir);
        seed(data);
        data.write();
        resetQueues();
    }

    private static void resetQueues() {
        try {
            Files.deleteIfExists(jobQueueFile());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static Path jobQueueFile() {
        return dataDir.resolve("JOBS.queue");
    }

    @BeforeAll
    static void startBothSides() throws Exception {
        dataDir = Files.createDirectories(
                Path.of("target", "screen-data").toAbsolutePath()).resolve("run-" + ProcessHandle.current().pid());
        Files.createDirectories(dataDir);
        new ScreenData(dataDir).write();
        String targets = System.getProperty("screentest.target", "legacy,replica");
        if (targets.isBlank() || targets.contains("legacy")) {
            cobol = startCobol(dataDir, SIGN_ON, FIXED_INSTANT, false);
            System.setProperty(HarnessConfig.LEGACY_PORT, Integer.toString(cobol.port()));
        }
        if (targets.isBlank() || targets.contains("replica")) {
            WebApp app = WebApp.start(dataDir);
            java = app;
            System.setProperty(HarnessConfig.REPLICA_URL, app.baseUrl());
        }
    }

    @AfterAll
    static void stopBothSides() throws Exception {
        if (java != null) {
            java.close();
            java = null;
        }
        for (WebApp app : otherJava.values()) {
            app.close();
        }
        otherJava.clear();
        for (MocobcOracle region : otherCobol.values()) {
            region.close();
        }
        otherCobol.clear();
        if (cobol != null) {
            cobol.close();
            cobol = null;
        }
    }

    private static MocobcOracle startCobol(Path dataDir, String firstProgram, String instant, boolean clearScreen) {
        Path originalDir = OriginalBuild.directory();
        Map<String, String> env = new LinkedHashMap<>();
        for (ScreenData.File f : ScreenData.File.values()) {
            env.put("CICS_DATASET_" + f.name(), dataDir.resolve(f.fileName).toString());
        }
        for (ScreenData.AlternateIndex ix : ScreenData.AlternateIndex.values()) {
            env.put("CICS_DATASET_" + ix.name(), dataDir.resolve(ix.fileName).toString());
        }
        env.put("CICS_TD_QUEUE_JOBS", jobQueueFile().toString());
        if (clearScreen) {
            // the region opens on the tests' own clear screen, which names the program's transaction as the next one
            env.put("CICS_TRANSID_MAP", ScreenCatalog.get().transactionMap()
                    + "," + CLEAR_SCREEN_PROGRAM + ":" + CLEAR_SCREEN_TRANSACTION);
            env.put("CICS_INITIAL_TRANSID", CLEAR_SCREEN_TRANSACTION);
            env.put("CICS_INITPARM", ScreenCatalog.get().transactionId(firstProgram));
        } else {
            env.put("CICS_TRANSID_MAP", ScreenCatalog.get().transactionMap());
            env.put("CICS_INITIAL_TRANSID", ScreenCatalog.get().transactionId(firstProgram));
        }
        env.put("COB_CURRENT_DATE", DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .withZone(ZoneOffset.UTC).format(Instant.parse(instant)));
        env.put("CICS_APPLID", APPLID);
        env.put("CICS_SYSID", SYSID);
        // Optional: when the environment variable CARDDEMO_COBOL_COVERAGE_DIR names a directory and
        // the build of the original includes the helper library libflush.so, the original records
        // in that directory which of its lines ran. The library is preloaded so that the record is
        // written out when the program ends. Without the variable nothing is recorded.
        Path flush = originalDir.resolve("libflush.so");
        Path coverage = System.getenv("CARDDEMO_COBOL_COVERAGE_DIR") == null
                ? null : Path.of(System.getenv("CARDDEMO_COBOL_COVERAGE_DIR"));
        MocobcOracle.Builder builder = MocobcOracle.builder(originalDir.resolve("cardemo"))
                .logPrefix(firstProgram.equals(SIGN_ON) && instant.equals(FIXED_INSTANT)
                        ? "cobol" : "cobol-" + firstProgram + "-" + instant + (clearScreen ? "-key" : ""))
                .startupTimeout(Duration.ofSeconds(30));
        if (coverage != null && Files.exists(flush)) {
            env.put("LD_PRELOAD", flush.toString());
            builder.coverageDir(coverage);
        }
        return builder.env(env).start();
    }
}
