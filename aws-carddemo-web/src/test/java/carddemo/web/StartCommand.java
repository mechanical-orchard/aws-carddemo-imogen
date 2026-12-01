package carddemo.web;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The application started from the command line: one Maven command, run from the root of the
 * repository, that loads AWS's sample data and starts the screens. For tests that must hold for
 * the application as it is started, not for one put together inside the test.
 *
 * <p>The command line is passed to the shell unchanged. What a test
 * must choose, the port and the data directory, is given through the environment ({@code
 * SERVER_PORT}, {@code CARDDEMO_DATA_DIR}), which the application reads like any other setting.
 * Starting waits, for a bounded time, until the application answers and has loaded the sample
 * data; {@link #close()} stops it.
 */
public final class StartCommand implements AutoCloseable {

    private static final String LINE =
            "./mvnw -f aws-carddemo-web spring-boot:run -Dspring-boot.run.arguments=--carddemo.sample-data.load=true";
    private static final long START_SECONDS = 240;
    private static final Pattern PORT = Pattern.compile("Tomcat started on port (\\d+)");
    private static final Pattern LOADED = Pattern.compile("Loaded \\d+ records into \\S*transact\\.sqlite");

    private final Process process;
    private final Path output;
    private final String baseUrl;

    private StartCommand(Process process, Path output, String baseUrl) {
        this.process = process;
        this.output = output;
        this.baseUrl = baseUrl;
    }

    /** The root of the repository: the nearest directory above the working directory that holds the README and the Maven wrapper. */
    public static Path repository() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            if (Files.isRegularFile(p.resolve("README.md")) && Files.isRegularFile(p.resolve("mvnw"))) {
                return p;
            }
        }
        throw new IllegalStateException("the repository root was not found above " + Path.of("").toAbsolutePath());
    }

    /** The start command: the one line that loads the sample data and starts the application. */
    public static String line() {
        return LINE;
    }

    /**
     * Runs the start command and waits until the application it starts has loaded the
     * sample data into {@code dataDir} and listens.
     *
     * @throws IllegalStateException when the command ends, or does not get that far in time; the
     *     message carries the end of the command's output
     */
    public static StartCommand run(Path dataDir) {
        try {
            Files.createDirectories(dataDir);
            Path output = dataDir.resolve("start-command.log");
            ProcessBuilder builder = new ProcessBuilder("/bin/sh", "-c", line()).directory(repository().toFile())
                    .redirectErrorStream(true).redirectOutput(output.toFile());
            builder.environment().put("SERVER_PORT", "0");
            builder.environment().put("CARDDEMO_DATA_DIR", dataDir.toAbsolutePath().toString());
            String outer = System.getenv().getOrDefault("MAVEN_CMD_LINE_ARGS", "");
            if (Pattern.compile("(^|\\s)(-\\w*o\\w*|--offline)(\\s|$)").matcher(outer).find()) {
                // this build runs without the network, so the command it starts must as well
                builder.environment().merge("MAVEN_ARGS", "--offline", (given, offline) -> given + " " + offline);
            }
            Process process = builder.start();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(START_SECONDS);
            while (true) {
                String log = Files.readString(output);
                Matcher port = PORT.matcher(log);
                if (port.find() && LOADED.matcher(log).find()) {
                    return new StartCommand(process, output, "http://127.0.0.1:" + port.group(1));
                }
                if (!process.isAlive() || System.nanoTime() > deadline) {
                    stop(process);
                    throw new IllegalStateException("'" + line() + "' did not start the application"
                            + (process.isAlive() ? " within " + START_SECONDS + " s" : "") + ":\n" + tail(log));
                }
                TimeUnit.MILLISECONDS.sleep(250);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Where the started application listens. */
    public String baseUrl() {
        return baseUrl;
    }

    /** Everything the command has printed so far. */
    public String output() {
        try {
            return Files.readString(output);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Stops the application and the command that started it. */
    @Override
    public void close() {
        stop(process);
    }

    private static void stop(Process process) {
        List<ProcessHandle> all = new ArrayList<>(process.descendants().toList());
        all.add(process.toHandle());
        all.forEach(ProcessHandle::destroy);
        for (ProcessHandle handle : all) {
            try {
                handle.onExit().get(20, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                handle.destroyForcibly();
            } catch (ExecutionException | TimeoutException e) {
                handle.destroyForcibly();
            }
        }
    }

    private static String tail(String log) {
        return log.length() > 3000 ? log.substring(log.length() - 3000) : log;
    }
}
