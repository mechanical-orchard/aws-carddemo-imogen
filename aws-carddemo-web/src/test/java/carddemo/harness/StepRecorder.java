package carddemo.harness;

import com.mechanicalorchard.screentest.api.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Collects the snapshots of the test that is running. One test runs at a time in a JVM (the
 * screen-test library is not thread-safe), so the state is static.
 */
final class StepRecorder {

    private static Target leg;
    private static List<Snapshot> steps = new ArrayList<>();

    private StepRecorder() {}

    /** Called when a side connects: starts a new recording with the screen it opens on. */
    static void start(Target target, Function<String, Snapshot> snapshot) {
        leg = target;
        steps = new ArrayList<>();
        record("connect", snapshot);
    }

    static void record(String action, Function<String, Snapshot> snapshot) {
        try {
            steps.add(snapshot.apply(action));
        } catch (RuntimeException e) {
            steps.add(new Snapshot(action, "<unreadable>", java.util.Map.of(), String.valueOf(e)));
        }
    }

    static Target leg() {
        return leg;
    }

    static List<Snapshot> steps() {
        return steps;
    }

    static void reset() {
        leg = null;
        steps = new ArrayList<>();
    }
}
