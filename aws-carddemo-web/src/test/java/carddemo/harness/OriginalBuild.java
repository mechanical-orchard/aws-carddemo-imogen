package carddemo.harness;

import java.nio.file.Files;
import java.nio.file.Path;

/** Locates the original COBOL application, compiled, which the tests run beside the Java. */
final class OriginalBuild {

    private OriginalBuild() {}

    /**
     * The directory holding the {@code cardemo} executable: the environment variable {@code
     * CARDDEMO_ORIGINAL_DIR}, else the nearest {@code target/original-screens} at or above the
     * working directory, which is where {@code scripts/build-original-screens.sh} writes it.
     */
    static Path directory() {
        String env = System.getenv("CARDDEMO_ORIGINAL_DIR");
        if (env != null && !env.isBlank()) {
            return Path.of(env);
        }
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path candidate = p.resolve("target").resolve("original-screens");
            if (Files.isExecutable(candidate.resolve("cardemo"))) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "The compiled COBOL application was not found. Build it with"
                        + " scripts/build-original-screens.sh, or set CARDDEMO_ORIGINAL_DIR to the directory"
                        + " that holds the cardemo executable.");
    }
}
