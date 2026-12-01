package carddemo.accountlisting;

import static carddemo.accountlisting.AccountCopyRun.END;
import static carddemo.accountlisting.AccountCopyRun.START;
import static carddemo.accountlisting.Cbact01cRules.A1;
import static carddemo.accountlisting.Cbact01cRules.B1;
import static carddemo.accountlisting.Cbact01cRules.B2;
import static carddemo.accountlisting.Cbact01cRules.C1;
import static carddemo.accountlisting.Cbact01cRules.C2;
import static carddemo.accountlisting.Cbact01cRules.C3;
import static carddemo.accountlisting.Cbact01cRules.C4;
import static carddemo.accountlisting.Cbact01cRules.D1;
import static carddemo.accountlisting.Cbact01cRules.D2;
import static carddemo.accountlisting.Cbact01cRules.D3;
import static carddemo.accountlisting.Cbact01cRules.E1;
import static carddemo.accountlisting.Cbact01cRules.E2;
import static carddemo.accountlisting.Cbact01cRules.F1;
import static carddemo.accountlisting.Cbact01cRules.G1;

import carddemo.programs.BothRuns;
import carddemo.accountlisting.AccountCopyRun.AccountCopy;
import carddemo.accountlisting.AccountCopyRun.BalanceSlots;
import carddemo.accountlisting.AccountCopyRun.LongRecord;
import carddemo.accountlisting.AccountCopyRun.ShortRecord;
import carddemo.records.AccountLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs each case on the original COBOL program of CBACT01C (job READACCT) and on the Java, states
 * what each run shows, and compares the two outputs.
 */
@Tag("mobuild")
class CBACT01CVerifyTest {

  static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
  static final NameRef<FlatFile> OUTFILE = NameRef.of("OUTFILE", FlatFile.class);
  static final NameRef<FlatFile> ARRYFILE = NameRef.of("ARRYFILE", FlatFile.class);
  static final NameRef<FlatFile> VBRCFILE = NameRef.of("VBRCFILE", FlatFile.class);

