package carddemo.crossreferencelisting;

import static carddemo.crossreferencelisting.Cbact03cRules.A1;
import static carddemo.crossreferencelisting.Cbact03cRules.B1;
import static carddemo.crossreferencelisting.Cbact03cRules.B2;
import static carddemo.crossreferencelisting.Cbact03cRules.B3;
import static carddemo.crossreferencelisting.Cbact03cRules.C1;
import static carddemo.crossreferencelisting.CrossReferenceListing.END;
import static carddemo.crossreferencelisting.CrossReferenceListing.START;

import carddemo.programs.BothRuns;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleMask;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import carddemo.records.CardCrossReferenceLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs each case of CBACT03C (READXREF job, STEP05) on the original COBOL program, compiled and
 * run off the mainframe, and on the Java, states what each run prints, and compares the two runs
 * byte for byte.
 */
@Tag("mobuild")
class CBACT03CVerifyTest {

  static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);

  private static final VsamClusterDefinition XREFFILE_CLUSTER =
      VsamClusterDefinition.builder("XREFIDX")
          .primaryKey("pk", 0, 16)
          .build();

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(XREFFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", XREFFILE_CLUSTER))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBACT03C", CrossReferenceFileListing::new, plan, tmp, info);
  }

  // --- Cross-reference records ------------------------------------------------

  /** A record linking a card to its customer and account, as the file holds it under the card. */
  private static RecordsChanged.Record record(String card, long customer, long account) {
    return record(card, customer, account, image -> {});
  }

  /** The same record, with its stored bytes changed before it goes into the file. */
  private static RecordsChanged.Record record(
      String card, long customer, long account, Consumer<byte[]> change) {
    CardCrossReferenceLayout rec = new CardCrossReferenceLayout();
    rec.cardNumber().set(card);
    rec.customerNumber().set(BigInteger.valueOf(customer));
    rec.accountNumber().set(BigInteger.valueOf(account));
    byte[] image = rec.getBytes();
    change.accept(image);
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image);
  }

  /** The cross-reference file is there but holds no records. */
  @Test
  @DisplayName(
      "An empty cross-reference file prints only the start and end lines, 2 lines in all, and"
          + " returns 0")
  void emptyFilePrintsOnlyTheStartAndEndLines(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).containsExactly(START, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One record: card 1234567890123456, customer 123456789, account 12345678901. */
  @Test
  @DisplayName("One record, card 1234567890123456, is printed on 2 lines in a row (as the original behaves)")
  void oneRecordIsPrintedTwice(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("1234567890123456", 123456789L, 12345678901L)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      String line = "1234567890123456" + "123456789" + "12345678901" + "              ";
      check.assertThat(run.printedLines()).as(B2 + "; " + B1).containsExactly(START, line, line, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** The cross-reference file does not exist when the run starts. */
  @Test
  @DisplayName(
      "A missing cross-reference file prints ERROR OPENING XREFFILE then ABENDING PROGRAM and returns code 231")
  void missingFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(Absent.of(XREFFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(C1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(C1)
          .containsSubsequence(START, "ERROR OPENING XREFFILE", "ABENDING PROGRAM")
          .doesNotContain(END);
    });

    // A canceled run: the return codes and the printed output are compared, no file. The line
    // the original's stand-in for the abend service prints (CEE3ABD) is left out.
    runs.outputsMatch(same -> same
        .exitCodes()
        .console(ConsoleBytes.masking(ConsoleMask.of("CEE3ABD[^\n]*\n?"))));
  }

  /**
   * Two records: card AAAA000000000000 with customer 100000001 and account 10000000001, and card
   * 1234000000000000 with customer 200000002 and account 20000000002.
   */
  @Test
  @DisplayName(
      "Card numbers AAAA000000000000 and 1234000000000000, one starting with letters, are each"
          + " printed as stored")
  void cardNumbersStartingWithLettersOrDigitsArePrintedAsStored(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("AAAA000000000000", 100000001L, 10000000001L),
                    record("1234000000000000", 200000002L, 20000000002L)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      // Which of the two comes first is a matter of byte order, not a rule: either order passes.
      check.assertThat(run.printedLines())
          .as(B1)
          .contains(
              "AAAA000000000000" + "100000001" + "10000000001" + "              ",
              "1234000000000000" + "200000002" + "20000000002" + "              ");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One record whose card number, customer id and account id are all zeros. */
  @Test
  @DisplayName(
      "A record with customer id 000000000 and account id 00000000000 is printed with every"
          + " leading zero kept")
  void zeroIdsArePrintedWithTheirLeadingZeros(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("0000000000000000", 0, 0)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      String line = "0000000000000000" + "000000000" + "00000000000" + "              ";
      check.assertThat(run.printedLines()).as(B1 + "; " + B2).containsExactly(START, line, line, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One record whose card number, customer id and account id are all nines. */
  @Test
  @DisplayName(
      "A record with customer id 999999999 and account id 99999999999 is printed with every digit"
          + " kept")
  void largestIdsArePrintedWithEveryDigit(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("9999999999999999", 999999999L, 99999999999L)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      String line = "9999999999999999" + "999999999" + "99999999999" + "              ";
      check.assertThat(run.printedLines()).as(B1 + "; " + B2).containsExactly(START, line, line, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Five records, cards 1000000000000001 to 5000000000000005, loaded in card-number order, each
   * with its own customer and account id.
   */
  @Test
  @DisplayName(
      "All five records, cards 1000000000000001 to 5000000000000005, are printed first to last on 10 record lines")
  void fiveRecordsArePrintedFirstToLast(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("1000000000000001", 100000001L, 10000000001L),
                    record("2000000000000002", 200000002L, 20000000002L),
                    record("3000000000000003", 300000003L, 30000000003L),
                    record("4000000000000004", 400000004L, 40000000004L),
                    record("5000000000000005", 500000005L, 50000000005L)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      String first = "1000000000000001" + "100000001" + "10000000001" + "              ";
      String second = "2000000000000002" + "200000002" + "20000000002" + "              ";
      String third = "3000000000000003" + "300000003" + "30000000003" + "              ";
      String fourth = "4000000000000004" + "400000004" + "40000000004" + "              ";
      String fifth = "5000000000000005" + "500000005" + "50000000005" + "              ";
      check.assertThat(run.printedLines())
          .as(B3 + "; " + B2)
          .containsExactly(
              START, first, first, second, second, third, third, fourth, fourth, fifth, fifth, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * One record for card 7000000000000001 and account 00000000001 whose customer id, bytes 16 to 24
   * of the record, is overwritten with blanks.
   */
  @Test
  @DisplayName(
      "A customer id stored as 9 blanks, on card 7000000000000001, is printed as 9 blanks, not as"
          + " zeros")
  void blankCustomerIdIsPrintedAsBlanks(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    // The customer id, bytes 16 to 24, is overwritten with blanks (0x40 in the
                    // file's character set).
                    record("7000000000000001", 0, 1,
                        image -> Arrays.fill(image, 16, 25, (byte) 0x40))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      String line = "7000000000000001" + "         " + "00000000001" + "              ";
      check.assertThat(run.printedLines()).as(B1 + "; " + B2).containsExactly(START, line, line, END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * One record for card 7000000000000002 and customer 000000001 whose account id, bytes 25 to 35
   * of the record, is overwritten with zero bytes.
   */
  @Test
  @DisplayName(
      "A record for card 7000000000000002 whose account id is 11 zero bytes is listed and the run"
          + " returns 0")
  void recordWhoseAccountIdIsZeroBytes(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    // The account id, bytes 25 to 35, is overwritten with zero bytes.
                    record("7000000000000002", 1, 0,
                        image -> Arrays.fill(image, 25, 36, (byte) 0x00))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Two records: card aaaa000000000000 with customer 100000001 and account 10000000001, and card
   * AAAA000000000000 with customer 200000002 and account 20000000002.
   */
  @Test
  @DisplayName(
      "Card numbers aaaa000000000000 and AAAA000000000000, lower and upper case, are each printed"
          + " as stored")
  void lowerAndUpperCaseCardNumbersArePrintedAsStored(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(XREFFILE, List.of(
                    record("aaaa000000000000", 100000001L, 10000000001L),
                    record("AAAA000000000000", 200000002L, 20000000002L)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CrossReferenceListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
      // Which of the two comes first is a matter of byte order, not a rule: either order passes.
      check.assertThat(run.printedLines())
          .as(B1)
          .contains(
              "aaaa000000000000" + "100000001" + "10000000001" + "              ",
              "AAAA000000000000" + "200000002" + "20000000002" + "              ");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }
}
