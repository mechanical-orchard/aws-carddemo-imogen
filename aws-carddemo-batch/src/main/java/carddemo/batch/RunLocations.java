package carddemo.batch;

import com.mechanicalorchard.imogen.data.gdg.DirectoryCurrentGeneration;
import com.mechanicalorchard.imogen.data.gdg.GdgLens;
import com.mechanicalorchard.imogen.data.gdg.GdgLocations;
import com.mechanicalorchard.imogen.runtime.LocationResolver;
import com.mechanicalorchard.imogen.runtime.PrefixedLocations;
import com.mechanicalorchard.imogen.runtime.ResolverChain;
import java.net.URI;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;

/**
 * Where a run finds its datasets, for a job that writes a new generation of a dataset on every
 * run. A job definition whose dataset names include one ending in {@code (+1)} imports this.
 */
public final class RunLocations {

  /**
   * Resolves the dataset names of one job run. A generation-relative name, one ending in
   * {@code (+1)}, first becomes an absolute generation counted from the archive's catalog, which
   * is read once per run. Then every name is placed under the read prefix, the archive, or the
   * run's own snapshot folder.
   */
  @Bean
  @Scope(value = "job", proxyMode = ScopedProxyMode.INTERFACES)
  LocationResolver runLocations(
      @Value("${mo.batch.runtime.file-location-prefix}") URI readPrefix,
      @Value("${mo.batch.runtime.mo-archive-location}") URI archive,
      @Value("${mo.batch.runtime.mo-input-snapshot-location}") URI snapshotLocation,
      @Value("#{jobExecution.jobInstance.jobName}") String jobName,
      @Value("#{jobParameters['job_run_id'] ?: jobExecution.id}") String runId) {
    URI runSnapshot = URI.create(asFolder(snapshotLocation) + jobName + "/" + runId + "/datasets");
    var placed = new PrefixedLocations(readPrefix, archive, runSnapshot);
    var catalog = GdgLens.startingFrom(new DirectoryCurrentGeneration(Path.of(archive)));
    return ResolverChain.of(new GdgLocations(catalog), placed);
  }

  static String asFolder(URI location) {
    String text = location.toString();
    return text.endsWith("/") ? text : text + "/";
  }
}
