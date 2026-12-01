package carddemo.interest;

import static carddemo.interest.Cbact04cRules.*;

import carddemo.programs.BothRuns;
import carddemo.interest.InterestRun.Account;
import carddemo.interest.InterestRun.InterestTransaction;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleMask;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the original COBOL program CBACT04C (step 15 of the INTCALC job) and the Java on the same
 * input, states what each case shows, and compares the two byte for byte.
 *
 * <p>One requirement, INTCALC-E2, was changed after the Java replaced the original: the Java
 * updates the last account that has category balances, and the original does not. Each case states
 * that account's figures for the Java alone and leaves that one account out of the comparison of
 * the account file. Everything else is compared with the original as before.
 */
@Tag("mobuild")
class CBACT04CVerifyTest {

  // --- Dataset NameRefs -------------------------------------------------------

  static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);
  static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
  static final NameRef<VsamFile> DISCGRP = NameRef.of("DISCGRP", VsamFile.class);
  static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
  static final NameRef<FlatFile> TRANSACT = NameRef.of("TRANSACT", FlatFile.class);

  // --- VSAM cluster definitions -----------------------------------------------

  // TCATBALF: primary key = account number, transaction type and category (11+2+4=17 bytes) at
  // offset 0; record 50 bytes. The program reads it in key order; the seed still uses the key.
  private static final VsamClusterDefinition TCATBALF_CLUSTER =
      VsamClusterDefinition.builder("TCATBALIDX")
          .primaryKey("pk", 0, 17)
          .build();

  // XREFFILE: primary key = card number (16 bytes) at offset 0; record 50 bytes.
  // Alternate key = the account number in the cross-reference (11 digits) at offset 25.
  // The program reads the cross-reference by this alternate key.
  // The alternate index is defined NONUNIQUEKEY (XREFFILE.jcl): an account may have several cards.
  private static final VsamClusterDefinition XREFFILE_CLUSTER =
      VsamClusterDefinition.builder("XREFIDX")
          .primaryKey("pk", 0, 16)
          .alternateKey("AWS.M2.CARDDEMO.CARDXREF.VSAM.AIX.PATH", 25, 11, true)
          .build();

  // DISCGRP: primary key = group, transaction type and category (10+2+4=16 bytes) at offset 0;
  // record 50 bytes.
  private static final VsamClusterDefinition DISCGRP_CLUSTER =
      VsamClusterDefinition.builder("DISCGRPIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // ACCTFILE: primary key = account number (11 digits) at offset 0; record 300 bytes.
  // Opened I-O: program reads accounts and rewrites them with updated balances.
  private static final VsamClusterDefinition ACCTFILE_CLUSTER =
      VsamClusterDefinition.builder("ACCTIDX")
          .primaryKey("pk", 0, 11)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(TCATBALF, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TCATBALF.VSAM.KSDS", TCATBALF_CLUSTER))
        .bind(XREFFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", XREFFILE_CLUSTER))
        .bind(DISCGRP, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.DISCGRP.VSAM.KSDS", DISCGRP_CLUSTER))
        .bind(ACCTFILE, Disposition.IO,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", ACCTFILE_CLUSTER))
        .bind(TRANSACT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.SYSTRAN(+1)", Codecs.fixed(350)))
        .build();
  }

  // Clock pinned to 2022-07-18T00:00:00Z — matches the PARM date 2022071800.
  // Pins the current date and time so the transaction timestamps are the same on every run.
  private static final Instant FIXED_CLOCK = Instant.parse("2022-07-18T00:00:00Z");

  // The run date parameter the job passes to the step: PARM='2022071800'.
  private static final String JCL_PARM = "2022071800";

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBACT04C", InterestPosting::new, plan, tmp, info);
  }

  // --- The account file, where requirement INTCALC-E2 was changed -------------

  /**
   * The two runs leave the same account file, byte for byte, apart from the account with this
   * number: the last account that has category balances, which the Java updates and the original
   * does not.
   */
  private static void accountFilesMatchExceptAccount(long number, BothRuns runs) {
    if (BothRuns.originalIsRun()) {
      AccountFileComparison.sameExceptAccount(
          number, runs.original().records("ACCTFILE"), runs.java().records("ACCTFILE"));
    }
  }

  // --- VSAM record helper -----------------------------------------------------

  private static RecordsChanged.Record vsam(byte[] image, int keyOffset, int keyLength) {
    return new RecordsChanged.Record(
        Arrays.copyOfRange(image, keyOffset, keyOffset + keyLength),
        image);
  }

  // --- Empty files -----------------------------------------------------------

  /** Every file is empty: no category balances, no accounts, no cards and no rates. */
  @Test
  @DisplayName(
      "With 0 category balances and no accounts on file the run prints only its start and end"
          + " lines")
  void noBalancesAndNoAccountsPrintOnlyTheStartAndEndLines(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(DISCGRP, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.printedLines()).as(G1 + "; " + G3).containsExactly(InterestRun.START, InterestRun.END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
  }

  // --- Rates, interest transactions and an unknown account -------------------

  /**
   * Account 00000000001, in group DEFAULT at $0.00, has one $1,000.00 balance of type PU, category
   * 1, at 18.00%. It is the only account, and so the last in the file.
   */
  @Test
  @DisplayName(
      "A $15.00 interest transaction is written as type 01, category 5, source System,"
          + " description Int. for a/c 00000000001")
  void interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      InterestTransaction interest = run.interestTransaction(1);
      check.assertThat(interest)
          .as(D3)
          .extracting(
              InterestTransaction::type,
              InterestTransaction::category,
              InterestTransaction::source,
              InterestTransaction::description,
              InterestTransaction::merchantId,
              InterestTransaction::merchantName,
              InterestTransaction::merchantCity,
              InterestTransaction::merchantZip)
          .containsExactly("01", 5, "System", "Int. for a/c 00000000001", 0L, "", "", "");
      check.assertThat(interest.amount()).as(C1).isEqualByComparingTo("15.00");
      check.assertThat(interest)
          .as(D4)
          .extracting(InterestTransaction::originTimestamp, InterestTransaction::processingTimestamp)
          .containsExactly("2022-07-18-00.00.00.000000", "2022-07-18-00.00.00.000000");
      check.assertThat(run.printedLines()).as(G1 + "; " + G3).startsWith(InterestRun.START).endsWith(InterestRun.END);
      check.assertThat(run.balancesPrinted()).as(G2).containsExactly("00000000001PU0001");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "15.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Accounts 00000000001 and 00000000002, each at $0.00 with a card of its own, have one balance
   * each, $500.00 and $800.00, at the DEFAULT rate of 12.00%.
   */
  @Test
  @DisplayName(
      "The second account's interest transaction is numbered 2022071800000002, counting on from"
          + " the first account's")
  void secondAccountsTransactionContinuesTheRunsNumbering(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "500.00"),
                        categoryBalance(2L, "PU", 1, "800.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("0000000000000001", 1L, 1L),
                        cardFor("0000000000000002", 2L, 2L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "12.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"),
                        accountWithNoCycleAmounts(2L, "DEFAULT", "0.00", OTHER_LIMITS_AND_DATES))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions())
          .as(D2)
          .extracting(InterestTransaction::id)
          .containsExactly("2022071800000001", "2022071800000002");
      check.assertThat(run.interestTransactions())
          .as(D6)
          .extracting(InterestTransaction::cardNumber)
          .containsExactly("0000000000000001", "0000000000000002");
      check.assertThat(run.account(1)).as(E1).isEqualTo(Account.active(1, "5.00", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "8.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001, in group SILVER at $0.00, has one $1,000.00 balance of type PU, category
   * 1. The rate file holds no SILVER rate, only the DEFAULT group's 15.00% for that type and
   * category.
   */
  @Test
  @DisplayName(
      "A SILVER account with no SILVER rate earns $12.50 on $1,000.00 at the DEFAULT rate of"
          + " 15.00%")
  void accountWhoseGroupHasNoRateIsChargedTheDefaultRate(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        // No SILVER rate for this balance, so the program falls back to the DEFAULT one.
                        interestRate("DEFAULT", "PU", 1, "15.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "SILVER", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(B2).hasSize(1);
      check.assertThat(run.interestTransaction(1).amount()).as(B2).isEqualByComparingTo("12.50");
      check.assertThat(run.printedLines())
          .as(G4)
          .containsSubsequence("DISCLOSURE GROUP RECORD MISSING", "TRY WITH DEFAULT GROUP CODE");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "12.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Account 00000000001, in group DEFAULT at $0.00, has one $1,000.00 balance of type PU, category
   * 1, whose DEFAULT rate is 0.00%.
   */
  @Test
  @DisplayName(
      "A $1,000.00 balance at a rate of 0.00% earns nothing and writes no interest transaction")
  void zeroRateWritesNoInterestTransaction(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "0.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(B3).isEmpty();
      check.assertThat(run.printedLines()).as(G1 + "; " + G3).startsWith(InterestRun.START).endsWith(InterestRun.END);
      check.assertThat(run.balancesPrinted()).as(G2).containsExactly("00000000001PU0001");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
  }

  /** A balance for account 1 while the account, cross-reference and rate files are empty. */
  @Test
  @DisplayName("A balance for account 00000000001, which the account file does not hold, cancels the run")
  void balanceForAnUnknownAccountCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(DISCGRP, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F1)
          .containsSubsequence(
              "ACCOUNT NOT FOUND: 00000000001", "ERROR READING ACCOUNT FILE", InterestRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- Several balances, and a balance with no rate --------------------------

  /**
   * Account 00000000001, in group SILVER at $0.00, has one $1,000.00 balance of type PU, category
   * 1. The rate file is empty, so it holds neither a SILVER nor a DEFAULT rate.
   */
  @Test
  @DisplayName("A $1,000.00 balance with no SILVER rate and no DEFAULT rate cancels the run")
  void balanceWithNoRateInItsGroupOrDefaultCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // The rate file is empty: the SILVER rate is not found, so the program tries DEFAULT, which is
    // not found either, and the run is canceled.
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of()),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "SILVER", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F4 + "; " + G4)
          .containsSubsequence(
              "DISCLOSURE GROUP RECORD MISSING",
              "TRY WITH DEFAULT GROUP CODE",
              "ERROR READING DEFAULT DISCLOSURE GROUP",
              InterestRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Account 00000000001, in group DEFAULT at $0.00, has two balances of type PU: $500.00 in
   * category 1 at 12.00% and $800.00 in category 2 at 18.00%. It is the only account, and so the
   * last in the file.
   */
  @Test
  @DisplayName(
      "Two balances of one account write 2 interest transactions, $5.00 and $12.00, not one of"
          + " $17.00")
  void eachBalanceOfAnAccountGetsItsOwnInterestTransaction(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "500.00"),
                        categoryBalance(1L, "PU", 2, "800.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "12.00"),
                        interestRate("DEFAULT", "PU", 2, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(2);
      check.assertThat(run.interestTransaction(1).amount())
          .as(D1 + "; " + B1)
          .isEqualByComparingTo("5.00");
      check.assertThat(run.interestTransaction(2).amount())
          .as(D1 + "; " + B1)
          .isEqualByComparingTo("12.00");
      check.assertThat(run.interestTransaction(2))
          .as(D3)
          .extracting(
              InterestTransaction::type,
              InterestTransaction::category,
              InterestTransaction::source,
              InterestTransaction::description,
              InterestTransaction::merchantId,
              InterestTransaction::merchantName,
              InterestTransaction::merchantCity,
              InterestTransaction::merchantZip)
          .containsExactly("01", 5, "System", "Int. for a/c 00000000001", 0L, "", "", "");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "17.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Account 00000000001, in group DEFAULT at $1,000.00, has one $0.00 balance of type PU, category
   * 1, at 18.00%. It is the only account, and so the last in the file.
   */
  @Test
  @DisplayName(
      "A $0.00 balance at 18.00% still writes an interest transaction for $0.00 (as the original"
          + " behaves)")
  void zeroBalanceStillWritesAnInterestTransactionForNothing(@TempDir Path tmp, TestInfo info) throws Exception {
    // The rate is not zero, so the interest is worked out: 0 * 18 / 1200 = 0, written as a
    // transaction for $0.00.
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "0.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D5).hasSize(1);
      InterestTransaction interest = run.interestTransaction(1);
      check.assertThat(interest.amount()).as(D5).isEqualByComparingTo("0.00");
      check.assertThat(interest.id()).as(D5).isEqualTo("2022071800000001");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
  }

  // --- Missing files and an account without a card ---------------------------

  /** The category-balance file is missing; the cross-reference, rate and account files are empty. */
  @Test
  @DisplayName(
      "A missing category-balance file cancels the run: ABENDING PROGRAM is its last line and the"
          + " return code is 231")
  void missingCategoryBalanceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    Absent.of(TCATBALF),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(DISCGRP, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
      check.assertThat(run.printedLines())
          .as(A1)
          .containsSubsequence(
              InterestRun.START, "ERROR OPENING TRANSACTION CATEGORY BALANCE", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** The cross-reference file is missing; the category-balance, rate and account files are empty. */
  @Test
  @DisplayName(
      "A missing cross-reference file cancels the run with ERROR OPENING CROSS REF FILE and"
          + " return code 231")
  void missingCrossReferenceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of()),
                    Absent.of(XREFFILE),
                    RecordsContent.of(DISCGRP, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      // The file status the original glues to the end of the message is left to the comparison.
      check.assertThat(run.printedLines())
          .as(A1)
          .startsWith(InterestRun.START)
          .anyMatch(line -> line.startsWith("ERROR OPENING CROSS REF FILE"))
          .endsWith(InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** The rate file is missing; the category-balance, cross-reference and account files are empty. */
  @Test
  @DisplayName(
      "A missing rate file is reported as ERROR OPENING DALY REJECTS FILE, with return code"
          + " 231 (as the original behaves)")
  void missingRateFileIsReportedAsTheDailyRejectsFile(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DISCGRP),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(A2 + "; " + A1)
          .containsSubsequence("ERROR OPENING DALY REJECTS FILE", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** The account file is missing; the category-balance, cross-reference and rate files are empty. */
  @Test
  @DisplayName(
      "A missing account file cancels the run with ERROR OPENING ACCOUNT MASTER FILE and return"
          + " code 231")
  void missingAccountFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(DISCGRP, List.of()),
                    Absent.of(ACCTFILE),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(A1)
          .containsSubsequence("ERROR OPENING ACCOUNT MASTER FILE", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Account 00000000001 is in the account file and has one $1,000.00 balance with a DEFAULT rate of
   * 18.00%, but the cross-reference file holds no card for it.
   */
  @Test
  @DisplayName(
      "Account 00000000001, which has no card in the cross-reference, cancels the run with ERROR"
          + " READING XREF FILE")
  void accountWithNoCardCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // The account is on file, so reading it succeeds; only its card is missing.
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "ACCOUNT NOT FOUND: 00000000001", "ERROR READING XREF FILE", InterestRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- Credit balances and the last account ----------------------------------

  /**
   * Account 00000000001, the only account and so the last, stands at $1,000.00 and has one balance
   * of -$500.00 (a credit) at the DEFAULT rate of 18.00%.
   */
  @Test
  @DisplayName(
      "A credit balance of -$500.00 at 18.00% is credited -$7.50 of interest (as the original"
          + " behaves)")
  void creditBalanceIsCreditedInterestAtItsRate(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(categoryBalance(1L, "PU", 1, "-500.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L, 1L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(C3).hasSize(1);
      check.assertThat(run.interestTransaction(1).amount())
          .as(C3)
          .isEqualByComparingTo("-7.50");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "992.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Account 00000000001, in group GOLD, has a $1,200.00 balance and account 00000000002, in group
   * DEFAULT, a $600.00 balance, both at $0.00 with a card each; the only rate is DEFAULT's 12.00%.
   */
  @Test
  @DisplayName(
      "The last account earns $6.00 and goes from $0.00 to $6.00, as the one before goes to $12.00"
          + " (changed from the original)")
  void lastAccountIsUpdatedLikeTheOneBefore(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1200.00"),
                        categoryBalance(2L, "PU", 1, "600.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("0000000000000001", 1L, 1L),
                        cardFor("0000000000000002", 2L, 2L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "12.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "GOLD", "0.00"),
                        accountWithNoCycleAmounts(2L, "DEFAULT", "0.00", OTHER_LIMITS_AND_DATES))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1)).as(E1).isEqualTo(Account.active(1, "12.00", "0.00", "0.00"));
      check.assertThat(run.interestTransaction(1).amount()).as(B2).isEqualByComparingTo("12.00");
      check.assertThat(run.timesPrinted("DISCLOSURE GROUP RECORD MISSING")).as(G4).isEqualTo(1);
      check.assertThat(run.timesPrinted("TRY WITH DEFAULT GROUP CODE")).as(G4).isEqualTo(1);
      check.assertThat(run.interestTransaction(2).cardNumber()).as(D6).isEqualTo("0000000000000002");
      check.assertThat(run.interestTransaction(2).amount()).as(D1).isEqualByComparingTo("6.00");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "6.00", "0.00", "0.00")));
    runs.originalShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2))
            .as("the original does not update the last account")
            .isEqualTo(Account.active(2, "0.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  // --- An account with more than one card ---------------------------------------

  /**
   * Accounts 00000000001, 00000000002 and 00000000003 each have one $500.00 balance at the DEFAULT
   * rate of 12.00%; the cross-reference holds one card for accounts 1 and 3 and two for account 2.
   */
  @Test
  @DisplayName(
      "An account with 2 cards in the cross-reference cancels the run with ERROR READING XREF"
          + " FILE (as the original behaves)")
  void accountWithTwoCardsCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "500.00"),
                        categoryBalance(2L, "PU", 1, "500.00"),
                        categoryBalance(3L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        // Cards 1 and 4 belong to accounts 1 and 3; cards 2 and 3 both belong to account 2.
                        cardFor("0000000000000001", 1L, 1L),
                        cardFor("0000000000000002", 2L, 2L),
                        cardFor("0000000000000003", 2L, 2L),
                        cardFor("0000000000000004", 3L, 3L))),
                    RecordsContent.of(DISCGRP, List.of(interestRate("DEFAULT", "PU", 1, "12.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountWithNoCycleAmounts(1L, "DEFAULT", "0.00"),
                        accountWithNoCycleAmounts(2L, "DEFAULT", "0.00"),
                        accountWithNoCycleAmounts(3L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F3)
          .containsSubsequence("ERROR READING XREF FILE", InterestRun.ABENDING)
          .doesNotContain("ACCOUNT NOT FOUND: 00000000002");
      check.assertThat(run.balancesPrinted())
          .as(F3 + "; " + G2)
          .containsExactly("00000000001PU0001", "00000000002PU0001");
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- Several accounts in one run --------------------------------------------

  /**
   * Account 00000000001 (GOLD) has $100.00 at 12.35%, account 00000000002 (SILVER) $1,000.00 at
   * 18.00% and $250.55 at 24.00%, and account 00000000003 (GOLD) $77.77 at 12.35%, each with a card
   * and with cycle amounts of $10.00 and -$5.00.
   */
  @Test
  @DisplayName(
      "$100.00 at 12.35% earns $1.02 for the month: the part of a cent is dropped, not rounded up"
          + " to $1.03")
  void partOfACentIsDroppedFromTheMonthlyInterest(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "01", 1, "100.00"),
                        categoryBalance(2L, "01", 1, "1000.00"),
                        categoryBalance(2L, "02", 2, "250.55"),
                        categoryBalance(3L, "01", 1, "77.77"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L),
                        cardFor("4000000000000003", 3L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("GOLD", "01", 1, "12.35"),
                        interestRate("SILVER", "01", 1, "18.00"),
                        interestRate("SILVER", "02", 2, "24.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "GOLD", "1000.00"),
                        accountInGroup(2L, "SILVER", "2500.50"),
                        accountInGroup(3L, "GOLD", "-75.25"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestAmountsOf(1)).as(C1 + "; " + C2).containsExactly(new BigDecimal("1.02"));
      check.assertThat(run.interestAmountsOf(2))
          .as(B1)
          .containsExactly(new BigDecimal("15.00"), new BigDecimal("5.01"));
      check.assertThat(run.interestTransactions()).as(D1).hasSize(4);
      check.assertThat(run.interestTransactions())
          .as(D2)
          .extracting(InterestTransaction::id)
          .containsExactly(
              "2022071800000001", "2022071800000002", "2022071800000003", "2022071800000004");
      check.assertThat(run.interestTransactions())
          .as(D6)
          .extracting(InterestTransaction::cardNumber)
          .containsExactly(
              "4000000000000001", "4000000000000002", "4000000000000002", "4000000000000003");
      check.assertThat(run.account(2).currentBalance()).as(C4).isEqualByComparingTo("2520.51");
      check.assertThat(run.account(1))
          .as(E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1001.02", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(3)).as(E2).isEqualTo(Account.active(3, "-74.45", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(3, runs);
  }

  // --- Cases found by the concolic testing engine ---------------------------------
  //
  // The engine worked out these inputs from the COBOL source: each one sends the program
  // through a sequence of decisions that no earlier case combined in one run. The values are
  // written here as ordinary records so the case can be read.

  /**
   * One GOLD account with balances of $0.00, $200.00, $300.00 and $0.00 on categories 1 to 4:
   * categories 1 and 2 have only a DEFAULT rate of 18.00%, categories 3 and 4 a GOLD rate of 9.00%.
   */
  @Test
  @DisplayName(
      "Two of four balances fall back to the DEFAULT rate, so TRY WITH DEFAULT GROUP CODE is"
          + " printed 2 times")
  void eachBalanceThatFallsBackPrintsTheDefaultRateLines(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "0.00"),
                        categoryBalance(1L, "PU", 2, "200.00"),
                        categoryBalance(1L, "PU", 3, "300.00"),
                        categoryBalance(1L, "PU", 4, "0.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("DEFAULT", "PU", 2, "18.00"),
                        interestRate("GOLD", "PU", 3, "9.00"),
                        interestRate("GOLD", "PU", 4, "9.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "GOLD", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.timesPrinted("DISCLOSURE GROUP RECORD MISSING")).as(G4).isEqualTo(2);
      check.assertThat(run.timesPrinted("TRY WITH DEFAULT GROUP CODE")).as(G4).isEqualTo(2);
      check.assertThat(run.interestAmountsOf(1))
          .as(B2 + "; " + D5)
          .containsExactly(
              new BigDecimal("0.00"), new BigDecimal("3.00"), new BigDecimal("2.25"), new BigDecimal("0.00"));
      check.assertThat(run.interestTransactions()).as(D1).hasSize(4);
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "5.25", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * One GOLD account with balances of $100.00, $200.00 and $300.00 on categories 1 to 3: category 1
   * has only a DEFAULT rate, category 2 a GOLD rate, and category 3 neither.
   */
  @Test
  @DisplayName(
      "After two balances that have a rate, a third of $300.00 with no GOLD or DEFAULT rate"
          + " cancels the run")
  void thirdBalanceWithNoRateAnywhereCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "100.00"),
                        categoryBalance(1L, "PU", 2, "200.00"),
                        categoryBalance(1L, "PU", 3, "300.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("0000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("GOLD", "PU", 2, "9.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "GOLD", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F4)
          .containsSubsequence("ERROR READING DEFAULT DISCLOSURE GROUP", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted())
          .as(G2)
          .containsExactly("00000000001PU0001", "00000000001PU0002", "00000000001PU0003");
      check.assertThat(run.timesPrinted("TRY WITH DEFAULT GROUP CODE")).as(G4).isEqualTo(2);
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  private static RecordsChanged.Record categoryBalance(
      long acctId, String typeCd, int catCd, String balance) {
    CategoryBalanceLayout b = new CategoryBalanceLayout();
    b.key().accountNumber().set(BigInteger.valueOf(acctId));
    b.key().typeCode().set(typeCd);
    b.key().categoryCode().set(BigInteger.valueOf(catCd));
    b.amount().set(new BigDecimal(balance));
    return vsam(b.getBytes(), 0, 17);
  }

  // A card whose customer number is 100 more than its account number.
  private static RecordsChanged.Record cardFor(String cardNum, long acctId) {
    return cardFor(cardNum, acctId, 100L + acctId);
  }

  private static RecordsChanged.Record cardFor(String cardNum, long acctId, long custId) {
    CardCrossReferenceLayout x = new CardCrossReferenceLayout();
    x.cardNumber().set(cardNum);
    x.customerNumber().set(BigInteger.valueOf(custId));
    x.accountNumber().set(BigInteger.valueOf(acctId));
    return vsam(x.getBytes(), 0, 16);
  }

  private static RecordsChanged.Record interestRate(
      String groupId, String typeCd, int catCd, String percent) {
    DisclosureGroupLayout d = new DisclosureGroupLayout();
    d.key().disclosureGroup().set(groupId);
    d.key().typeCode().set(typeCd);
    d.key().categoryCode().set(BigInteger.valueOf(catCd));
    d.interestRate().set(new BigDecimal(percent));
    return vsam(d.getBytes(), 0, 16);
  }

  // An active account that starts with a cycle credit of $10.00 and a cycle debit of -$5.00.
  private static RecordsChanged.Record accountInGroup(long acctId, String groupId, String balance) {
    return accountInGroup(acctId, groupId, balance, account -> {});
  }

  private static RecordsChanged.Record accountInGroup(
      long acctId, String groupId, String balance, Consumer<AccountLayout> change) {
    return account(acctId, groupId, balance, "10.00", "-5.00", change);
  }

  // An active account that starts with a cycle credit and a cycle debit of $0.00.
  private static RecordsChanged.Record accountWithNoCycleAmounts(
      long acctId, String groupId, String balance) {
    return accountWithNoCycleAmounts(acctId, groupId, balance, account -> {});
  }

  private static RecordsChanged.Record accountWithNoCycleAmounts(
      long acctId, String groupId, String balance, Consumer<AccountLayout> change) {
    return account(acctId, groupId, balance, "0.00", "0.00", change);
  }

  // Every other field of the account has one fixed value, which the caller may then replace.
  private static RecordsChanged.Record account(
      long acctId,
      String groupId,
      String balance,
      String cycleCredit,
      String cycleDebit,
      Consumer<AccountLayout> change) {
    AccountLayout a = new AccountLayout();
    a.accountNumber().set(BigInteger.valueOf(acctId));
    a.activeStatus().set("Y");
    a.currentBalance().set(new BigDecimal(balance));
    a.creditLimit().set(new BigDecimal("5000.00"));
    a.cashCreditLimit().set(new BigDecimal("1000.00"));
    a.openDate().set("2020-01-01");
    a.expirationDate().set("2025-01-01");
    a.reissueDate().set("2023-01-01");
    a.cycleCredit().set(new BigDecimal(cycleCredit));
    a.cycleDebit().set(new BigDecimal(cycleDebit));
    a.zipCode().set("12345");
    a.disclosureGroup().set(groupId);
    change.accept(a);
    return vsam(a.getBytes(), 0, 11);
  }

  // Limits, dates and a zip code different from the usual ones. The program reads none of them.
  private static final Consumer<AccountLayout> OTHER_LIMITS_AND_DATES =
      account -> {
        account.creditLimit().set(new BigDecimal("3000.00"));
        account.cashCreditLimit().set(new BigDecimal("500.00"));
        account.openDate().set("2021-06-01");
        account.expirationDate().set("2026-06-01");
        account.reissueDate().set("2024-06-01");
        account.zipCode().set("67890");
      };

  // --- One rule at a time ----------------------------------------------------

  /**
   * Account 00000000001 at $1,000.00 with a credit balance of -$100.00, then account 00000000002 at
   * $0.00 with a $1,000.00 balance, both charged 12.35% in the DEFAULT group.
   */
  @Test
  @DisplayName(
      "A credit balance of -$100.00 at 12.35% earns -$1.02: the part of a cent is cut toward"
          + " zero, not down to -$1.03")
  void creditBalancesInterestIsCutTowardZero(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "-100.00"),
                        categoryBalance(2L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "12.35"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(2);
      check.assertThat(run.interestTransaction(1).amount())
          .as(C2 + "; " + C3)
          .isEqualByComparingTo("-1.02");
      check.assertThat(run.account(1))
          .as(C3 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "998.98", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "10.29", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001 at $1,000.00 in the GOLD group, whose two balances GOLD charges at 0.00%,
   * then account 00000000002 at $2,500.50 in the DEFAULT group with $1,000.00 at 18.00% and $250.55
   * at 24.00%; both start with a cycle credit of $10.00 and a cycle debit of -$5.00.
   */
  @Test
  @DisplayName(
      "An account whose rates are all 0.00% earns nothing, yet its $10.00 cycle credit is cleared"
          + " to $0.00")
  void accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "500.00"),
                        categoryBalance(1L, "PU", 2, "300.00"),
                        categoryBalance(2L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 2, "250.55"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("DEFAULT", "PU", 2, "24.00"),
                        interestRate("GOLD", "PU", 1, "0.00"),
                        interestRate("GOLD", "PU", 2, "0.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "GOLD", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "2500.50"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1))
          .as(E3 + "; " + E1)
          .isEqualTo(Account.active(1, "1000.00", "0.00", "0.00"));
      check.assertThat(run.interestTransactions()).as(B3).hasSize(2);
      check.assertThat(run.interestTransaction(1).description())
          .as(B3)
          .isEqualTo("Int. for a/c 00000000002");
      check.assertThat(run.interestTransaction(1).id()).as(D2).isEqualTo("2022071800000001");
      check.assertThat(run.interestTransaction(2).id()).as(D2).isEqualTo("2022071800000002");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "2520.51", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 1, not active, at $1,000.00 with a $1,000.00 balance at 18.00%, then account 2, active,
   * with $500.00 at the same rate; both start with a cycle credit of $10.00 and a cycle debit of
   * -$5.00.
   */
  @Test
  @DisplayName("An account that is not active is charged $15.00 on $1,000.00 at 18.00% and updated (as the original behaves)")
  void inactiveAccountIsChargedAndUpdatedLikeAnActiveOne(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(
                            1L, "DEFAULT", "1000.00", account -> account.activeStatus().set("N")),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      InterestTransaction interest = run.interestTransaction(1);
      check.assertThat(interest.description()).as(C5).isEqualTo("Int. for a/c 00000000001");
      check.assertThat(interest.amount()).as(C5).isEqualByComparingTo("15.00");
      check.assertThat(run.account(1))
          .as(C5 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.inactive(1, "1015.00", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "7.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001 at $1,000.00, with a cycle credit of $10.00 and a cycle debit of -$5.00, its
   * card and a DEFAULT rate of 18.00% are on file, but the category-balance file is empty.
   */
  @Test
  @DisplayName(
      "An account with no category balances keeps its $1,000.00 balance and its $10.00 cycle"
          + " credit")
  void accountWithoutBalancesIsLeftAsItWas(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of()),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1)).as(A5).isEqualTo(Account.active(1, "1000.00", "10.00", "-5.00"));
      check.assertThat(run.interestTransactions()).as(A5).isEmpty();
      check.assertThat(run.printedLines()).as(G1 + "; " + G3).containsExactly(InterestRun.START, InterestRun.END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $1,000.00 balance for account 00000000001, its card and a DEFAULT rate of 18.00% are on file,
   * but the account file is missing.
   */
  @Test
  @DisplayName(
      "With the account file missing, the run stops before it reads the $1,000.00 balance on file")
  void missingAccountFileStopsTheRunBeforeAnyBalanceIsRead(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    Absent.of(ACCTFILE),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(A1)
          .containsSubsequence(
              InterestRun.START, "ERROR OPENING ACCOUNT MASTER FILE", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Account 00000000001 at $1,000.00 in the PROMO group, whose $1,000.00 balance PROMO charges at
   * -12.00%, then account 00000000002 at $0.00 in the DEFAULT group with $500.00 at 18.00%.
   */
  @Test
  @DisplayName(
      "A rate of -12.00% on $1,000.00 writes -$10.00 of interest and takes the account to $990.00")
  void negativeRateIsAppliedLikeAnyRateThatIsNotZero(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("PROMO", "PU", 1, "-12.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "PROMO", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransaction(1).amount())
          .as(C3)
          .isEqualByComparingTo("-10.00");
      check.assertThat(run.interestTransactions()).as(C3).hasSize(2);
      check.assertThat(run.account(1))
          .as(C3 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "990.00", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "7.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 1 at $1,000.00 with two balances of $100.00 (type PU, categories 1 and 2), then account 2
   * at $0.00 with $100.00 on category 1, all charged 12.35% in the DEFAULT group.
   */
  @Test
  @DisplayName("Two $100.00 balances at 12.35% add $2.04 to the account, not $2.05")
  void twoBalancesAddTheirInterestEachAlreadyCutToTheCent(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "100.00"),
                        categoryBalance(1L, "PU", 2, "100.00"),
                        categoryBalance(2L, "PU", 1, "100.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "12.35"),
                        interestRate("DEFAULT", "PU", 2, "12.35"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(3);
      check.assertThat(run.interestTransaction(1).amount()).as(C1 + "; " + C2).isEqualByComparingTo("1.02");
      check.assertThat(run.interestTransaction(2).amount()).as(C1 + "; " + C2).isEqualByComparingTo("1.02");
      check.assertThat(run.account(1))
          .as(C4 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1002.04", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "1.02", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * The job is given the eleven-character run date 20220718001. Account 00000000001, the only
   * account, is at $0.00 with two $1,000.00 balances at 18.00% in the DEFAULT group.
   */
  @Test
  @DisplayName(
      "With the run date 20220718001 the two interest transactions are 2022071800000001 and"
          + " 2022071800000002")
  void runDateLongerThanTenCharactersGivesIdsFromItsFirstTen(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm("20220718001")
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(1L, "PU", 2, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("DEFAULT", "PU", 2, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransaction(1).id()).as(D2).isEqualTo("2022071800000001");
      check.assertThat(run.interestTransaction(2).id()).as(D2).isEqualTo("2022071800000002");
      check.assertThat(run.interestTransactions()).as(D1).hasSize(2);
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "30.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * The job is given the run date 2022063000 while the clock reads 2022-07-18 00:00:00. Account
   * 00000000001, the only account, is at $1,000.00 with one $1,000.00 balance at 18.00% in the
   * DEFAULT group.
   */
  @Test
  @DisplayName(
      "With the run date 2022063000 and the clock on 18 July 2022, the interest transaction's id is"
          + " 2022063000000001")
  void runDateDifferentFromTheClockStartsTheIds(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm("2022063000")
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.interestTransaction(1).id()).as(A4 + "; " + D2).isEqualTo("2022063000000001");
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(1);
      check.assertThat(run.interestTransaction(1).amount()).as(C1).isEqualByComparingTo("15.00");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "1015.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Account 00000000001 in group SILVER at $1,000.00 has two $1,000.00 balances, type 01 and type 02,
   * both of category 1, which SILVER charges at 12.00% and 24.00%; account 00000000002 follows with
   * $500.00 of type 01, category 1.
   */
  @Test
  @DisplayName(
      "Types 01 and 02 of category 1, at 12.00% and 24.00%, earn $10.00 and $20.00 on $1,000.00"
          + " each")
  void ratesForOneCategoryDifferByTransactionType(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "01", 1, "1000.00"),
                        categoryBalance(1L, "02", 1, "1000.00"),
                        categoryBalance(2L, "01", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("SILVER", "01", 1, "12.00"),
                        interestRate("SILVER", "02", 1, "24.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "SILVER", "1000.00"),
                        accountInGroup(2L, "SILVER", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.interestTransaction(1).amount()).as(B1).isEqualByComparingTo("10.00");
      check.assertThat(run.interestTransaction(2).amount()).as(B1).isEqualByComparingTo("20.00");
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1))
          .as(B1 + "; " + C4 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1030.00", "0.00", "0.00"));
      check.assertThat(run.interestTransaction(3).amount()).as(C1).isEqualByComparingTo("5.00");
      check.assertThat(run.interestTransactions()).as(D1).hasSize(3);
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "5.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  // The time of day this case runs at, on the whole second: the runs take the clock to the second.
  private static final Instant AFTERNOON_CLOCK = Instant.parse("2022-07-18T13:45:30Z");

  /**
   * The clock reads 2022-07-18 13:45:30. Account 00000000001, the only account, is at $1,000.00 with
   * one $1,000.00 balance at 18.00% in the DEFAULT group.
   */
  @Test
  @DisplayName("With the clock at 13:45:30 on 18 July 2022 both timestamps read 2022-07-18-13.45.30.000000")
  void timestampsCarryTheTimeOfDayOfTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(AFTERNOON_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.interestTransaction(1))
          .as(D4)
          .extracting(InterestTransaction::originTimestamp, InterestTransaction::processingTimestamp)
          .containsExactly("2022-07-18-13.45.30.000000", "2022-07-18-13.45.30.000000");
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransaction(1).id()).as(D2).isEqualTo("2022071800000001");
      check.assertThat(run.interestTransaction(1).amount()).as(C1).isEqualByComparingTo("15.00");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "1015.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Accounts 00000000001, 00000000002 and 00000000003, each at $1,000.00 with a cycle credit of
   * $10.00 and a cycle debit of -$5.00; accounts 1 and 3 have one $1,000.00 balance each at 18.00%,
   * account 2 has none.
   */
  @Test
  @DisplayName(
      "Account 00000000002, with no balances, between two accounts that have some, keeps its $10.00"
          + " cycle credit")
  void accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(3L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L),
                        cardFor("4000000000000003", 3L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "1000.00"),
                        accountInGroup(3L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.account(2)).as(E4).isEqualTo(Account.active(2, "1000.00", "10.00", "-5.00"));
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1))
          .as(E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1015.00", "0.00", "0.00"));
      check.assertThat(run.interestTransactions())
          .as(D1)
          .extracting(InterestTransaction::description)
          .containsExactly("Int. for a/c 00000000001", "Int. for a/c 00000000003");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(3)).as(E2).isEqualTo(Account.active(3, "1015.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(3, runs);
  }

  /**
   * Account 00000000001 at $2,000.00 has one $1,000.00 balance at 18.00%; account 00000000002 at
   * $0.00 follows with $500.00 at the same rate, both in the DEFAULT group.
   */
  @Test
  @DisplayName(
      "An account at $2,000.00 that earns $15.00 is at $2,015.00 once the run moves on to the next"
          + " account")
  void finishedAccountHasItsInterestAddedToItsBalance(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "2000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.account(1))
          .as(E1 + "; " + E3)
          .isEqualTo(Account.active(1, "2015.00", "0.00", "0.00"));
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions())
          .as(C1)
          .extracting(InterestTransaction::amount)
          .containsExactly(new BigDecimal("15.00"), new BigDecimal("7.50"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "7.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001 with card 4000000000000001 and account 00000000002 with card
   * 5100000000000099, each at $0.00 with one $1,000.00 balance at 18.00% in the DEFAULT group.
   */
  @Test
  @DisplayName(
      "The second account's interest transaction carries its own card 5100000000000099, not the"
          + " first account's")
  void eachAccountsInterestCarriesItsOwnCard(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("5100000000000099", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "0.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.interestTransaction(2).cardNumber()).as(D6).isEqualTo("5100000000000099");
      check.assertThat(run.interestTransaction(1).cardNumber()).as(D6).isEqualTo("4000000000000001");
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransaction(2).description())
          .as(D3)
          .isEqualTo("Int. for a/c 00000000002");
      check.assertThat(run.account(1))
          .as(E1 + "; " + E3)
          .isEqualTo(Account.active(1, "15.00", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "15.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  // --- Signs, the DEFAULT group's own rates, the last account with balances, missing files ---

  /**
   * Account 00000000001 at $1,000.00 in the PROMO group has a credit balance of -$1,000.00, which
   * PROMO charges at -12.00%; account 00000000002 at $0.00 in the DEFAULT group follows with
   * $500.00 at 18.00%.
   */
  @Test
  @DisplayName(
      "A credit balance of -$1,000.00 at a rate of -12.00% earns $10.00: two negatives give positive"
          + " interest")
  void negativeBalanceAtANegativeRateEarnsPositiveInterest(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "-1000.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("PROMO", "PU", 1, "-12.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "PROMO", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(2);
      check.assertThat(run.interestTransaction(1).amount()).as(C3).isEqualByComparingTo("10.00");
      check.assertThat(run.account(1))
          .as(C3 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1010.00", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "7.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001 at $1,000.00 in the PROMO group has a $100.00 balance, which PROMO charges
   * at -12.35%; account 00000000002 at $0.00 in the DEFAULT group follows with $500.00 at 18.00%.
   */
  @Test
  @DisplayName(
      "$100.00 at a rate of -12.35% earns -$1.02: the part of a cent is cut toward zero, not down"
          + " to -$1.03")
  void negativeRatesInterestIsCutTowardZero(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "100.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"),
                        interestRate("PROMO", "PU", 1, "-12.35"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "PROMO", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "0.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.interestTransactions()).as(D1).hasSize(2);
      check.assertThat(run.interestTransaction(1).amount())
          .as(C2 + "; " + C3)
          .isEqualByComparingTo("-1.02");
      check.assertThat(run.account(1))
          .as(C3 + "; " + E1 + "; " + E3)
          .isEqualTo(Account.active(1, "998.98", "0.00", "0.00"));
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "7.50", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * Account 00000000001, the only account, in group SILVER at $1,000.00, has three $1,000.00
   * balances: type 01 category 1, type 01 category 2 and type 02 category 1. SILVER has a rate only
   * for type 01 category 3 (30.00%), which no balance uses. DEFAULT charges 12.00% for type 01
   * category 1, 6.00% for type 01 category 2 and 24.00% for type 02 category 1.
   */
  @Test
  @DisplayName(
      "Three balances that fall back to DEFAULT earn $10.00, $5.00 and $20.00: each takes the"
          + " DEFAULT rate of its own type and category")
  void eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory(
      @TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "01", 1, "1000.00"),
                        categoryBalance(1L, "01", 2, "1000.00"),
                        categoryBalance(1L, "02", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "01", 1, "12.00"),
                        interestRate("DEFAULT", "01", 2, "6.00"),
                        interestRate("DEFAULT", "02", 1, "24.00"),
                        interestRate("SILVER", "01", 3, "30.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "SILVER", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.balancesPrinted())
          .as(G2)
          .containsExactly("00000000001010001", "00000000001010002", "00000000001020001");
      check.assertThat(run.interestTransactions())
          .as(B2)
          .extracting(InterestTransaction::amount)
          .containsExactly(new BigDecimal("10.00"), new BigDecimal("5.00"), new BigDecimal("20.00"));
      check.assertThat(run.timesPrinted("DISCLOSURE GROUP RECORD MISSING")).as(G4).isEqualTo(3);
      check.assertThat(run.timesPrinted("TRY WITH DEFAULT GROUP CODE")).as(G4).isEqualTo(3);
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(1)).as(E2).isEqualTo(Account.active(1, "1035.00", "0.00", "0.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(1, runs);
  }

  /**
   * Accounts 00000000001, 00000000002 and 00000000003 are on file, each at $1,000.00 with a cycle
   * credit of $10.00 and a cycle debit of -$5.00. Accounts 1 and 2 have one balance each, $1,000.00
   * and $500.00, at the DEFAULT rate of 18.00%; account 3, the last record of the account file, has
   * none.
   */
  @Test
  @DisplayName(
      "The last account that has balances, 00000000002, is updated; account 00000000003, which"
          + " follows it in the account file and has none, is left as it was")
  void lastAccountWithBalancesIsUpdatedWhenAnotherAccountFollowsItOnFile(
      @TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"),
                        categoryBalance(2L, "PU", 1, "500.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        cardFor("4000000000000001", 1L),
                        cardFor("4000000000000002", 2L),
                        cardFor("4000000000000003", 3L))),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(
                        accountInGroup(1L, "DEFAULT", "1000.00"),
                        accountInGroup(2L, "DEFAULT", "1000.00"),
                        accountInGroup(3L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TRANSACT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G3).isZero();
      check.assertThat(run.account(1))
          .as(E1 + "; " + E3)
          .isEqualTo(Account.active(1, "1015.00", "0.00", "0.00"));
      check.assertThat(run.account(3)).as(E4).isEqualTo(Account.active(3, "1000.00", "10.00", "-5.00"));
      check.assertThat(run.interestTransactions())
          .as(D1)
          .extracting(InterestTransaction::amount)
          .containsExactly(new BigDecimal("15.00"), new BigDecimal("7.50"));
      check.assertThat(run.interestTransaction(2))
          .as(D3)
          .extracting(
              InterestTransaction::type,
              InterestTransaction::category,
              InterestTransaction::source,
              InterestTransaction::description,
              InterestTransaction::merchantId,
              InterestTransaction::merchantName,
              InterestTransaction::merchantCity,
              InterestTransaction::merchantZip)
          .containsExactly("01", 5, "System", "Int. for a/c 00000000002", 0L, "", "", "");
    });
    runs.javaShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2)).as(E2).isEqualTo(Account.active(2, "1007.50", "0.00", "0.00")));
    runs.originalShows(InterestRun::of, (run, check) ->
        check.assertThat(run.account(2))
            .as("the original does not update the last account")
            .isEqualTo(Account.active(2, "1000.00", "10.00", "-5.00")));

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANSACT, ComparisonPolicy.recordsChanged()));
    accountFilesMatchExceptAccount(2, runs);
  }

  /**
   * A $1,000.00 balance for account 00000000001, the account and a DEFAULT rate of 18.00% are on
   * file, but the cross-reference file is missing.
   */
  @Test
  @DisplayName(
      "With the cross-reference file missing, the run stops before it reads the $1,000.00 balance"
          + " on file")
  void missingCrossReferenceFileStopsTheRunBeforeAnyBalanceIsRead(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"))),
                    Absent.of(XREFFILE),
                    RecordsContent.of(DISCGRP, List.of(
                        interestRate("DEFAULT", "PU", 1, "18.00"))),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      // The file status the original glues to the end of the message is left to the comparison.
      check.assertThat(run.printedLines())
          .as(A1)
          .startsWith(InterestRun.START)
          .anyMatch(line -> line.startsWith("ERROR OPENING CROSS REF FILE"))
          .endsWith(InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * A $1,000.00 balance for account 00000000001, the account and its card are on file, but the rate
   * file is missing.
   */
  @Test
  @DisplayName(
      "With the rate file missing, the run stops before it reads the $1,000.00 balance on file")
  void missingRateFileStopsTheRunBeforeAnyBalanceIsRead(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .jclExecParm(JCL_PARM)
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(TCATBALF, List.of(
                        categoryBalance(1L, "PU", 1, "1000.00"))),
                    RecordsContent.of(XREFFILE, List.of(cardFor("4000000000000001", 1L))),
                    Absent.of(DISCGRP),
                    RecordsContent.of(ACCTFILE, List.of(accountInGroup(1L, "DEFAULT", "1000.00"))),
                    Absent.of(TRANSACT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(InterestRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F5).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(A2 + "; " + A1)
          .containsSubsequence(
              InterestRun.START, "ERROR OPENING DALY REJECTS FILE", InterestRun.ABENDING);
      check.assertThat(run.balancesPrinted()).as(A1).isEmpty();
      check.assertThat(run.printedLines())
          .as(F5)
          .endsWith(InterestRun.ABENDING)
          .doesNotContain(InterestRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }
}
