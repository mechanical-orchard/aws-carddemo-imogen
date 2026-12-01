package carddemo.posting;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.RunClock;
import carddemo.batch.RunLocations;
import carddemo.batch.SharedDataset;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.vsam.VsamOutputMode;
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
 * Job POSTTRAN, which posts the day's card transactions. Its one step, step15, runs
 * {@link TransactionPosting} over the datasets below. The job completes when the step ends with
 * return code 0, every transaction posted, or 4, some rejected; on 4 it ends with exit status 4,
 * so the process that ran it exits with 4. Anything else, a stop (231) or an unexpected error,
 * fails the job. A failed step publishes nothing: a run that stops leaves no new rejects
 * generation, and the transaction, account and category balance files as they were.
 */
@Configuration
@ConditionalOnJobExecution(PostingJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class,
    RunLocations.class,
    RunClock.class
})
class PostingJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "POSTTRAN";

  static final FlatFileDefinition DAILY_TRANSACTIONS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.DALYTRAN.PS", Codecs.fixed(Transaction.LENGTH));

  /** Written afresh each run, and by key: the day's transactions may arrive in any id order. */
  static final VsamResourceDefinition POSTED_TRANSACTIONS_DATASET =
      SharedDataset.TRANSACTIONS.inTableNamedAfterFile().withOutputMode(VsamOutputMode.KEYED);

  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterFile();

  /** A new generation of the day's rejects for each run. */
  static final FlatFileDefinition REJECTS_DATASET =
      new FlatFileDefinition(
          "AWS.M2.CARDDEMO.DALYREJS(+1)", Codecs.fixed(RejectFile.RECORD_LENGTH));

  static final VsamResourceDefinition ACCOUNTS_DATASET =
      SharedDataset.ACCOUNTS.inTableNamedAfterFile();

  static final VsamResourceDefinition CATEGORY_BALANCES_DATASET =
      SharedDataset.CATEGORY_BALANCES.inTableNamedAfterFile();

  /** The datasets the step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings TRANSACTION_POSTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(DailyTransactionFile.NAME, Disposition.INPUT, DAILY_TRANSACTIONS_DATASET)
          .bind(PostedTransactionFile.NAME, Disposition.OUTPUT, POSTED_TRANSACTIONS_DATASET)
          .bind(CardCrossReferenceFile.NAME, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .bind(RejectFile.NAME, Disposition.OUTPUT, REJECTS_DATASET)
          .bind(AccountFile.NAME, Disposition.IO, ACCOUNTS_DATASET)
          .bind(CategoryBalanceFile.NAME, Disposition.IO, CATEGORY_BALANCES_DATASET)
          .build();

  /** Step step15, which posts the day's transactions. */
  @Bean
  Step transactionPostingStep(ProgramSteps steps, Clock clock) {
    return steps.step("step15", new TransactionPosting(clock), TRANSACTION_POSTING_BINDINGS);
  }

  @Bean
  Job posttran(JobRepository jobRepository, Step transactionPostingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(transactionPostingStep).on("0").end()
        .from(transactionPostingStep).on("4").end("4")
        .from(transactionPostingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
