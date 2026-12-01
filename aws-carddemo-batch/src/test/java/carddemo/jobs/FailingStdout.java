package carddemo.jobs;

import java.io.PrintStream;

/**
 * A stdout that throws when the program under test prints a chosen line. Job tests use it to
 * make a program fail with an error it does not handle.
 */
public final class FailingStdout extends PrintStream {

    private final String marker;

    private FailingStdout(PrintStream delegate, String marker) {
        super(delegate, true);
        this.marker = marker;
    }

    public static PrintStream throwingOn(String marker, PrintStream delegate) {
        return new FailingStdout(delegate, marker);
    }

    @Override
    public void println(String line) {
        if (line != null && line.contains(marker)) {
            throw new IllegalStateException("unexpected error at: " + marker);
        }
        super.println(line);
    }
}
