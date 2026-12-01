package carddemo.dataexport;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.RunClock;
import carddemo.batch.SharedDataset;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import java.time.Clock;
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
 * Job CBEXPORT, which copies a branch's customer data into one export file. Step step01 runs
 * nothing, and step step02 runs {@link CustomerDataExport} over the datasets below. The job fails
 * unless step02 ends with return code 0: a stop (return code 1) or an unexpected error fails it,
 * and a failed step publishes no export.
 */
@Configuration
@ConditionalOnJobExecution(DataExportJob.JOB_NAME)
@Import({ProgramSteps.class, DatasetOpeners.PublishingIndexed.class, RunClock.class})
class DataExportJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "CBEXPORT";

  static final VsamResourceDefinition CUSTOMERS_DATASET =
      SharedDataset.CUSTOMERS.inTableNamedAfterFile();

  static final VsamResourceDefinition ACCOUNTS_DATASET =
      SharedDataset.ACCOUNTS.inTableNamedAfterFile();

  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterDataset();

  static final VsamResourceDefinition TRANSACTIONS_DATASET =
      SharedDataset.TRANSACTIONS.inTableNamedAfterDataset();

  static final VsamResourceDefinition CARDS_DATASET = SharedDataset.CARDS.inTableNamedAfterFile();

  private static final VsamResourceDefinition EXPORT_DATASET =
      SharedDataset.EXPORT.inTableNamedAfterFile();

  /** The datasets the export step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings CUSTOMER_DATA_EXPORT_BINDINGS =
      DataResourceBindings.builder()
          .bind(SourceFile.CUSTOMERS, Disposition.INPUT, CUSTOMERS_DATASET)
          .bind(SourceFile.ACCOUNTS, Disposition.INPUT, ACCOUNTS_DATASET)
          .bind(SourceFile.CARD_CROSS_REFERENCES, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .bind(SourceFile.TRANSACTIONS, Disposition.INPUT, TRANSACTIONS_DATASET)
          .bind(SourceFile.CARDS, Disposition.INPUT, CARDS_DATASET)
          .bind(ExportFile.NAME, Disposition.OUTPUT, EXPORT_DATASET)
          .build();

  /**
   * Step step01. In the original job it deletes the export file and defines it again. Here it
   * runs nothing, because step02 opens the export file as new output, which starts it empty. The
   * job keeps the step so that a run records step01 before step02.
   */
  @Bean
  Step placeholderStep(ProgramSteps steps) {
    return steps.emptyStep("step01");
  }

  /** Step step02, which writes the export. */
  @Bean
  Step customerDataExportStep(ProgramSteps steps, Clock clock) {
    return steps.step("step02", new CustomerDataExport(clock), CUSTOMER_DATA_EXPORT_BINDINGS);
  }

  @Bean
  Job cbexport(JobRepository jobRepository, Step placeholderStep, Step customerDataExportStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(placeholderStep).on("*").to(customerDataExportStep)
        .from(customerDataExportStep).on("0").end()
        .from(customerDataExportStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
