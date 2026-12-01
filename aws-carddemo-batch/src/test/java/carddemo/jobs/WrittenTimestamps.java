package carddemo.jobs;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads back the date-and-time stamps a job wrote into one of its output files. */
public final class WrittenTimestamps {

    private static final Charset EBCDIC = Charset.forName("IBM037");

    private WrittenTimestamps() {}

    /**
     * Every stamp in {@code file} that matches {@code regex}, parsed with {@code pattern}.
     * The records hold EBCDIC text, so the file is decoded as code page 037 before matching.
     */
    public static List<LocalDateTime> in(Path file, String regex, String pattern) throws IOException {
        String text = new String(Files.readAllBytes(file), EBCDIC);
        DateTimeFormatter format = DateTimeFormatter.ofPattern(pattern);
        List<LocalDateTime> found = new ArrayList<>();
        Matcher matcher = Pattern.compile(regex).matcher(text);
        while (matcher.find()) {
            found.add(LocalDateTime.parse(matcher.group(), format));
        }
        return found;
    }

    /** Every stamp in {@code file} that matches {@code regex}, as written. */
    public static List<String> text(Path file, String regex) throws IOException {
        String text = new String(Files.readAllBytes(file), EBCDIC);
        List<String> found = new ArrayList<>();
        Matcher matcher = Pattern.compile(regex).matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }
}
