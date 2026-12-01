package carddemo.statements;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.SharedDataset;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.programs.DeleteProgram;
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
 * Job CREASTMT, which prints the account statements: one for every card, as text and as HTML.
 * Its steps, in order: deldef01 is an empty placeholder; step010 sorts the day's transactions by
 * card ({@link TransactionSort}); step020 copies them into the work file keyed by card and
 * transaction id ({@link KeyedCopy}); step030 deletes the last run's statements; step040 prints
 * the statements ({@link StatementPrinting}). Step010 follows deldef01 whatever its result. Each
 * later step runs only if the one before it ends with return code 0, and any other code fails the
 * job there. A failed step publishes nothing.
 */
@Configuration
@ConditionalOnJobExecution(StatementsJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class
})
class StatementsJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "CREASTMT";

  private static final VsamClusterDefinition TRANSACTIONS_BY_CARD_CLUSTER =
      VsamClusterDefinition.builder("TRXFLIDX")
          .primaryKey(SharedDataset.PRIMARY_KEY, 0, CardTransaction.KEY_LENGTH)
          .build();

  static final VsamResourceDefinition TRANSACTIONS_DATASET =
      SharedDataset.TRANSACTIONS.inTableNamedAfterDataset();

  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterDataset();

  static final VsamResourceDefinition ACCOUNTS_DATASET =
      SharedDataset.ACCOUNTS.inTableNamedAfterDataset();

  static final VsamResourceDefinition CUSTOMERS_DATASET =
      SharedDataset.CUSTOMERS.inTableNamedAfterDataset();

  static final FlatFileDefinition TEXT_STATEMENTS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.STATEMNT.PS", Codecs.fixed(StatementFiles.TEXT_RECORD_LENGTH));

  static final FlatFileDefinition HTML_STATEMENTS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.STATEMNT.HTML", Codecs.fixed(StatementFiles.HTML_RECORD_LENGTH));

  /** The work file of the day's transactions sorted by card, written by step010. */
  private static final FlatFileDefinition SORTED_TRANSACTIONS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.TRXFL.SEQ", Codecs.fixed(CardTransaction.LENGTH));

  /** The work file of transactions keyed by card and transaction id, written by step020. */
  private static final VsamResourceDefinition TRANSACTIONS_BY_CARD_DATASET =
      new VsamResourceDefinition("AWS.M2.CARDDEMO.TRXFL.VSAM.KSDS", TRANSACTIONS_BY_CARD_CLUSTER);

  /** The datasets the sort step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings TRANSACTION_SORT_BINDINGS =
      DataResourceBindings.builder()
          .bind(TransactionSort.INPUT, Disposition.INPUT, TRANSACTIONS_DATASET)
          .bind(TransactionSort.OUTPUT, Disposition.OUTPUT, SORTED_TRANSACTIONS_DATASET)
          .build();

  /** The datasets the copy step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings KEYED_COPY_BINDINGS =
      DataResourceBindings.builder()
          .bind(KeyedCopy.INPUT, Disposition.INPUT, SORTED_TRANSACTIONS_DATASET)
          .bind(KeyedCopy.OUTPUT, Disposition.OUTPUT, TRANSACTIONS_BY_CARD_DATASET)
          .build();

  /** The statements of an earlier run, which the deletion step removes. */
  private static final DataResourceBindings STATEMENT_DELETION_BINDINGS =
      DataResourceBindings.builder()
          .bind(StatementFiles.HTML, Disposition.DELETE, HTML_STATEMENTS_DATASET)
          .bind(StatementFiles.TEXT, Disposition.DELETE, TEXT_STATEMENTS_DATASET)
          .build();

  /** The datasets the printing step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings STATEMENT_PRINTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(TransactionsByCardFile.NAME, Disposition.INPUT, TRANSACTIONS_BY_CARD_DATASET)
          .bind(CardCrossReferenceFile.NAME, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .bind(AccountFile.NAME, Disposition.INPUT, ACCOUNTS_DATASET)
          .bind(CustomerFile.NAME, Disposition.INPUT, CUSTOMERS_DATASET)
          .bind(StatementFiles.TEXT, Disposition.OUTPUT, TEXT_STATEMENTS_DATASET)
          .bind(StatementFiles.HTML, Disposition.OUTPUT, HTML_STATEMENTS_DATASET)
          .build();

  /**
   * Step deldef01. In the original job it deletes the two work files left by the previous run and
   * defines the keyed one again. Here it does nothing, because each work file is written whole by
   * the step that makes it. The job keeps the step so that a run records all five steps under
   * their names.
   */
  @Bean
  Step placeholderStep(ProgramSteps steps) {
    return steps.emptyStep("deldef01");
  }

  /** Step step010, which sorts the day's transactions by card. */
  @Bean
  Step transactionSortStep(ProgramSteps steps) {
    return steps.step("step010", new TransactionSort(), TRANSACTION_SORT_BINDINGS);
  }

  /** Step step020, which copies the sorted transactions into the keyed work file. */
  @Bean
  Step keyedCopyStep(ProgramSteps steps) {
    return steps.step("step020", new KeyedCopy(), KEYED_COPY_BINDINGS);
  }

  /** Step step030, which deletes the statements an earlier run printed. */
  @Bean
  Step statementDeletionStep(ProgramSteps steps) {
    var deletion = DeleteProgram.of(StatementFiles.HTML, StatementFiles.TEXT);
    return steps.step("step030", deletion, STATEMENT_DELETION_BINDINGS);
  }

  /** Step step040, which prints the statements. */
  @Bean
  Step statementPrintingStep(ProgramSteps steps) {
    return steps.step("step040", new StatementPrinting(), STATEMENT_PRINTING_BINDINGS);
  }

  @Bean
  Job creastmt(
      JobRepository jobRepository,
      Step placeholderStep,
      Step transactionSortStep,
      Step keyedCopyStep,
      Step statementDeletionStep,
      Step statementPrintingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(placeholderStep).on("*").to(transactionSortStep)
        .from(transactionSortStep).on("0").to(keyedCopyStep)
        .from(transactionSortStep).on("*").fail()
        .from(keyedCopyStep).on("0").to(statementDeletionStep)
        .from(keyedCopyStep).on("*").fail()
        .from(statementDeletionStep).on("0").to(statementPrintingStep)
        .from(statementDeletionStep).on("*").fail()
        .from(statementPrintingStep).on("0").end()
        .from(statementPrintingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
