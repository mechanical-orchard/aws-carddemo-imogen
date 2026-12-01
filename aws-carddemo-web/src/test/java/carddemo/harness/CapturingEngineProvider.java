package carddemo.harness;

import com.mechanicalorchard.screentest.api.Target;
import com.mechanicalorchard.screentest.config.ScreenTestConfiguration;
import com.mechanicalorchard.screentest.engine.Engine;
import com.mechanicalorchard.screentest.engine.legacy.LegacyEngine;
import com.mechanicalorchard.screentest.engine.legacy.LegacyEngineProvider;
import com.mechanicalorchard.screentest.engine.replica.ReplicaEngine;
import com.mechanicalorchard.screentest.engine.replica.ReplicaEngineProvider;
import com.mechanicalorchard.screentest.runner.EngineProvider;

/**
 * Supplies the screen-test library with engines that record what each side shows after every
 * step. Registered through {@code META-INF/services}; the test classes directory precedes the
 * library on the class path, so this provider is found before the library's own.
 *
 * <p>A test carrying {@link StartAt} or {@link ClockAt} gets engines that open on that program
 * and at that moment: the terminal connects to a COBOL region started for it, the browser opens
 * that program's page of a Java application started for it. When the start names a key other
 * than Enter, that key is sent before the first snapshot: pressed on the clear screen the COBOL
 * region opens on, posted alone to the program's address by the browser.
 */
public class CapturingEngineProvider implements EngineProvider {

    @Override
    public boolean supports(Target target) {
        return true;
    }

    @Override
    public Engine create(Target target, ScreenTestConfiguration config) {
        if (!DualLegTest.startsAsUsual()) {
            config = target == Target.LEGACY
                    ? HarnessConfig.configuration(DualLegTest.cobolPort(), HarnessConfig.replicaUrl())
                    : HarnessConfig.configuration(HarnessConfig.legacyPort(), DualLegTest.javaUrl());
        }
        String firstKey = DualLegTest.startKey();
        if (target == Target.LEGACY) {
            LegacyEngine engine = (LegacyEngine) new LegacyEngineProvider().create(target, config);
            LegacyCapturingEngine capturing = new LegacyCapturingEngine(engine);
            if (!firstKey.isEmpty()) {
                capturing.send(firstKey);
            }
            StepRecorder.start(Target.LEGACY, capturing::snapshot);
            return capturing;
        }
        ReplicaEngine engine = (ReplicaEngine) new ReplicaEngineProvider().create(target, config);
        ReplicaCapturingEngine capturing = new ReplicaCapturingEngine(engine);
        if (DualLegTest.javaStartsWithAKey()) {
            capturing.post(DualLegTest.javaStartAddress(), firstKey);
        }
        StepRecorder.start(Target.REPLICA, capturing::snapshot);
        return capturing;
    }
}
