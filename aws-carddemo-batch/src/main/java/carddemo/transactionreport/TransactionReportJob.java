package carddemo.transactionreport;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.RunLocations;
import carddemo.batch.SharedDataset;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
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
 * Job TRANREPT, which prints the daily transaction report. Its three steps run in this order, each
 * only when the one before ends with return code 0: step05r-reproc backs up the transaction file
 * ({@link TransactionBackup}), step05r-sort picks the period's transactions out of the backup and
 * sorts them by card ({@link DailyTransactionSort}), and step10r prints the report
 * ({@link TransactionReporting}). Any other result fails the job. A failed step publishes nothing,
 * so a run that stops leaves no new report.
 */
@Configuration
@ConditionalOnJobExecution(TransactionReportJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class,
    RunLocations.class
})
class TransactionReportJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "TRANREPT";

  /** A transaction type is filed under its two-character type code. */
  private static final int TYPE_CODE_LENGTH = 2;

  /** A transaction category is filed under its type code and its four-digit category code. */
  private static final int CATEGORY_KEY_LENGTH = TYPE_CODE_LENGTH + 4;

  private static final VsamClusterDefinition TRANSACTION_TYPES_CLUSTER =
      VsamClusterDefinition.builder("TRANTYPEIDX")
          .primaryKey(SharedDataset.PRIMARY_KEY, 0, TYPE_CODE_LENGTH)
          .build();

  private static final VsamClusterDefinition TRANSACTION_CATEGORIES_CLUSTER =
      VsamClusterDefinition.builder("TRANCATGIDX")
          .primaryKey(SharedDataset.PRIMARY_KEY, 0, CATEGORY_KEY_LENGTH)
          .build();

  static final VsamResourceDefinition TRANSACTIONS_DATASET =
      SharedDataset.TRANSACTIONS.inTableNamedAfterFile();

  /** A new generation of the backup, written once per run. */
  private static final FlatFileDefinition TRANSACTION_BACKUP_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.BKUP(+1)", Codecs.fixed(Transaction.LENGTH));

  /** A new generation of the day's sorted transactions, written once per run. */
  static final FlatFileDefinition DAILY_TRANSACTIONS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.DALY(+1)", Codecs.fixed(Transaction.LENGTH));

  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterDataset();

  static final VsamResourceDefinition TRANSACTION_TYPES_DATASET =
      new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANTYPE.VSAM.KSDS", TRANSACTION_TYPES_CLUSTER);

  static final VsamResourceDefinition TRANSACTION_CATEGORIES_DATASET =
      new VsamResourceDefinition(
          "AWS.M2.CARDDEMO.TRANCATG.VSAM.KSDS", TRANSACTION_CATEGORIES_CLUSTER);

  private static final FlatFileDefinition DATE_PARAMETERS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.DATEPARM", Codecs.fixed(DateParameterFile.RECORD_LENGTH));

  /** A new generation of the report, written once per run. */
  private static final FlatFileDefinition REPORT_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.TRANREPT(+1)", Codecs.fixed(ReportFile.LINE_LENGTH));

  /** The datasets the backup step copies from and to, each under the name the step opens it by. */
  static final DataResourceBindings TRANSACTION_BACKUP_BINDINGS =
      DataResourceBindings.builder()
          .bind(TransactionBackup.INPUT, Disposition.INPUT, TRANSACTIONS_DATASET)
          .bind(TransactionBackup.OUTPUT, Disposition.OUTPUT, TRANSACTION_BACKUP_DATASET)
          .build();

  /** The datasets the sort step reads and writes, each under the name the step opens it by. */
  private static final DataResourceBindings DAILY_TRANSACTION_SORT_BINDINGS =
      DataResourceBindings.builder()
          .bind(DailyTransactionSort.INPUT, Disposition.INPUT, TRANSACTION_BACKUP_DATASET)
          .bind(DailyTransactionSort.OUTPUT, Disposition.OUTPUT, DAILY_TRANSACTIONS_DATASET)
          .build();

  /** The datasets the report step reads and writes, each under the name the step opens it by. */
  private static final DataResourceBindings TRANSACTION_REPORTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(SortedTransactionFile.NAME, Disposition.INPUT, DAILY_TRANSACTIONS_DATASET)
          .bind(CardCrossReferenceFile.NAME, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .bind(TransactionTypeFile.NAME, Disposition.INPUT, TRANSACTION_TYPES_DATASET)
          .bind(TransactionCategoryFile.NAME, Disposition.INPUT, TRANSACTION_CATEGORIES_DATASET)
          .bind(DateParameterFile.NAME, Disposition.INPUT, DATE_PARAMETERS_DATASET)
          .bind(ReportFile.NAME, Disposition.OUTPUT, REPORT_DATASET)
          .build();

  /** Step step05r-reproc, which backs up the transaction file. */
  @Bean
  Step transactionBackupStep(ProgramSteps steps) {
    return steps.step("step05r-reproc", new TransactionBackup(), TRANSACTION_BACKUP_BINDINGS);
  }

  /** Step step05r-sort, which picks out the period's transactions and sorts them by card. */
  @Bean
  Step dailyTransactionSortStep(ProgramSteps steps) {
    return steps.step("step05r-sort", new DailyTransactionSort(), DAILY_TRANSACTION_SORT_BINDINGS);
  }

  /** Step step10r, which prints the report. */
  @Bean
  Step transactionReportingStep(ProgramSteps steps) {
    return steps.step("step10r", new TransactionReporting(), TRANSACTION_REPORTING_BINDINGS);
  }

  @Bean
  Job tranrept(
      JobRepository jobRepository,
      Step transactionBackupStep,
      Step dailyTransactionSortStep,
      Step transactionReportingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(transactionBackupStep).on("0").to(dailyTransactionSortStep)
        .from(transactionBackupStep).on("*").fail()
        .from(dailyTransactionSortStep).on("0").to(transactionReportingStep)
        .from(dailyTransactionSortStep).on("*").fail()
        .from(transactionReportingStep).on("0").end()
        .from(transactionReportingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
