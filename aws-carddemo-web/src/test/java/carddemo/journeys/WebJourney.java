package carddemo.journeys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import carddemo.harness.DataDump;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

/**
 * What the journeys share that only a browser can make: a session cookie kept after signing
 * off, an address asked for directly, two tabs. The application runs on the sample data shipped
 * with CardDemo, written anew before every journey, at 15 January 2024, 08:30:00.
 */
abstract class WebJourney {

    static final String USER = "USER0001";
    static final String ADMIN = "ADMIN001";
    static final String PASSWORD = "PASSWORD";

    /** The address of the sign-on screen, where the root of the application leads. */
    static final String SIGN_ON = "/signon";

    private static Path dir;
    private static WebApp app;

    @BeforeAll
    static void start() throws IOException {
        dir = Files.createDirectories(
                Path.of("target", "screen-data", "journey-" + ProcessHandle.current().pid()).toAbsolutePath());
        SampleData.load(new ScreenData(dir)).write();
        app = WebApp.start(dir);
    }

    @AfterAll
    static void stop() {
        if (app != null) {
            app.close();
            app = null;
        }
    }

    @BeforeEach
    void sampleData() {
        SampleData.load(new ScreenData(dir)).write();
    }

    /** Writes the sample data anew together with further records, for a journey that starts from more than the sample. */
    static void sampleDataWith(Consumer<ScreenData> furtherRecords) {
        ScreenData data = SampleData.load(new ScreenData(dir));
        furtherRecords.accept(data);
        data.write();
    }

    /** A browser that has asked the application for nothing yet. */
    static Browser browser() {
        return new Browser(app.baseUrl());
    }

    /** A browser that holds nothing but the given cookies. */
    static Browser browserWith(Map<String, String> cookies) {
        return Browser.withCookies(app.baseUrl(), cookies);
    }

    /** A browser in which a user of the sample data has signed on; it shows the menu the sign-on leads to. */
    static Browser signedOn(String userId, String menu) {
        Browser browser = browser().open(SIGN_ON);
        assertEquals("COSGN00C", browser.program());
        browser.press("ENTER", "USERID", userId, "PASSWD", PASSWORD);
        assertEquals(menu, browser.program(), userId + " signed on");
        return browser;
    }

    /** Every record of every data file as hex, by file name and key. */
    static Map<String, Map<String, String>> records() {
        return DataDump.of(dir);
    }

    /**
     * A record of a data file as text, one character for each byte.
     *
     * @param file the name of the file, as ACCTDAT
     * @param key the key of the record as text
     */
    static String record(String file, String key) {
        String hex = records().get(file).get(HexFormat.of().formatHex(key.getBytes(StandardCharsets.ISO_8859_1)));
        return hex == null ? null : new String(HexFormat.of().parseHex(hex), StandardCharsets.ISO_8859_1);
    }

    /**
     * Asserts that the data files are as they were but for the records named, each as the name
     * of its file, a colon and its key: no other record was written, added or removed.
     */
    static void assertOnlyWritten(Map<String, Map<String, String>> before, String... filesAndKeys) {
        Map<String, Map<String, String>> expected = new LinkedHashMap<>();
        before.forEach((file, records) -> expected.put(file, new LinkedHashMap<>(records)));
        Map<String, Map<String, String>> now = new LinkedHashMap<>();
        records().forEach((file, records) -> now.put(file, new LinkedHashMap<>(records)));
        for (String written : filesAndKeys) {
            String file = written.substring(0, written.indexOf(':'));
            String key = HexFormat.of().formatHex(written.substring(file.length() + 1).getBytes(StandardCharsets.ISO_8859_1));
            assertNotEquals(expected.get(file).remove(key), now.get(file).remove(key), written + " was written");
        }
        assertEquals(expected, now, "the records that were not to be written");
    }
}
