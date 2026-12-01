package carddemo.harness;

import com.mechanicalorchard.screentest.config.LegacyConnection;
import com.mechanicalorchard.screentest.config.ReplicaHtmlConventions;
import com.mechanicalorchard.screentest.config.ScreenTestConfigProvider;
import com.mechanicalorchard.screentest.config.ScreenTestConfiguration;

/**
 * Screen-test configuration shared by every screen test: {@code @ScreenTest(config =
 * HarnessConfig.class)}. Both sides are started by {@link DualLegTest}, which publishes where
 * they listen through the system properties below.
 */
public class HarnessConfig implements ScreenTestConfigProvider {

    static final String LEGACY_PORT = "carddemo.harness.legacy.port";
    static final String REPLICA_URL = "carddemo.harness.replica.url";

    @Override
    public ScreenTestConfiguration getConfiguration() {
        return configuration(legacyPort(), replicaUrl());
    }

    static int legacyPort() {
        return Integer.parseInt(System.getProperty(LEGACY_PORT, "0"));
    }

    static String replicaUrl() {
        return System.getProperty(REPLICA_URL, "http://127.0.0.1:0");
    }

    /** The configuration for a terminal connecting to the given port and a browser opening the given address. */
    static ScreenTestConfiguration configuration(int legacyPort, String replicaUrl) {
        return ScreenTestConfiguration.builder()
                .screenRegistry(ScreenCatalog.get().toScreenRegistry())
                .legacyConnection(LegacyConnection.plain("127.0.0.1", legacyPort))
                .legacyLogin((engine, payload) -> {})
                .replicaBaseUrl(replicaUrl)
                .replicaLogin((engine, payload) -> {})
                .replicaConventions(new ReplicaHtmlConventions() {
                    @Override
                    public String screenIdSelector() {
                        return "[data-field='" + ScreenCatalog.SCREEN_ID_FIELD + "']";
                    }

                    @Override
                    public String messageAreaSelector() {
                        return "[data-field='" + ScreenCatalog.MESSAGE_FIELD + "']";
                    }

                    @Override
                    public String tableSelector() {
                        return "table";
                    }
                })
                .build();
    }
}
