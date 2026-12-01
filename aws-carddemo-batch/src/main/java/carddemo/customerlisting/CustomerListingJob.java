package carddemo.customerlisting;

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
 * Job READCUST, which lists the customer file for the operator. Its one step, step05, runs
 * {@link CustomerFileListing} over the customer file and writes no file. The job fails unless that
 * step ends with return code 0: a stop (231) or an unexpected error fails it.
 */
@Configuration
@ConditionalOnJobExecution(CustomerListingJob.JOB_NAME)
@Import({ProgramSteps.class, DatasetOpeners.ReadOnlyIndexed.class})
class CustomerListingJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "READCUST";

  static final VsamResourceDefinition CUSTOMERS_DATASET =
      SharedDataset.CUSTOMERS.inTableNamedAfterFile();

  /** The customer file, for reading only, under the name the listing opens it by. */
  static final DataResourceBindings CUSTOMER_LISTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(CustomerFile.NAME, Disposition.INPUT, CUSTOMERS_DATASET)
          .build();

  /** Step step05, which lists the customers. */
  @Bean
  Step customerListingStep(ProgramSteps steps) {
    return steps.step("step05", new CustomerFileListing(), CUSTOMER_LISTING_BINDINGS);
  }

  @Bean
  Job readcust(JobRepository jobRepository, Step customerListingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(customerListingStep).on("0").end()
        .from(customerListingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
