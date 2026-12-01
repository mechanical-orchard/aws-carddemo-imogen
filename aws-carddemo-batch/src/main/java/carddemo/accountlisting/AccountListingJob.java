package carddemo.accountlisting;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.SharedDataset;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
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
 * Job READACCT, which lists the account file and writes each account out three ways. Its first
 * step, predel, deletes what an earlier run wrote; its second, step05, runs {@link
 * AccountFileListing} over the datasets below. The job goes on to step05 only when predel ends
 * with return code 0, and fails unless step05 does too: a stop (231) or an unexpected error
 * fails it. A failed step publishes nothing.
 */
@Configuration
@ConditionalOnJobExecution(AccountListingJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class
})
class AccountListingJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "READACCT";

  /** Every account extract is written as a fixed-width record of this many bytes. */
  private static final int EXTRACT_RECORD_LENGTH = 107;

  /** Every balance table is written as a fixed-width record of this many bytes. */
  private static final int BALANCE_TABLE_RECORD_LENGTH = 110;

  /**
   * The status and summary file takes records of any length up to this many bytes, each written
   * behind its own length. A status entry has 12 bytes and a summary 39.
   */
  private static final int STATUS_AND_SUMMARY_LENGTH_LIMIT = 80;

  // The deletion step names the outputs its own way, not by the names the listing writes them by.
  private static final NameRef<FlatFile> EXTRACTS_TO_DELETE = NameRef.of("DD01", FlatFile.class);
  private static final NameRef<FlatFile> BALANCE_TABLES_TO_DELETE =
      NameRef.of("DD02", FlatFile.class);
  private static final NameRef<FlatFile> STATUSES_AND_SUMMARIES_TO_DELETE =
      NameRef.of("DD03", FlatFile.class);

  static final VsamResourceDefinition ACCOUNTS_DATASET =
      SharedDataset.ACCOUNTS.inTableNamedAfterFile();

  private static final FlatFileDefinition ACCOUNT_EXTRACTS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.ACCTDATA.PSCOMP", Codecs.fixed(EXTRACT_RECORD_LENGTH));

  private static final FlatFileDefinition BALANCE_TABLES_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.ACCTDATA.ARRYPS", Codecs.fixed(BALANCE_TABLE_RECORD_LENGTH));

  private static final FlatFileDefinition STATUSES_AND_SUMMARIES_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.ACCTDATA.VBPS", Codecs.variable(STATUS_AND_SUMMARY_LENGTH_LIMIT));

  /** The three outputs of an earlier run, which the deletion step removes. */
  private static final DataResourceBindings OUTPUT_DELETION_BINDINGS =
      DataResourceBindings.builder()
          .bind(EXTRACTS_TO_DELETE, Disposition.DELETE, ACCOUNT_EXTRACTS_DATASET)
          .bind(BALANCE_TABLES_TO_DELETE, Disposition.DELETE, BALANCE_TABLES_DATASET)
          .bind(STATUSES_AND_SUMMARIES_TO_DELETE, Disposition.DELETE,
              STATUSES_AND_SUMMARIES_DATASET)
          .build();

  /** The datasets the listing reads and writes, each under the name the listing opens it by. */
  static final DataResourceBindings ACCOUNT_LISTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(AccountFile.NAME, Disposition.INPUT, ACCOUNTS_DATASET)
          .bind(AccountExtractFile.NAME, Disposition.OUTPUT, ACCOUNT_EXTRACTS_DATASET)
          .bind(BalanceTableFile.NAME, Disposition.OUTPUT, BALANCE_TABLES_DATASET)
          .bind(StatusAndSummaryFile.NAME, Disposition.OUTPUT, STATUSES_AND_SUMMARIES_DATASET)
          .build();

  /** Step predel, which deletes the extracts, balance tables, statuses and summaries. */
  @Bean
  Step outputDeletionStep(ProgramSteps steps) {
    var deletion = DeleteProgram.of(
        EXTRACTS_TO_DELETE, BALANCE_TABLES_TO_DELETE, STATUSES_AND_SUMMARIES_TO_DELETE);
    return steps.step("predel", deletion, OUTPUT_DELETION_BINDINGS);
  }

  /** Step step05, which lists the accounts and writes them out. */
  @Bean
  Step accountListingStep(ProgramSteps steps) {
    return steps.step("step05", new AccountFileListing(), ACCOUNT_LISTING_BINDINGS);
  }

  @Bean
  Job readacct(JobRepository jobRepository, Step outputDeletionStep, Step accountListingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(outputDeletionStep).on("0").to(accountListingStep)
        .from(outputDeletionStep).on("*").fail()
        .from(accountListingStep).on("0").end()
        .from(accountListingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
