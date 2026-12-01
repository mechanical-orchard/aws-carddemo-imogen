package carddemo.harness;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

/**
 * The Java web application, started on a free port against a directory of data files.
 *
 * <p>Properties the application is started with:
 * <ul>
 *   <li>{@code server.port=0}
 *   <li>{@code carddemo.data.dir}: the directory holding {@code usrsec.sqlite}, {@code
 *       acctdat.sqlite}, {@code carddat.sqlite}, {@code ccxref.sqlite}, {@code custdat.sqlite} and
 *       {@code transact.sqlite}
 *   <li>{@code carddemo.clock.fixed-instant}: the moment the application takes as "now"
 *   <li>{@code carddemo.jobs.queue-file}: the file submitted report jobs are appended to
 *   <li>{@code carddemo.system.applid}, {@code carddemo.system.sysid}: the region names the sign-on
 *       screen shows
 * </ul>
 */
public final class WebApp implements AutoCloseable {

    private static final String APPLICATION_CLASS =
            System.getProperty("carddemo.harness.application", "carddemo.web.CarddemoWebApplication");

    private final ConfigurableApplicationContext context;
    private final String baseUrl;

    private WebApp(ConfigurableApplicationContext context) {
        this.context = context;
        Environment env = context.getEnvironment();
        this.baseUrl = "http://127.0.0.1:" + env.getProperty("local.server.port");
    }

    public static WebApp start(Path dataDir) {
        return start(dataDir, Map.of());
    }

    public static WebApp start(Path dataDir, Map<String, Object> extraProperties) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("server.port", "0");
        properties.put("carddemo.data.dir", dataDir.toString());
        properties.put("carddemo.clock.fixed-instant", DualLegTest.FIXED_INSTANT);
        properties.put("carddemo.jobs.queue-file", dataDir.resolve("JOBS.queue").toString());
        properties.put("carddemo.system.applid", DualLegTest.APPLID);
        properties.put("carddemo.system.sysid", DualLegTest.SYSID);
        properties.putAll(extraProperties);
        try {
            Class<?> application = Class.forName(APPLICATION_CLASS);
            return new WebApp(new SpringApplicationBuilder(application).properties(properties).run());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("application class not found: " + APPLICATION_CLASS, e);
        }
    }

    public String baseUrl() {
        return baseUrl;
    }

    @Override
    public void close() {
        context.close();
    }
}