  private static final VsamClusterDefinition ACCTFILE_CLUSTER =
      VsamClusterDefinition.builder("ACCTIDX")
          .primaryKey("pk", 0, 11)
          .build();

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(ACCTFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", ACCTFILE_CLUSTER))
        .bind(OUTFILE, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.PSCOMP", Codecs.fixed(107)))
        .bind(ARRYFILE, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.ARRYPS", Codecs.fixed(110)))
        .bind(VBRCFILE, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.VBPS", Codecs.variable(80)))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBACT01C", AccountFileListing::new, plan, tmp, info);
  }

  /** An account file with no accounts; the three output files do not exist yet. */
  @Test
  @DisplayName("An empty account file prints only 2 lines: the start line and the end line")
  void emptyAccountFilePrintsOnlyTheStartAndEndLines(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).containsExactly(START, END);
      check.assertThat(run.accountCopies()).as(B1).isEmpty();
      check.assertThat(run.balanceSlots()).as(B1).isEmpty();
      check.assertThat(run.vbrcLengths()).as(B1).isEmpty();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One active account, 00000000001, whose balance, credit limits, cycle credit and cycle debit all
   * differ, with the reissue date 2023-06-15.
   */
  @Test
  @DisplayName("Account 00000000001's balance of 1000.00 is written to both its first and second ARRYFILE slots")
  void balanceIsWrittenToTheFirstTwoBalanceSlots(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct = accountRecord(1L, "Y", "1000.00", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
      BalanceSlots slots = run.balanceSlots(1);
      check.assertThat(slots.accountId()).as(D1).isEqualTo(1L);
      check.assertThat(slots.slot(1).balance()).as(D1).isEqualByComparingTo("1000.00");
      check.assertThat(slots.slot(2).balance()).as(D1).isEqualByComparingTo("1000.00");
      check.assertThat(slots.slot(1).debit()).as(D2).isEqualByComparingTo("1005.00");
      check.assertThat(slots.slot(2).debit()).as(D2).isEqualByComparingTo("1525.00");
      check.assertThat(slots.slot(3).balance()).as(D2).isEqualByComparingTo("-1025.00");
      check.assertThat(slots.slot(3).debit()).as(D2).isEqualByComparingTo("-2500.00");
      check.assertThat(slots.slot(4).balance()).as(D3).isEqualByComparingTo("0.00");
      check.assertThat(slots.slot(4).debit()).as(D3).isEqualByComparingTo("0.00");
      check.assertThat(slots.slot(5).balance()).as(D3).isEqualByComparingTo("0.00");
      check.assertThat(slots.slot(5).debit()).as(D3).isEqualByComparingTo("0.00");
      AccountCopy copy = run.accountCopy(1);
      check.assertThat(copy.reissueDate()).as(C2).isEqualTo("20230615");
      check.assertThat(copy.cycleDebit()).as(C4).isNotEqualTo(new BigDecimal("100.00"));
      check.assertThat(run.vbrcLengths()).as(E1).containsExactly(12, 39);
      check.assertThat(run.printedLines())
          .as(F1)
          .containsSubsequence(
              "ACCT-ID                 :00000000001",
              "ACCT-ACTIVE-STATUS      :Y",
              "ACCT-CURR-BAL           :00000010000{",
              "ACCT-CREDIT-LIMIT       :00000050000{",
              "ACCT-CASH-CREDIT-LIMIT  :00000020000{",
              "ACCT-OPEN-DATE          :2020-01-01",
              "ACCT-EXPIRAION-DATE     :2025-12-31",
              "ACCT-REISSUE-DATE       :2023-06-15",
              "ACCT-CURR-CYC-CREDIT    :00000001500{",
              "ACCT-CURR-CYC-DEBIT     :00000001000{",
              "ACCT-GROUP-ID           :GROUP1    ",
              "-------------------------------------------------",
              "VBRC-REC1:00000000001Y",
              "VBRC-REC2:0000000000100000010000{00000050000{2023");
      check.assertThat(run.printedLines())
          .as(F1)
          .anyMatch(line -> line.startsWith(
              "00000000001Y00000010000{00000050000{00000020000{2020-01-012025-12-312023-06-15"
                  + "00000001500{00000001000{12345     GROUP1    "));
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** No account file at all; the three output files do not exist yet either. */
  @Test
  @DisplayName("A missing account file cancels the run: ERROR OPENING ACCTFILE, ABENDING PROGRAM, return code 231")
  void missingAccountFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    Absent.of(ACCTFILE),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(G1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(G1)
          .containsSubsequence("ERROR OPENING ACCTFILE", "ABENDING PROGRAM")
          .doesNotContain(END);
    });

    // A canceled run: compare the return code and standard output only. When the original ends
    // abnormally, the test environment's stand-in for the abend service also writes to the error
    // stream, which is not compared.
    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * Three accounts given in the order 10, 20, 30: account 20 is inactive with a 0.00 balance and a
   * 0.00 cycle debit, account 30 holds the largest balance a field can take and a cycle debit of 1.00.
   */
  @Test
  @DisplayName(
      "All three accounts, one of them inactive with a 0.00 balance, are written: 3 OUTFILE"
          + " records, not 2")
  void everyAccountIsWrittenWhateverItsStatusOrBalance(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct10 =
        accountRecord(
            10L, "Y", "5000.00", "150.00",
            limits("10000.00", "3000.00"),
            dates("2019-06-01", "2024-06-01", "2022-01-01"),
            cycleCredit("200.00"), zip("10001"), group("GRPA"));
    // Inactive, with nothing owed and no cycle debit.
    AccountLayout acct20 =
        accountRecord(
            20L, "N", "0.00", "0.00",
            limits("1000.00", "500.00"),
            dates("2022-12-01", "2027-12-01", "2025-01-01"),
            cycleCredit("0.00"), zip("90001"), group("GRPB"));
    // The largest amounts the balance, credit limit and cycle credit fields can take.
    AccountLayout acct30 =
        accountRecord(
            30L, "Y", "9999999999.99", "1.00",
            limits("9999999999.99", "5000000000.00"),
            dates("2000-01-01", "2030-12-31", "2025-12-31"),
            cycleCredit("9999999999.99"), zip("77001"), group("GRPC"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE, List.of(stored(acct10), stored(acct20), stored(acct30))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.accountCopies()).as(B1).hasSize(3);
      check.assertThat(run.balanceSlots()).as(B1).hasSize(3);
      check.assertThat(run.vbrcLengths()).as(B1 + "; " + E1).hasSize(6);
      check.assertThat(run.accountCopies())
          .as(B2 + "; " + C1)
          .extracting(AccountCopy::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.accountCopies())
          .as(C1)
          .extracting(AccountCopy::status)
          .containsExactly("Y", "N", "Y");
      check.assertThat(run.balanceSlots())
          .as(B2)
          .extracting(BalanceSlots::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.vbrcLengths()).as(E1).containsExactly(12, 39, 12, 39, 12, 39);
      check.assertThat(run.shortRecords())
          .as(E2)
          .extracting(ShortRecord::status)
          .containsExactly("Y", "N", "Y");
      check.assertThat(run.accountCopy(2).cycleDebit()).as(C3).isEqualByComparingTo("2525.00");
      check.assertThat(run.accountCopy(3).cycleDebit()).as(C4).isEqualByComparingTo("2525.00");
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One account, 00000000005, with a negative balance, credit limit, cycle credit and cycle debit, a
   * 0.00 cash credit limit and the reissue date 2026-01-01.
   */
  @Test
  @DisplayName(
      "An account with a balance of -500.75 is copied to OUTFILE as -500.75, its sign kept")
  void negativeAmountsAreCopiedWithTheirSigns(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct =
        accountRecord(
            5L, "Y", "-500.75", "-25.00",
            limits("-100.00", "0.00"),
            dates("2023-01-01", "2028-01-01", "2026-01-01"),
            cycleCredit("-50.00"), zip("33101"), group("GRPD"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      AccountCopy copy = run.accountCopy(1);
      check.assertThat(copy.balance()).as(C1).isEqualByComparingTo("-500.75");
      check.assertThat(copy.creditLimit()).as(C1).isEqualByComparingTo("-100.00");
      check.assertThat(copy.cashCreditLimit()).as(C1).isEqualByComparingTo("0.00");
      check.assertThat(copy.cycleCredit()).as(C1).isEqualByComparingTo("-50.00");
      check.assertThat(copy.openDate()).as(C1).isEqualTo("2023-01-01");
      check.assertThat(copy.expiryDate()).as(C1).isEqualTo("2028-01-01");
      check.assertThat(copy.groupId()).as(C1).isEqualTo("GRPD      ");
      check.assertThat(copy.cycleDebit()).as(C3).isNotEqualTo(new BigDecimal("2525.00"));
      BalanceSlots slots = run.balanceSlots(1);
      check.assertThat(List.of(slots.slot(1).balance(), slots.slot(2).balance()))
          .as(D1)
          .containsExactly(new BigDecimal("-500.75"), new BigDecimal("-500.75"));
      LongRecord longRecord = run.longRecord(1);
      check.assertThat(longRecord)
          .as(E2)
          .extracting(LongRecord::balance, LongRecord::creditLimit)
          .containsExactly(new BigDecimal("-500.75"), new BigDecimal("-100.00"));
      check.assertThat(longRecord.reissueYear()).as(E2).isEqualTo("2026");
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One account, 00000000100, whose reissue date is ten blanks. */
  @Test
  @DisplayName(
      "An account with a blank reissue date gets a year of 4 blanks in its long VBRCFILE record")
  void blankReissueDateGivesABlankYearInTheLongRecord(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct =
        accountRecord(
            100L, "Y", "1234.56", "25.00",
            dates("2020-03-15", "2025-03-14", "          "), // ten spaces: a blank reissue date
            cycleCredit("50.00"), zip("10001"), group("GRPE"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      LongRecord longRecord = run.longRecord(1);
      check.assertThat(longRecord.reissueYear()).as(E2).isEqualTo("    ");
      check.assertThat(longRecord.creditLimit()).as(E2).isEqualByComparingTo("5000.00");
      check.assertThat(longRecord)
          .as(E2)
          .extracting(LongRecord::accountId, LongRecord::balance)
          .containsExactly(100L, new BigDecimal("1234.56"));
      check.assertThat(run.accountCopy(1).reissueDate()).as(C2).isEqualTo("        ");
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One account, 00000000200, whose cycle debit field holds blanks instead of digits. */
  @Test
  @DisplayName(
      "A cycle debit of blanks is written to OUTFILE as 2525.00, as a zero debit is (as the"
          + " original behaves)")
  void blankCycleDebitIsWrittenAs2525LikeAZeroDebit(@TempDir Path tmp, TestInfo info) throws Exception {
    // A valid record whose cycle debit is then filled with blanks, so the field the program
    // compares to zero holds no digits. The 5.00 given here is what the blanks replace.
    AccountLayout acct =
        accountRecord(
            200L, "Y", "500.00", "5.00",
            limits("3000.00", "1000.00"),
            dates("2021-01-01", "2026-01-01", "2024-06-01"),
            cycleCredit("10.00"), zip("20001"), group("GRPF"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(storedWithBlankCycleDebit(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.accountCopy(1).cycleDebit()).as(C3).isEqualByComparingTo("2525.00");
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One inactive account, 00000000002, whose cycle debit is 0.00. */
  @Test
  @DisplayName("A cycle debit of 0.00 is written to OUTFILE as 2525.00 (as the original behaves)")
  void zeroCycleDebitIsWrittenAs2525(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct =
        accountRecord(
            2L, "N", "500.00", "0.00",
            limits("3000.00", "1500.00"),
            dates("2021-03-15", "2026-03-14", "2024-01-01"),
            cycleCredit("75.00"), zip("90210"), group("GROUP2"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.accountCopy(1).cycleDebit()).as(C3).isEqualByComparingTo("2525.00");
      check.assertThat(run.accountCopies()).as(B1).hasSize(1);
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** Three accounts given to the account file in the order 30, 10, 20. */
  @Test
  @DisplayName("Accounts given as 30, 10, 20 are written to all three files in the order 10, 20, 30")
  void accountsGivenOutOfOrderAreWrittenInAccountNumberOrder(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE,
                        List.of(
                            stored(accountRecord(30L, "Y", "300.00", "30.00")),
                            stored(accountRecord(10L, "Y", "100.00", "10.00")),
                            stored(accountRecord(20L, "Y", "200.00", "20.00")))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.accountCopies())
          .as(B2)
          .extracting(AccountCopy::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.balanceSlots())
          .as(B2)
          .extracting(BalanceSlots::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.shortRecords())
          .as(B2)
          .extracting(ShortRecord::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.longRecords())
          .as(B2)
          .extracting(LongRecord::accountId)
          .containsExactly(10L, 20L, 30L);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One account, 00000000070, whose reissue date is 2023/13/45: slashes, month 13 and day 45. */
  @Test
  @DisplayName("A reissue date of 2023/13/45, not a real date, is written to OUTFILE as 20231345")
  void reissueDateThatIsNotADateIsRearrangedByPosition(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct = accountRecord(70L, "Y", "700.00", "70.00", reissued("2023/13/45"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.accountCopy(1).reissueDate()).as(C2).isEqualTo("20231345");
      check.assertThat(run.longRecord(1).reissueYear()).as(E2).isEqualTo("2023");
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** Three accounts, 81, 82 and 83, with cycle debits of 0.00, 75.00 and 40.00 in that order. */
  @Test
  @DisplayName(
      "Debits of 75.00 and 40.00 after a zero debit are both written to OUTFILE as 2525.00 (as the"
          + " original behaves)")
  void nonZeroDebitsAfterAZeroDebitAreWrittenAs2525(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE,
                        List.of(
                            stored(accountRecord(81L, "Y", "810.00", "0.00")),
                            stored(accountRecord(82L, "Y", "820.00", "75.00")),
                            stored(accountRecord(83L, "Y", "830.00", "40.00")))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.accountCopy(2).cycleDebit()).as(C4).isEqualByComparingTo("2525.00");
      check.assertThat(run.accountCopy(3).cycleDebit()).as(C4).isEqualByComparingTo("2525.00");
      check.assertThat(run.accountCopy(1).cycleDebit()).as(C3).isEqualByComparingTo("2525.00");
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Two accounts: 51, with a balance of 777.77 and a cycle debit of 333.33, and 52, with a balance
   * of -12.34 and a cycle debit of 40.00.
   */
  @Test
  @DisplayName(
      "Both of two accounts get a first-slot debit of 1005.00 in ARRYFILE, whatever their own debit"
          + " (as the original behaves)")
  void balanceSlotsCarryTheSameAmountsWhateverTheAccount(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE,
                        List.of(
                            stored(accountRecord(51L, "Y", "777.77", "333.33")),
                            stored(accountRecord(52L, "Y", "-12.34", "40.00")))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.balanceSlots())
          .as(D2)
          .extracting(slots -> slots.slot(1).debit())
          .containsExactly(new BigDecimal("1005.00"), new BigDecimal("1005.00"));
      check.assertThat(run.balanceSlots())
          .as(D2)
          .extracting(slots -> slots.slot(2).debit())
          .containsExactly(new BigDecimal("1525.00"), new BigDecimal("1525.00"));
      check.assertThat(run.balanceSlots())
          .as(D2)
          .extracting(slots -> slots.slot(3).balance())
          .containsExactly(new BigDecimal("-1025.00"), new BigDecimal("-1025.00"));
      check.assertThat(run.balanceSlots())
          .as(D2)
          .extracting(slots -> slots.slot(3).debit())
          .containsExactly(new BigDecimal("-2500.00"), new BigDecimal("-2500.00"));
      check.assertThat(run.balanceSlots())
          .as(D1)
          .extracting(slots -> slots.slot(1).balance())
          .containsExactly(new BigDecimal("777.77"), new BigDecimal("-12.34"));
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Two accounts: 53, with a balance of 640.00, a cycle debit of 10.00 and every other amount set,
   * and 54, with a balance of -75.50, a cycle debit of 5.00 and every other amount set.
   */
  @Test
  @DisplayName(
      "Both of two accounts get 0.00 in the fourth and fifth ARRYFILE slots, whatever their own"
          + " amounts")
  void fourthAndFifthBalanceSlotsAreAlwaysZero(@TempDir Path tmp, TestInfo info) throws Exception {
    AccountLayout acct53 =
        accountRecord(
            53L, "Y", "640.00", "10.00", limits("900.00", "300.00"), cycleCredit("20.00"));
    AccountLayout acct54 =
        accountRecord(
            54L, "Y", "-75.50", "5.00", limits("400.00", "100.00"), cycleCredit("15.00"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(ACCTFILE, List.of(stored(acct53), stored(acct54))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      for (int position = 1; position <= 2; position++) {
        BalanceSlots slots = run.balanceSlots(position);
        check.assertThat(slots.slot(4).balance()).as(D3).isEqualByComparingTo("0.00");
        check.assertThat(slots.slot(4).debit()).as(D3).isEqualByComparingTo("0.00");
        check.assertThat(slots.slot(5).balance()).as(D3).isEqualByComparingTo("0.00");
        check.assertThat(slots.slot(5).debit()).as(D3).isEqualByComparingTo("0.00");
      }
      check.assertThat(run.balanceSlots())
          .as(D1)
          .extracting(BalanceSlots::accountId)
          .containsExactly(53L, 54L);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** Two active accounts, 41 and 42, with different balances. */
  @Test
  @DisplayName("Two accounts write 4 VBRCFILE records, of 12, 39, 12 and 39 bytes")
  void eachAccountWritesAShortThenALongVbrcfileRecord(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE,
                        List.of(
                            stored(accountRecord(41L, "Y", "410.00", "4.00")),
                            stored(accountRecord(42L, "Y", "420.00", "4.20")))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.vbrcLengths()).as(E1).containsExactly(12, 39, 12, 39);
      check.assertThat(run.shortRecords())
          .as(E1 + "; " + E2)
          .extracting(ShortRecord::accountId)
          .containsExactly(41L, 42L);
      check.assertThat(run.longRecords())
          .as(E1 + "; " + E2)
          .extracting(LongRecord::accountId)
          .containsExactly(41L, 42L);
      check.assertThat(run.longRecords())
          .as(E2)
          .extracting(LongRecord::balance)
          .containsExactly(new BigDecimal("410.00"), new BigDecimal("420.00"));
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Two accounts: 61, active with a balance of 1000.00 and a cycle debit of 100.00, and 62,
   * inactive with a balance of 250.00 and a cycle debit of 30.00; their other fields are the same.
   */
  @Test
  @DisplayName(
      "Two accounts print 30 lines between the start and end lines, each account's 15 lines"
          + " together")
  void eachAccountIsPrintedFieldByField(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        ACCTFILE,
                        List.of(
                            stored(accountRecord(61L, "Y", "1000.00", "100.00")),
                            stored(accountRecord(62L, "N", "250.00", "30.00")))),
                    Absent.of(OUTFILE),
                    Absent.of(ARRYFILE),
                    Absent.of(VBRCFILE)))
            .observe(ObservationRequest.records(OUTFILE))
            .observe(ObservationRequest.records(ARRYFILE))
            .observe(ObservationRequest.records(VBRCFILE))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(AccountCopyRun::of, (run, check) -> {
      check.assertThat(run.printedLines()).as(F1).hasSize(32);
      check.assertThat(run.printedLines().get(15))
          .as(F1)
          .startsWith(
              "00000000061Y00000010000{00000050000{00000020000{2020-01-012025-12-312023-06-15"
                  + "00000001500{00000001000{12345     GROUP1    ");
      check.assertThat(run.printedLines().get(16)).as(F1).isEqualTo("ACCT-ID                 :00000000062");
      check.assertThat(run.printedLines().get(30))
          .as(F1)
          .startsWith(
              "00000000062N00000002500{00000050000{00000020000{2020-01-012025-12-312023-06-15"
                  + "00000001500{00000000300{12345     GROUP1    ");
      check.assertThat(run.printedLines())
          .as(F1)
          .containsSubsequence(
              "ACCT-ID                 :00000000061",
              "ACCT-ACTIVE-STATUS      :Y",
              "ACCT-CURR-BAL           :00000010000{",
              "ACCT-CREDIT-LIMIT       :00000050000{",
              "ACCT-CASH-CREDIT-LIMIT  :00000020000{",
              "ACCT-OPEN-DATE          :2020-01-01",
              "ACCT-EXPIRAION-DATE     :2025-12-31",
              "ACCT-REISSUE-DATE       :2023-06-15",
              "ACCT-CURR-CYC-CREDIT    :00000001500{",
              "ACCT-CURR-CYC-DEBIT     :00000001000{",
              "ACCT-GROUP-ID           :GROUP1    ",
              "-------------------------------------------------",
              "VBRC-REC1:00000000061Y",
              "VBRC-REC2:0000000006100000010000{00000050000{2023",
              "ACCT-ID                 :00000000062",
              "ACCT-ACTIVE-STATUS      :N",
              "ACCT-CURR-BAL           :00000002500{",
              "ACCT-CREDIT-LIMIT       :00000050000{",
              "ACCT-CASH-CREDIT-LIMIT  :00000020000{",
              "ACCT-OPEN-DATE          :2020-01-01",
              "ACCT-EXPIRAION-DATE     :2025-12-31",
              "ACCT-REISSUE-DATE       :2023-06-15",
              "ACCT-CURR-CYC-CREDIT    :00000001500{",
              "ACCT-CURR-CYC-DEBIT     :00000000300{",
              "ACCT-GROUP-ID           :GROUP1    ",
              "-------------------------------------------------",
              "VBRC-REC1:00000000062N",
              "VBRC-REC2:0000000006200000002500{00000050000{2023");
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(OUTFILE, ComparisonPolicy.recordsChanged())
        .records(ARRYFILE, ComparisonPolicy.recordsChanged())
        .records(VBRCFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  // --- Builders for the cases above -------------------------------------------

  /**
   * An account with the given number, status, balance and cycle debit. Unless a change says
   * otherwise, its credit limit is 5000.00, its cash credit limit 2000.00, its cycle credit 150.00,
   * it was opened on 2020-01-01, expires on 2025-12-31, was reissued on 2023-06-15, and has the zip
   * code 12345 and the group GROUP1.
   */
  @SafeVarargs
  private static AccountLayout accountRecord(
      long id,
      String status,
      String balance,
      String cycleDebit,
      Consumer<AccountLayout>... changes) {
    AccountLayout acct = new AccountLayout();
    acct.accountNumber().set(BigInteger.valueOf(id));
    acct.activeStatus().set(status);
    acct.currentBalance().set(new BigDecimal(balance));
    acct.creditLimit().set(new BigDecimal("5000.00"));
    acct.cashCreditLimit().set(new BigDecimal("2000.00"));
    acct.openDate().set("2020-01-01");
    acct.expirationDate().set("2025-12-31");
    acct.reissueDate().set("2023-06-15");
    acct.cycleCredit().set(new BigDecimal("150.00"));
    acct.cycleDebit().set(new BigDecimal(cycleDebit));
    acct.zipCode().set("12345");
    acct.disclosureGroup().set("GROUP1");
    for (Consumer<AccountLayout> change : changes) {
      change.accept(acct);
    }
    return acct;
  }

  private static Consumer<AccountLayout> limits(String creditLimit, String cashCreditLimit) {
    return acct -> {
      acct.creditLimit().set(new BigDecimal(creditLimit));
      acct.cashCreditLimit().set(new BigDecimal(cashCreditLimit));
    };
  }

  private static Consumer<AccountLayout> dates(String opened, String expires, String reissued) {
    return acct -> {
      acct.openDate().set(opened);
      acct.expirationDate().set(expires);
      acct.reissueDate().set(reissued);
    };
  }

  private static Consumer<AccountLayout> reissued(String date) {
    return acct -> acct.reissueDate().set(date);
  }

  private static Consumer<AccountLayout> cycleCredit(String amount) {
    return acct -> acct.cycleCredit().set(new BigDecimal(amount));
  }

  private static Consumer<AccountLayout> zip(String code) {
    return acct -> acct.zipCode().set(code);
  }

  private static Consumer<AccountLayout> group(String id) {
    return acct -> acct.disclosureGroup().set(id);
  }

  /** The account as the account file holds it, keyed by its first 11 bytes, the account number. */
  private static RecordsChanged.Record stored(AccountLayout acct) {
    byte[] image = acct.getBytes();
    return new RecordsChanged.Record(java.util.Arrays.copyOfRange(image, 0, 11), image);
  }

  /**
   * The account as the account file holds it, with its cycle debit (12 bytes at offset 90) filled
   * with blanks (0x40, a blank in the mainframe's character set) instead of digits.
   */
  private static RecordsChanged.Record storedWithBlankCycleDebit(AccountLayout acct) {
    byte[] image = acct.getBytes();
    java.util.Arrays.fill(image, 90, 102, (byte) 0x40);
    return new RecordsChanged.Record(java.util.Arrays.copyOfRange(image, 0, 11), image);
  }
}
