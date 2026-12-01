package carddemo.batch;

import com.mechanicalorchard.imogen.data.flatfile.FlatFileOpener;
import com.mechanicalorchard.imogen.data.vsam.CopyingVsamOpener;
import com.mechanicalorchard.imogen.data.vsam.VsamOpener;
import com.mechanicalorchard.imogen.runtime.LocationResolver;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;

/**
 * How a job's steps open their datasets. A job definition imports the one way that fits each kind
 * of dataset it opens: {@link ReadOnlyIndexed} when its steps only read indexed datasets, and
 * otherwise {@link PublishingIndexed}, with {@link PublishingFlat} when it has flat files too. A
 * publishing step writes to a staging folder, and what it wrote is published only when the step
 * succeeds, so a failed step publishes nothing.
 */
public final class DatasetOpeners {

  private DatasetOpeners() {}

  /** Opens each indexed dataset on a snapshot copy. Nothing is written, so nothing is staged. */
  public static final class ReadOnlyIndexed {

    @Bean
    CopyingVsamOpener vsamFiles(LocationResolver locations, Transfer transfer) {
      return VsamOpener.snapshot(locations, transfer);
    }
  }

  /**
   * Opens each indexed dataset on a snapshot copy, and publishes the ones a step writes when the
   * step settles.
   */
  @Import(Staging.class)
  public static final class PublishingIndexed {

    @Bean
    CopyingVsamOpener vsamFiles(
        LocationResolver locations,
        Transfer transfer,
        @Qualifier("publicationStaging") UnaryOperator<URI> staging) {
      return VsamOpener.snapshotTwoPhase(locations, transfer, staging);
    }
  }

  /** Opens the flat files, and publishes the ones a step writes when the step settles. */
  @Import(Staging.class)
  public static final class PublishingFlat {

    @Bean
    FlatFileOpener flatFiles(
        LocationResolver locations,
        Transfer transfer,
        @Qualifier("publicationStaging") UnaryOperator<URI> staging) {
      return FlatFileOpener.withTwoPhaseSettlement(locations, transfer, staging);
    }
  }

  /**
   * Where each attempt of a step stages the datasets it writes, until they are published: a
   * folder per attempt under the snapshot location, holding one name per destination.
   */
  static final class Staging {

    @Bean
    @Scope(value = "step", proxyMode = ScopedProxyMode.INTERFACES)
    @Qualifier("publicationStaging")
    UnaryOperator<URI> publicationStaging(
        @Value("${mo.batch.runtime.mo-input-snapshot-location}") URI snapshotLocation,
        @Value("#{stepExecution.id}") Long attempt) {
      URI attemptFolder = URI.create(RunLocations.asFolder(snapshotLocation) + attempt + "/");
      return destination -> attemptFolder.resolve(nameFor(destination));
    }

    private static String nameFor(URI destination) {
      return UUID.nameUUIDFromBytes(destination.toASCIIString().getBytes(StandardCharsets.UTF_8))
          .toString();
    }
  }
}
