package carddemo.cardlisting;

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
 * Job READCARD, which lists the card file for the operator. Its one step, step05, runs
 * {@link CardFileListing} over the card file and writes no file. The job fails unless that step
 * ends with return code 0: a stop (231) or an unexpected error fails it.
 */
@Configuration
@ConditionalOnJobExecution(CardListingJob.JOB_NAME)
@Import({ProgramSteps.class, DatasetOpeners.ReadOnlyIndexed.class})
class CardListingJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "READCARD";

  static final VsamResourceDefinition CARDS_DATASET = SharedDataset.CARDS.inTableNamedAfterFile();

  /** The card file, for reading only, under the name the listing opens it by. */
  static final DataResourceBindings CARD_LISTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(CardFile.NAME, Disposition.INPUT, CARDS_DATASET)
          .build();

  /** Step step05, which lists the cards. */
  @Bean
  Step cardListingStep(ProgramSteps steps) {
    return steps.step("step05", new CardFileListing(), CARD_LISTING_BINDINGS);
  }

  @Bean
  Job readcard(JobRepository jobRepository, Step cardListingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(cardListingStep).on("0").end()
        .from(cardListingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
