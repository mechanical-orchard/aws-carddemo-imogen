package carddemo.harness;

import com.mechanicalorchard.screentest.api.Target;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Makes every screen test a comparison of the two sides. Each test runs once on the COBOL
 * program and once on the Java application with the same key presses. After each run this
 * extension stores what was shown after every step and every record of every data file; after
 * the Java run it compares the two and fails the test on any difference that is not listed in
 * the allow file.
 *
 * <p>Output, under {@code target/cross-leg/}: {@code <Class>/<test>.legacy.json} and {@code
 * .replica.json} (what each side showed and wrote), {@code <Class>/<test>.diff.txt} (the
 * differences), and one line per run in {@code results.jsonl}.
 */
public final class CrossLegExtension implements BeforeEachCallback, AfterEachCallback {

    private static final Path OUT = Path.of(System.getProperty("carddemo.harness.out", "target/cross-leg"));

    private static final Map<String, Map<String, Object>> LEGACY_RUNS = new HashMap<>();

    @Override
    public void beforeEach(ExtensionContext context) {
        StepRecorder.reset();
        StartAt start = context.getRequiredTestMethod().getAnnotation(StartAt.class);
        if (start == null) {
            start = context.getRequiredTestClass().getAnnotation(StartAt.class);
        }
        DualLegTest.startAt(start == null ? null : start.value(), start == null ? "" : start.key());
        ClockAt clock = context.getRequiredTestMethod().getAnnotation(ClockAt.class);
        if (clock == null) {
            clock = context.getRequiredTestClass().getAnnotation(ClockAt.class);
        }
        DualLegTest.clockAt(clock == null ? null : clock.value());
    }

    @Override
    @SuppressWarnings("unchecked")
    public void afterEach(ExtensionContext context) throws Exception {
        Target leg = StepRecorder.leg();
        if (leg == null) {
            return;
        }
        String cls = context.getRequiredTestClass().getSimpleName();
        String test = context.getRequiredTestMethod().getName();
        String id = cls + "#" + test;
        List<Snapshot> steps = new ArrayList<>(StepRecorder.steps());
        Map<String, Map<String, String>> data = DataDump.of(DualLegTest.dataDir());
        boolean testFailed = context.getExecutionException().isPresent();
        StepRecorder.reset();

        Map<String, Object> run = new LinkedHashMap<>();
        run.put("test", id);
        run.put("leg", leg.tag());
        run.put("start", DualLegTest.startProgram());
        run.put("start_key", DualLegTest.startKey());
        run.put("clock", DualLegTest.clock());
        run.put("failed", testFailed);
        run.put("steps", steps.stream().map(Snapshot::toMap).toList());
        run.put("data", data);
        Path dir = OUT.resolve(cls);
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(test + "." + leg.tag() + ".json"), Json.write(run));

        if (leg == Target.LEGACY) {
            LEGACY_RUNS.put(id, run);
            result(cls, test, leg, steps.size(), testFailed, null, null, 0);
            return;
        }

        Map<String, Object> legacy = LEGACY_RUNS.get(id);
        if (legacy == null) {
            Path stored = dir.resolve(test + ".legacy.json");
            if (Files.exists(stored)) {
                legacy = (Map<String, Object>) Json.read(Files.readString(stored));
            }
        }
        if (legacy == null) {
            result(cls, test, leg, steps.size(), testFailed, null, null, 0);
            if (!Boolean.getBoolean("carddemo.harness.allow-uncompared") && !testFailed) {
                throw new AssertionError(id + ": nothing to compare with: the COBOL side of this test has not run."
                        + " Run both sides, or keep target/cross-leg from a run of the COBOL side.");
            }
            return;
        }
        AllowList allow = AllowList.forTestClass(cls);
        List<Snapshot> legacySteps = ((List<Map<String, Object>>) legacy.get("steps")).stream().map(Snapshot::fromMap).toList();
        List<CrossLegDiff.Difference> all = new ArrayList<>(CrossLegDiff.screens(test, legacySteps, steps, allow));
        all.addAll(CrossLegDiff.data(test, (Map<String, Map<String, String>>) legacy.get("data"), data, allow));
        List<CrossLegDiff.Difference> open = all.stream().filter(d -> d.allowedBy() == null).toList();
        long allowed = all.size() - open.size();

        StringBuilder report = new StringBuilder();
        report.append(id).append(": ").append(open.size()).append(" difference(s), ").append(allowed)
                .append(" allowed, ").append(steps.size()).append(" step(s) compared\n");
        if (Boolean.TRUE.equals(legacy.get("failed"))) {
            report.append("note: this test failed on the COBOL side\n");
        }
        for (CrossLegDiff.Difference d : all) {
            report.append(d.allowedBy() == null ? "  DIFF    " : "  allowed ").append(d.describe());
            if (d.allowedBy() != null) {
                report.append("  [").append(d.allowedBy()).append("]");
            }
            report.append('\n');
        }
        for (String note : allow.ignored()) {
            report.append("  note: ").append(note).append('\n');
        }
        Files.writeString(dir.resolve(test + ".diff.txt"), report.toString());
        result(cls, test, leg, steps.size(), testFailed, open.size(), (int) allowed,
                (int) all.stream().filter(d -> d.kind().equals("data")).count());

        if (!open.isEmpty() && !testFailed) {
            StringBuilder msg = new StringBuilder("The Java side differs from the COBOL side in " + id + ":\n");
            open.stream().limit(15).forEach(d -> msg.append("  ").append(d.describe()).append('\n'));
            if (open.size() > 15) {
                msg.append("  ... ").append(open.size() - 15).append(" more in ")
                        .append(dir.resolve(test + ".diff.txt")).append('\n');
            }
            throw new AssertionError(msg.toString());
        }
    }

    private static void result(String cls, String test, Target leg, int steps, boolean failed, Integer open,
            Integer allowed, int dataDiffs) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("class", cls);
        line.put("test", test);
        line.put("leg", leg.tag());
        line.put("steps", steps);
        line.put("failed", failed);
        line.put("differences", open);
        line.put("allowed", allowed);
        line.put("data_differences", dataDiffs);
        try {
            Files.createDirectories(OUT);
            Files.writeString(OUT.resolve("results.jsonl"), Json.write(line) + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
