package carddemo.dataimport;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.RunClock;
import carddemo.batch.SharedDataset;
import carddemo.records.Account;
import carddemo.records.Card;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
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
 * Job CBIMPORT, which splits a branch's export file into one file per kind of record (customers,
 * accounts, card cross-references, transactions and cards), each laid out as the system's own file
 * for that kind, and logs every record of a kind it does not know in an error file. Its one step,
 * step01, runs {@link CustomerDataImport} over the datasets below. The job fails unless that step
 * ends with return code 0: a stop (return code 1) or an unexpected error fails it, and a failed
 * step publishes none of its outputs.
 */
@Configuration
@ConditionalOnJobExecution(DataImportJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class,
    RunClock.class
})
class DataImportJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "CBIMPORT";

  /**
   * The export is keyed by each record's sequence number, so the import reads its records in
   * ascending sequence-number order.
   */
  static final VsamResourceDefinition EXPORT_DATASET =
      SharedDataset.EXPORT.inTableNamedAfterDataset();

  private static final FlatFileDefinition CUSTOMERS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.CUSTDATA.IMPORT", Codecs.fixed(Customer.LENGTH));

  private static final FlatFileDefinition ACCOUNTS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.IMPORT", Codecs.fixed(Account.LENGTH));

  private static final FlatFileDefinition CARD_CROSS_REFERENCE_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.CARDXREF.IMPORT", Codecs.fixed(CardCrossReference.LENGTH));

  private static final FlatFileDefinition TRANSACTIONS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.IMPORT", Codecs.fixed(Transaction.LENGTH));

  private static final FlatFileDefinition CARDS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.CARDDATA.IMPORT", Codecs.fixed(Card.LENGTH));

  private static final FlatFileDefinition IMPORT_ERRORS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.IMPORT.ERRORS", Codecs.fixed(ImportedFiles.ERROR_RECORD_LENGTH));

  /** The datasets the import step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings CUSTOMER_DATA_IMPORT_BINDINGS =
      DataResourceBindings.builder()
          .bind(ExportFile.NAME, Disposition.INPUT, EXPORT_DATASET)
          .bind(ImportedFiles.CUSTOMERS, Disposition.OUTPUT, CUSTOMERS_DATASET)
          .bind(ImportedFiles.ACCOUNTS, Disposition.OUTPUT, ACCOUNTS_DATASET)
          .bind(ImportedFiles.CARD_CROSS_REFERENCES, Disposition.OUTPUT,
              CARD_CROSS_REFERENCE_DATASET)
          .bind(ImportedFiles.TRANSACTIONS, Disposition.OUTPUT, TRANSACTIONS_DATASET)
          .bind(ImportedFiles.CARDS, Disposition.OUTPUT, CARDS_DATASET)
          .bind(ImportedFiles.ERRORS, Disposition.OUTPUT, IMPORT_ERRORS_DATASET)
          .build();

  /** Step step01, which imports the export. */
  @Bean
  Step customerDataImportStep(ProgramSteps steps, Clock clock) {
    return steps.step("step01", new CustomerDataImport(clock), CUSTOMER_DATA_IMPORT_BINDINGS);
  }

  @Bean
  Job cbimport(JobRepository jobRepository, Step customerDataImportStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(customerDataImportStep).on("0").end()
        .from(customerDataImportStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
