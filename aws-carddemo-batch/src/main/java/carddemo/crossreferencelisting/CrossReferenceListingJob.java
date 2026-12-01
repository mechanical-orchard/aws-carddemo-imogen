package carddemo.crossreferencelisting;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.SharedDataset;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Job READXREF, which lists the card cross-reference file for the operator. Its one step, step05,
 * runs {@link CrossReferenceFileListing} over the file and writes no file. The job fails unless
 * that step ends with return code 0: a stop (231) or an unexpected error fails it.
 */
@Configuration
@ConditionalOnJobExecution(CrossReferenceListingJob.JOB_NAME)
@Import({ProgramSteps.class, DatasetOpeners.ReadOnlyIndexed.class})
class CrossReferenceListingJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "READXREF";

  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterFile();

  /** The cross-reference file, for reading only, under the name the listing opens it by. */
  static final DataResourceBindings CROSS_REFERENCE_LISTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(CardCrossReferenceFile.NAME, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .build();

  /** Step step05, which lists the cross-references. */
  @Bean
  Step crossReferenceListingStep(ProgramSteps steps) {
    return steps.step("step05", new CrossReferenceFileListing(), CROSS_REFERENCE_LISTING_BINDINGS);
  }

  @Bean
  Job readxref(JobRepository jobRepository, Step crossReferenceListingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(crossReferenceListingStep).on("0").end()
        .from(crossReferenceListingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
