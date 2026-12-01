package carddemo.interest;

import carddemo.batch.DatasetOpeners;
import carddemo.batch.ProgramSteps;
import carddemo.batch.RunClock;
import carddemo.batch.RunLocations;
import carddemo.batch.SharedDataset;
import carddemo.records.AccountNumber;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.batch.ConditionalOnJobExecution;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import java.time.Clock;
import java.util.Map;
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
 * Job INTCALC, which charges a month's interest on the card accounts. Its one step, step15, runs
 * {@link InterestPosting} over the datasets below. The job fails unless that step ends with return
 * code 0: a stop (231) or an unexpected error fails it. A failed step publishes nothing, so a
 * run that stops leaves no new transaction generation and the accounts as they were.
 */
@Configuration
@ConditionalOnJobExecution(InterestJob.JOB_NAME)
@Import({
    ProgramSteps.class,
    DatasetOpeners.PublishingIndexed.class,
    DatasetOpeners.PublishingFlat.class,
    RunLocations.class,
    RunClock.class
})
class InterestJob {

  /** The job's name, which the launcher runs it by. */
  static final String JOB_NAME = "INTCALC";

  /**
   * The run date the step is given when the launcher passes none; a launcher that passes
   * {@code PARM} runs for another date.
   */
  static final String DEFAULT_RUN_DATE = "2022071800";

  /**
   * A rate is filed under its ten-character disclosure group, two-character type code and
   * four-digit category code.
   */
  private static final int RATE_KEY_LENGTH = 10 + 2 + 4;

  private static final String CARD_CROSS_REFERENCE_BY_ACCOUNT_DATASET_NAME =
      "AWS.M2.CARDDEMO.CARDXREF.VSAM.AIX.PATH";

  private static final VsamClusterDefinition DISCLOSURE_GROUPS_CLUSTER =
      VsamClusterDefinition.builder("DISCGRPIDX")
          .primaryKey(SharedDataset.PRIMARY_KEY, 0, RATE_KEY_LENGTH)
          .build();

  /**
   * The cross-reference's account number index, under its own name. The step never opens it: it
   * reads cards by account through the cross-reference's alternate key.
   */
  private static final NameRef<VsamFile> CARD_CROSS_REFERENCE_BY_ACCOUNT =
      NameRef.of("XREFFIL1", VsamFile.class);

  static final VsamResourceDefinition CATEGORY_BALANCES_DATASET =
      SharedDataset.CATEGORY_BALANCES.inTableNamedAfterFile();

  /**
   * The shared cross-reference, by card number, with this job's second index by account number.
   * That index allows duplicates: an account may have several cards.
   */
  static final VsamResourceDefinition CARD_CROSS_REFERENCE_DATASET =
      SharedDataset.CARD_CROSS_REFERENCE.inTableNamedAfterFileWithNonUniqueAlternateKey(
          CARD_CROSS_REFERENCE_BY_ACCOUNT_DATASET_NAME,
          CardCrossReferenceFile.ACCOUNT_NUMBER_START,
          AccountNumber.LENGTH);

  static final VsamResourceDefinition DISCLOSURE_GROUPS_DATASET =
      new VsamResourceDefinition("AWS.M2.CARDDEMO.DISCGRP.VSAM.KSDS", DISCLOSURE_GROUPS_CLUSTER);

  static final VsamResourceDefinition ACCOUNTS_DATASET =
      SharedDataset.ACCOUNTS.inTableNamedAfterFile();

  /** A new generation of the system transactions, written once per run. */
  static final FlatFileDefinition INTEREST_TRANSACTIONS_DATASET =
      new FlatFileDefinition("AWS.M2.CARDDEMO.SYSTRAN(+1)", Codecs.fixed(Transaction.LENGTH));

  private static final VsamResourceDefinition CARD_CROSS_REFERENCE_BY_ACCOUNT_DATASET =
      new VsamResourceDefinition(CARD_CROSS_REFERENCE_BY_ACCOUNT_DATASET_NAME);

  /** The datasets the step reads and writes, each under the name the step opens it by. */
  static final DataResourceBindings INTEREST_POSTING_BINDINGS =
      DataResourceBindings.builder()
          .bind(CategoryBalanceFile.NAME, Disposition.INPUT, CATEGORY_BALANCES_DATASET)
          .bind(CardCrossReferenceFile.NAME, Disposition.INPUT, CARD_CROSS_REFERENCE_DATASET)
          .bind(CARD_CROSS_REFERENCE_BY_ACCOUNT, Disposition.INPUT,
              CARD_CROSS_REFERENCE_BY_ACCOUNT_DATASET)
          .bind(DisclosureGroupFile.NAME, Disposition.INPUT, DISCLOSURE_GROUPS_DATASET)
          .bind(AccountFile.NAME, Disposition.IO, ACCOUNTS_DATASET)
          .bind(InterestTransactionFile.NAME, Disposition.OUTPUT, INTEREST_TRANSACTIONS_DATASET)
          .build();

  /**
   * Step step15, which posts the interest. It is given the default run date here rather than on
   * the job, so that every parameter the launcher passes reaches it.
   */
  @Bean
  Step interestPostingStep(ProgramSteps steps, Clock clock) {
    var defaults = Map.of(InterestPosting.RUN_DATE_PARAMETER, DEFAULT_RUN_DATE);
    return steps.step("step15", new InterestPosting(clock), INTEREST_POSTING_BINDINGS,
        tasklet -> new DefaultParametersTasklet(tasklet, defaults));
  }

  @Bean
  Job intcalc(JobRepository jobRepository, Step interestPostingStep) {
    Flow flow = new FlowBuilder<Flow>(JOB_NAME + "Flow")
        .start(interestPostingStep).on("0").end()
        .from(interestPostingStep).on("*").fail()
        .build();
    return new JobBuilder(JOB_NAME, jobRepository).start(flow).end().build();
  }
}
