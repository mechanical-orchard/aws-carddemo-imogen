package carddemo.transactionreport;

import static carddemo.transactionreport.Cbtrn03cRules.A1;
import static carddemo.transactionreport.Cbtrn03cRules.A2;
import static carddemo.transactionreport.Cbtrn03cRules.B1;
import static carddemo.transactionreport.Cbtrn03cRules.B2;
import static carddemo.transactionreport.Cbtrn03cRules.B3;
import static carddemo.transactionreport.Cbtrn03cRules.C1;
import static carddemo.transactionreport.Cbtrn03cRules.C2;
import static carddemo.transactionreport.Cbtrn03cRules.C3;
import static carddemo.transactionreport.Cbtrn03cRules.C4;
import static carddemo.transactionreport.Cbtrn03cRules.C5;
import static carddemo.transactionreport.Cbtrn03cRules.C6;
import static carddemo.transactionreport.Cbtrn03cRules.D1;
import static carddemo.transactionreport.Cbtrn03cRules.D2;
import static carddemo.transactionreport.Cbtrn03cRules.D3;
import static carddemo.transactionreport.Cbtrn03cRules.D4;
import static carddemo.transactionreport.Cbtrn03cRules.D5;
import static carddemo.transactionreport.Cbtrn03cRules.D6;
import static carddemo.transactionreport.Cbtrn03cRules.D7;
import static carddemo.transactionreport.Cbtrn03cRules.E1;
import static carddemo.transactionreport.Cbtrn03cRules.E2;
import static carddemo.transactionreport.Cbtrn03cRules.E3;
import static carddemo.transactionreport.Cbtrn03cRules.E4;
import static carddemo.transactionreport.Cbtrn03cRules.E5;
import static carddemo.transactionreport.Cbtrn03cRules.F1;
import static carddemo.transactionreport.Cbtrn03cRules.F2;
import static carddemo.transactionreport.TransactionReportRun.ABENDING;
import static carddemo.transactionreport.TransactionReportRun.COLUMN_HEADINGS;
import static carddemo.transactionreport.TransactionReportRun.DASHES;
import static carddemo.transactionreport.TransactionReportRun.END;
import static carddemo.transactionreport.TransactionReportRun.START;

import carddemo.programs.BothRuns;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.TransactionLayout;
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
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Compares the original CBTRN03C (the transaction report of job TRANREPT) with the Java on the
 * same inputs: each case states what both runs show, then checks that their outputs match byte for
 * byte.
 */
@Tag("mobuild")
class CBTRN03CVerifyTest {

  // --- Dataset NameRefs -------------------------------------------------------

  static final NameRef<FlatFile> TRANFILE = NameRef.of("TRANFILE", FlatFile.class);
  static final NameRef<VsamFile> CARDXREF = NameRef.of("CARDXREF", VsamFile.class);
  static final NameRef<VsamFile> TRANTYPE = NameRef.of("TRANTYPE", VsamFile.class);
  static final NameRef<VsamFile> TRANCATG = NameRef.of("TRANCATG", VsamFile.class);
  static final NameRef<FlatFile> DATEPARM = NameRef.of("DATEPARM", FlatFile.class);
  static final NameRef<FlatFile> TRANREPT = NameRef.of("TRANREPT", FlatFile.class);

  // --- VSAM cluster definitions -----------------------------------------------

  // CARDXREF: key = the card number (16 characters) at offset 0; record 50 bytes.
  private static final VsamClusterDefinition CARDXREF_CLUSTER =
      VsamClusterDefinition.builder("CARDXREFIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // TRANTYPE: key = the type code (2 characters) at offset 0; record 60 bytes.
  private static final VsamClusterDefinition TRANTYPE_CLUSTER =
      VsamClusterDefinition.builder("TRANTYPEIDX")
          .primaryKey("pk", 0, 2)
          .build();

  // TRANCATG: key = the type code (2 characters) followed by the 4-digit category code, stored
  //           as characters, so 6 bytes at offset 0; record 60 bytes.
  private static final VsamClusterDefinition TRANCATG_CLUSTER =
      VsamClusterDefinition.builder("TRANCATGIDX")
          .primaryKey("pk", 0, 6)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(TRANFILE, Disposition.INPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.DALY(0)", Codecs.fixed(350)))
        .bind(CARDXREF, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", CARDXREF_CLUSTER))
        .bind(TRANTYPE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANTYPE.VSAM.KSDS", TRANTYPE_CLUSTER))
        .bind(TRANCATG, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANCATG.VSAM.KSDS", TRANCATG_CLUSTER))
        .bind(DATEPARM, Disposition.INPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.DATEPARM", Codecs.fixed(80)))
        .bind(TRANREPT, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.TRANREPT(+1)", Codecs.fixed(133)))
        .build();
  }

  // --- Helpers ----------------------------------------------------------------

  /** A record of a keyed file, under the key found at the given place in it. */
  private static RecordsChanged.Record keyed(byte[] image, int keyOffset, int keyLength) {
    return new RecordsChanged.Record(
        Arrays.copyOfRange(image, keyOffset, keyOffset + keyLength), image);
  }

  /**
   * Build an 80-byte DATEPARM record from the given start and end dates (YYYY-MM-DD).
   * DateParameterLayout is 21 bytes; the remaining 59 bytes are null-padded (unused by program).
   */
  private static byte[] dateparmRecord(String startDate, String endDate) {
    DateParameterLayout dp = new DateParameterLayout();
    dp.startDate().set(startDate);
    dp.endDate().set(endDate);
    return Arrays.copyOf(dp.getBytes(), 80);
  }

  /** A purchase (type PS, category 1) on 2022-03-15, inside the usual date range. */
  private static byte[] transaction(String id, String card, String amount) {
    return transaction(id, card, amount, TS_IN_RANGE);
  }

  /** A purchase (type PS, category 1) made and processed at the given time. */
  private static byte[] transaction(String id, String card, String amount, String time) {
    TransactionLayout t = new TransactionLayout();
    t.id().set(id);
    t.typeCode().set(TYPE_PS);
    t.categoryCode().set(BigInteger.valueOf(CAT_1));
    t.source().set("ONLINE    ");
    t.description().set("TEST TRANSACTION");
    t.amount().set(new BigDecimal(amount));
    t.merchantId().set(BigInteger.valueOf(100000001L));
    t.merchantName().set("TEST MERCHANT");
    t.merchantCity().set("NEW YORK");
    t.merchantZip().set("10001     ");
    t.cardNumber().set(card);
    t.originTimestamp().set(time);
    t.processingTimestamp().set(time);
    return t.getBytes();
  }

  /** The cross-reference record of a card whose customer id is the same as its account id. */
  private static RecordsChanged.Record cardOnAccount(String card, long account) {
    return cardOnAccount(card, account, account);
  }

  /** The cross-reference record linking a card to its customer and account. */
  private static RecordsChanged.Record cardOnAccount(String card, long customer, long account) {
    CardCrossReferenceLayout x = new CardCrossReferenceLayout();
    x.cardNumber().set(card);
    x.customerNumber().set(BigInteger.valueOf(customer));
    x.accountNumber().set(BigInteger.valueOf(account));
    return keyed(x.getBytes(), 0, 16);
  }

  /** Transaction type PS, described as PURCHASE. */
  private static RecordsChanged.Record purchaseType() {
    return transactionType(TYPE_PS, "PURCHASE");
  }

  private static RecordsChanged.Record transactionType(String type, String description) {
    TransactionTypeLayout t = new TransactionTypeLayout();
    t.typeCode().set(type);
    t.description().set(description);
    return keyed(t.getBytes(), 0, 2);
  }

  /** Category 1 of type PS, described as MERCHANDISE PURCHASE. */
  private static RecordsChanged.Record merchandiseCategory() {
    return category(TYPE_PS, CAT_1, "MERCHANDISE PURCHASE");
  }

  private static RecordsChanged.Record category(String type, int category, String description) {
    TransactionCategoryLayout t = new TransactionCategoryLayout();
    t.key().typeCode().set(type);
    t.key().categoryCode().set(BigInteger.valueOf(category));
    t.description().set(description);
    return keyed(t.getBytes(), 0, 6);
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBTRN03C", TransactionReporting::new, plan, tmp, info);
  }

  // --- Shared test data -------------------------------------------------------

  private static final String CARD_A = "4000001234560001";
  private static final String CARD_B = "4000009876540002";
  private static final String TYPE_PS = "PS";
  private static final int    CAT_1   = 1;
  private static final String TS_IN_RANGE  = "2022-03-15 10:00:00.000000";
  private static final String DATE_START   = "2022-01-01";
  private static final String DATE_END     = "2022-07-06";

  // --- An empty report -------------------------------------------------------

  /**
   * An empty transaction file, empty card, type and category files, and a date parameter of
   * 2022-01-01 to 2022-07-06.
   */
  @Test
  @DisplayName(
      "No transactions from 2022-01-01 to 2022-07-06 give a report of 0 lines, without headers"
          + " (as the original behaves)")
  void noTransactionsGiveAnEmptyReport(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    RecordsContent.of(CARDXREF, List.of()),
                    RecordsContent.of(TRANTYPE, List.of()),
                    RecordsContent.of(TRANCATG, List.of()),
                    RecordsContent.inOrder(DATEPARM, List.of(
                        dateparmRecord("2022-01-01", "2022-07-06"))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.reportLines()).as(B3).isEmpty();
      check.assertThat(run.printedLines())
          .as(A1 + "; " + F1)
          .containsExactly(START, "Reporting from 2022-01-01 to 2022-07-06", END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  // --- Totals, and keys the lookup files do not hold -------------------------

  /**
   * One $100.00 purchase on 2022-03-15 by one card, reported for 2022-01-01 to 2022-07-06, with
   * the card, its transaction type and its category all on file.
   */
  @Test
  @DisplayName("One $100.00 transaction gives a page total and a grand total of +200.00 (as the original behaves)")
  void oneTransactionIsCountedTwiceInTheTotals(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.pageTotals()).as(C4).containsExactly("+200.00");
      check.assertThat(run.grandTotals()).as(C4).containsExactly("+200.00");
      check.assertThat(run.outline())
          .as(D7 + "; " + C5)
          .containsExactly(
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000001",
              "Page Total +200.00", "dashes", "Grand Total +200.00");
      check.assertThat(run.reportLines())
          .as(D1)
          .startsWith(
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "",
              COLUMN_HEADINGS,
              DASHES);
      check.assertThat(run.transactionLine(1))
          .as(D2)
          .isEqualTo("TRAN000000000001 00100000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
              + "          ONLINE                 100.00");
      check.assertThat(run.printedOutline())
          .as(F2)
          .containsExactly(
              START,
              "Reporting from 2022-01-01 to 2022-07-06",
              "record TRAN000000000001",
              "TRAN-AMT",
              "WS-PAGE-TOTAL",
              END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $100.00 purchase by card 4000001234560001, then a $200.00 purchase by card
   * 4000009876540002 of account 00100000002, both on 2022-03-15 and with every file they need.
   */
  @Test
  @DisplayName(
      "Of two cards, $100.00 then $200.00, only the first gets an Account Total line: +100.00 (as"
          + " the original behaves)")
  void onlyTheFirstOfTwoCardsGetsAnAccountTotal(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"),
                        transaction("TRAN000000000002", CARD_B, "200.00"))),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 100000001L),
                        cardOnAccount(CARD_B, 100000002L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.outline())
          .as(C5 + "; " + D7)
          .containsExactly(
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000001",
              "Account Total +100.00", "dashes",
              "TRAN000000000002",
              "Page Total +500.00", "dashes", "Grand Total +500.00");
      check.assertThat(run.accountTotals()).as(C3).containsExactly("+100.00");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("+500.00");
      check.assertThat(run.transactionLine(2))
          .as(D2)
          .isEqualTo("TRAN000000000002 00100000002 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
              + "          ONLINE                 200.00");
      check.assertThat(run.printedOutline())
          .as(F2)
          .containsExactly(
              START,
              "Reporting from 2022-01-01 to 2022-07-06",
              "record TRAN000000000001",
              "record TRAN000000000002",
              "TRAN-AMT",
              "WS-PAGE-TOTAL",
              END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * Seventeen $100.00 purchases by one card, all in the date range. The four header lines and the
   * first sixteen transaction lines make twenty report lines, so the seventeenth starts a page.
   */
  @Test
  @DisplayName("17 transactions of $100.00 over two pages give a grand total of +1,800.00, the sum of the page totals")
  void grandTotalAddsThePageTotalsOfTwoPages(@TempDir Path tmp, TestInfo info) throws Exception {
    List<byte[]> tranRecs = new ArrayList<>();
    for (int i = 1; i <= 17; i++) {
      tranRecs.add(transaction(String.format("TRAN%012d", i), CARD_A, "100.00"));
    }

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, tranRecs),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.grandTotals()).as(C2).containsExactly("+1,800.00");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("+1,600.00", "+200.00");
      check.assertThat(run.outline())
          .as(D5)
          .hasSize(30)
          .containsSequence(
              "TRAN000000000016",
              "Page Total +1,600.00", "dashes",
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000017");
      check.assertThat(run.reportLines())
          .as(D1)
          .containsSubsequence(
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "", COLUMN_HEADINGS, DASHES,
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "", COLUMN_HEADINGS, DASHES);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * One purchase by card 4000001234560001 while the card cross-reference file is empty. The run
   * is canceled, so only the return code and the printed lines are compared.
   */
  @Test
  @DisplayName("A transaction for card 4000001234560001, which the card cross-reference file does not hold, cancels the run")
  void unknownCardNumberCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of()),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E1)
          .contains("INVALID CARD NUMBER : 4000001234560001");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * One $100.00 purchase of type PS while the transaction type file is empty; the card and the
   * category are on file. The run is canceled, so only the return code and the printed lines are
   * compared.
   */
  @Test
  @DisplayName(
      "A $100.00 transaction of type PS, which the transaction type file does not hold, cancels"
          + " the run")
  void unknownTransactionTypeCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of()),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E2)
          .contains("INVALID TRANSACTION TYPE : PS");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * One $100.00 purchase of type PS, category 0001, while the transaction category file is empty;
   * the card and the type are on file. The run is canceled, so only the return code and the
   * printed lines are compared.
   */
  @Test
  @DisplayName(
      "A transaction of type PS, category 0001, which the category file does not hold, cancels"
          + " the run")
  void unknownTransactionCategoryCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of()),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E3)
          .contains("INVALID TRAN CATG KEY : PS0001");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  // --- The end of the date range, and a negative amount ----------------------

  private static final String TS_AT_END    = "2022-07-06 23:59:59.000000";
  private static final String TS_AFTER_END = "2022-07-07 00:00:00.000000";

  /**
   * One $75.00 purchase processed at 2022-07-06 23:59:59, the last second of the end date of a
   * 2022-01-01 to 2022-07-06 report, with the card, its type and its category on file.
   */
  @Test
  @DisplayName("A $75.00 transaction at 23:59:59 on the end date 2022-07-06 is reported")
  void transactionLateOnTheEndDateIsReported(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "75.00", TS_AT_END))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactionLines())
          .as(B1)
          .containsExactly(
              "TRAN000000000001 00100000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  75.00");
      check.assertThat(run.pageTotals()).as(C4).containsExactly("+150.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * One $75.00 purchase processed at 2022-07-07 00:00:00, the day after the end date of a
   * 2022-01-01 to 2022-07-06 report, with the card, its type and its category on file.
   */
  @Test
  @DisplayName(
      "A $75.00 transaction dated 2022-07-07, the day after the end date 2022-07-06, is left out"
          + " of the report")
  void transactionTheDayAfterTheEndDateIsLeftOut(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "75.00", TS_AFTER_END))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.reportLines()).as(B1).isEmpty();
      check.assertThat(run.printedLines())
          .as(B2)
          .containsExactly(START, "Reporting from 2022-01-01 to 2022-07-06", END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * One -$50.00 transaction on 2022-03-15, a credit, by one card, with the card, its type and its
   * category on file.
   */
  @Test
  @DisplayName(
      "A -$50.00 transaction gives a page total of -100.00: amounts are added with their sign")
  void negativeAmountLowersThePageTotal(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "-50.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("-100.00");
      check.assertThat(run.grandTotals()).as(C2).containsExactly("-100.00");
      check.assertThat(run.amountsAsPrinted())
          .as(D3)
          .containsExactly("-         50.00", "-        100.00", "-        100.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  // --- Missing files, and a zero amount --------------------------------------

  /**
   * The card cross-reference file is missing; the other input files are present and empty, and the
   * dates are 2022-01-01 to 2022-07-06. Only the return code and the printed lines are compared.
   */
  @Test
  @DisplayName(
      "A missing card cross-reference file cancels the run with 'ERROR OPENING CROSS REF FILE'")
  void missingCrossReferenceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    Absent.of(CARDXREF),
                    RecordsContent.of(TRANTYPE, List.of()),
                    RecordsContent.of(TRANCATG, List.of()),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E4)
          .contains("ERROR OPENING CROSS REF FILE")
          .doesNotContain("Reporting from 2022-01-01 to 2022-07-06");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The transaction type file is missing; the other input files are present and empty, and the
   * dates are 2022-01-01 to 2022-07-06. Only the return code and the printed lines are compared.
   */
  @Test
  @DisplayName(
      "A missing transaction type file cancels the run with 'ERROR OPENING TRANSACTION TYPE FILE'")
  void missingTransactionTypeFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    RecordsContent.of(CARDXREF, List.of()),
                    Absent.of(TRANTYPE),
                    RecordsContent.of(TRANCATG, List.of()),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E4)
          .contains("ERROR OPENING TRANSACTION TYPE FILE")
          .doesNotContain("Reporting from 2022-01-01 to 2022-07-06");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The transaction category file is missing; the other input files are present and empty, and the
   * dates are 2022-01-01 to 2022-07-06. Only the return code and the printed lines are compared.
   */
  @Test
  @DisplayName(
      "A missing transaction category file cancels the run: it ends with 'ABENDING PROGRAM' and"
          + " no end line")
  void missingCategoryFileCancelsTheRunWithoutItsEndLine(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    RecordsContent.of(CARDXREF, List.of()),
                    RecordsContent.of(TRANTYPE, List.of()),
                    Absent.of(TRANCATG),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
      check.assertThat(run.printedLines())
          .as(E4)
          .contains("ERROR OPENING TRANSACTION CATG FILE")
          .doesNotContain("Reporting from 2022-01-01 to 2022-07-06");
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The date parameter file is missing; the other input files are present and empty. Only the
   * return code and the printed lines are compared.
   */
  @Test
  @DisplayName("A missing date parameter file cancels the run with 'ERROR OPENING DATE PARM FILE'")
  void missingDateParameterFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    RecordsContent.of(CARDXREF, List.of()),
                    RecordsContent.of(TRANTYPE, List.of()),
                    RecordsContent.of(TRANCATG, List.of()),
                    Absent.of(DATEPARM),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E4)
          .contains("ERROR OPENING DATE PARM FILE")
          .doesNotContain("Reporting from 2022-01-01 to 2022-07-06");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * One $0.00 purchase on 2022-03-15 by one card, reported for 2022-01-01 to 2022-07-06, with the
   * card, its transaction type and its category all on file. The case was found by the concolic
   * testing engine.
   */
  @Test
  @DisplayName(
      "A $0.00 transaction prints a blank amount, and blank page and grand totals (as the"
          + " original behaves)")
  void zeroAmountIsPrintedBlank(@TempDir Path tmp, TestInfo info) throws Exception {
    List<byte[]> transactions = List.of(transaction("TRAN000000000001", CARD_A, "0.00"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, transactions),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactionLine(1))
          .as(D4)
          .isEqualTo("TRAN000000000001 00100000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
              + "          ONLINE");
      check.assertThat(run.pageTotals()).as(D4).containsExactly("");
      check.assertThat(run.grandTotals()).as(D4).containsExactly("");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  // --- The start of the date range, and an empty date parameter file ---------

  private static final String TS_BEFORE_START  = "2021-12-31 00:00:00.000000";
  private static final String TS_AT_START      = "2022-01-01 00:00:00.000000";

  /**
   * One $100.00 purchase processed at 2021-12-31 00:00:00, the day before the start date of a
   * 2022-01-01 to 2022-07-06 report, with the card, its type and its category on file.
   */
  @Test
  @DisplayName(
      "A $100.00 transaction dated 2021-12-31, the day before the start date 2022-01-01, is left"
          + " out of the report")
  void transactionTheDayBeforeTheStartDateIsLeftOut(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00", TS_BEFORE_START))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.reportLines()).as(B1 + "; " + B2).isEmpty();
      check.assertThat(run.printedLines())
          .as(B2)
          .containsExactly(START, "Reporting from 2022-01-01 to 2022-07-06", END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * One $50.00 purchase processed at 2022-01-01 00:00:00, the first second of the start date of a
   * 2022-01-01 to 2022-07-06 report, with the card, its type and its category on file.
   */
  @Test
  @DisplayName("A $50.00 transaction at 00:00 on the start date 2022-01-01 is reported")
  void transactionAtMidnightOnTheStartDateIsReported(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "50.00", TS_AT_START))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactionLines())
          .as(B1)
          .containsExactly(
              "TRAN000000000001 00100000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  50.00");
      check.assertThat(run.pageTotals()).as(C4).containsExactly("+100.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A date parameter file with no records, and empty transaction, card, type and category files.
   */
  @Test
  @DisplayName(
      "An empty date parameter file ends the run with return code 0 and a report of 0 lines (as"
          + " the original behaves)")
  void emptyDateParameterFileEndsTheRunNormally(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of()),
                    RecordsContent.of(CARDXREF, List.of()),
                    RecordsContent.of(TRANTYPE, List.of()),
                    RecordsContent.of(TRANCATG, List.of()),
                    RecordsContent.inOrder(DATEPARM, List.of()),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A2).isZero();
      check.assertThat(run.printedLines()).as(A2).containsExactly(START, END);
      check.assertThat(run.reportLines()).as(A2).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  // --- More report cases ------------------------------------------------------

  private static final String CARD_C = "4000005555550003";

  /**
   * Seventeen $10.00 purchases by card 4000001234560001, then one $20.00 by card 4000009876540002,
   * then one $5.00 by card 4000005555550003, all on 2022-03-15 and with every file they need.
   */
  @Test
  @DisplayName(
      "Card A's 17 transactions of $10.00 run across a page break and get an Account Total of"
          + " +170.00")
  void accountTotalRunsOnAcrossAPageBreak(@TempDir Path tmp, TestInfo info) throws Exception {
    List<byte[]> tranRecs = new ArrayList<>();
    for (int i = 1; i <= 17; i++) {
      tranRecs.add(transaction(String.format("TRAN%012d", i), CARD_A, "10.00"));
    }
    tranRecs.add(transaction("TRAN000000000018", CARD_B, "20.00"));
    tranRecs.add(transaction("TRAN000000000019", CARD_C, "5.00"));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, tranRecs),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 100000001L),
                        cardOnAccount(CARD_B, 100000002L),
                        cardOnAccount(CARD_C, 100000003L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.accountTotals()).as(C3).containsExactly("+170.00", "+20.00");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("+160.00", "+40.00");
      check.assertThat(run.grandTotals()).as(C2).containsExactly("+200.00");
      check.assertThat(run.outline())
          .as(D7 + "; " + C3)
          .containsSequence(
              "TRAN000000000016",
              "Page Total +160.00", "dashes",
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000017",
              "Account Total +170.00", "dashes",
              "TRAN000000000018",
              "Account Total +20.00", "dashes",
              "TRAN000000000019",
              "Page Total +40.00", "dashes", "Grand Total +200.00")
          .endsWith("Grand Total +200.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $10.00 purchase by card 4000001234560001 and a $20.00 purchase by card 4000009876540002,
   * both cards of account 00000000001, then a $5.00 purchase by card 4000005555550003 of account
   * 00000000002, all on 2022-03-15 and with every file they need.
   */
  @Test
  @DisplayName(
      "Cards of one account, $10.00 and $20.00, get two Account Totals, not one of +30.00 (as the"
          + " original behaves)")
  void twoCardsOfOneAccountGetTwoAccountTotals(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "10.00"),
                        transaction("TRAN000000000002", CARD_B, "20.00"),
                        transaction("TRAN000000000003", CARD_C, "5.00"))),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 1L),
                        cardOnAccount(CARD_B, 1L),
                        cardOnAccount(CARD_C, 2L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.accountTotals()).as(C6 + "; " + C3).containsExactly("+10.00", "+20.00");
      check.assertThat(run.transactionLines())
          .as(D2)
          .containsExactly(
              "TRAN000000000001 00000000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  10.00",
              "TRAN000000000002 00000000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  20.00",
              "TRAN000000000003 00000000002 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                   5.00");
      check.assertThat(run.outline())
          .as(D7)
          .containsExactly(
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000001",
              "Account Total +10.00", "dashes",
              "TRAN000000000002",
              "Account Total +20.00", "dashes",
              "TRAN000000000003",
              "Page Total +40.00", "dashes", "Grand Total +40.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * Thirty-two $100.00 purchases by one card, all on 2022-03-15, with the card, its type and its
   * category on file.
   */
  @Test
  @DisplayName(
      "32 transactions of $100.00 get a page total before the 17th and before the 31st: +1,600.00"
          + " and +1,400.00")
  void pageBreaksComeBeforeThe17thAndThe31stTransaction(@TempDir Path tmp, TestInfo info)
      throws Exception {
    List<byte[]> tranRecs = new ArrayList<>();
    for (int i = 1; i <= 32; i++) {
      tranRecs.add(transaction(String.format("TRAN%012d", i), CARD_A, "100.00"));
    }

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, tranRecs),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.outline())
          .as(D5)
          .hasSize(51)
          .containsSequence(
              "TRAN000000000016",
              "Page Total +1,600.00", "dashes",
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000017")
          .containsSequence(
              "TRAN000000000030",
              "Page Total +1,400.00", "dashes",
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000031");
      check.assertThat(run.pageTotals())
          .as(C1 + "; " + C4)
          .containsExactly("+1,600.00", "+1,400.00", "+300.00");
      check.assertThat(run.grandTotals()).as(C2).containsExactly("+3,300.00");
      check.assertThat(run.reportLines())
          .as(D1)
          .containsSubsequence(
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "", COLUMN_HEADINGS, DASHES,
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "", COLUMN_HEADINGS, DASHES,
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-01-01 to 2022-07-06",
              "", COLUMN_HEADINGS, DASHES);
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * Fifteen $10.00 purchases by card 4000001234560001, then twenty $10.00 purchases by card
   * 4000009876540002, all on 2022-03-15 and with every file they need.
   */
  @Test
  @DisplayName(
      "Card A's 15 transactions and card B's 20 put the first Page Total 41st in the report, not 22nd"
          + " (as the original behaves)")
  void cardChangeBeforeAFullPageRunsThePageOnTo40Lines(@TempDir Path tmp, TestInfo info)
      throws Exception {
    List<byte[]> tranRecs = new ArrayList<>();
    for (int i = 1; i <= 35; i++) {
      tranRecs.add(transaction(String.format("TRAN%012d", i), i <= 15 ? CARD_A : CARD_B, "10.00"));
    }

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, tranRecs),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 100000001L),
                        cardOnAccount(CARD_B, 100000002L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.outline()).element(40).as(D6).isEqualTo("Page Total +340.00");
      check.assertThat(run.outline())
          .as(D6 + "; " + D5)
          .hasSize(50)
          .containsSequence(
              "TRAN000000000015",
              "Account Total +150.00", "dashes",
              "TRAN000000000016")
          .containsSequence(
              "TRAN000000000034",
              "Page Total +340.00", "dashes",
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000035",
              "Page Total +20.00", "dashes", "Grand Total +360.00");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("+340.00", "+20.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $20.00 purchase by card 4000009876540002, then a $10.00 purchase by card 4000001234560001,
   * then a $5.00 purchase by card 4000009876540002 again, all on 2022-03-15 and with every file
   * they need.
   */
  @Test
  @DisplayName(
      "Cards B, A, B with $20.00, $10.00, $5.00 print in file order, with Account Totals of +20.00"
          + " then +10.00")
  void cardsPrintInFileOrderWithATotalEachTimeTheCardChanges(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_B, "20.00"),
                        transaction("TRAN000000000002", CARD_A, "10.00"),
                        transaction("TRAN000000000003", CARD_B, "5.00"))),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 100000001L),
                        cardOnAccount(CARD_B, 100000002L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.outline())
          .as(D7)
          .containsExactly(
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000001",
              "Account Total +20.00", "dashes",
              "TRAN000000000002",
              "Account Total +10.00", "dashes",
              "TRAN000000000003",
              "Page Total +40.00", "dashes", "Grand Total +40.00");
      check.assertThat(run.accountTotals()).as(C3).containsExactly("+20.00", "+10.00");
      check.assertThat(run.transactionLines())
          .as(D2 + "; " + D7)
          .containsExactly(
              "TRAN000000000001 00100000002 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  20.00",
              "TRAN000000000002 00100000001 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                  10.00",
              "TRAN000000000003 00100000002 PS-PURCHASE        0001-MERCHANDISE PURCHASE"
                  + "          ONLINE                   5.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * One purchase of type PS, category 0001, while the category file holds type DB, category 0001
   * only; the card and type PS are on file. The run is canceled, so only the return code and the
   * printed lines are compared.
   */
  @Test
  @DisplayName(
      "A type PS, category 0001 transaction cancels the run though the category file holds type"
          + " DB, category 0001")
  void categoryIsLookedUpByTypeAndCategoryTogether(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(category("DB", CAT_1, "DEBIT"))),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(E3)
          .contains("INVALID TRAN CATG KEY : PS0001");
      check.assertThat(run.returnCode()).as(E5).isEqualTo(231);
      check.assertThat(run.printedLines()).as(E5).endsWith(ABENDING).doesNotContain(END);
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }


  /**
   * One $100.00 purchase on 2022-03-15 by a card of customer 000000123 and account 00000000007,
   * whose type description 'PURCHASE OF GOODS' and category description 'MERCHANDISE PURCHASE AT
   * A STORE' are longer than their columns.
   */
  @Test
  @DisplayName(
      "A card of customer 000000123 and account 00000000007 prints account 00000000007 and"
          + " descriptions cut to 15 and 29")
  void reportLineShowsTheCardsAccountAndCutsLongDescriptions(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "100.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 123L, 7L))),
                    RecordsContent.of(TRANTYPE, List.of(
                        transactionType(TYPE_PS, "PURCHASE OF GOODS"))),
                    RecordsContent.of(TRANCATG, List.of(
                        category(TYPE_PS, CAT_1, "MERCHANDISE PURCHASE AT A STORE"))),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.transactionLines())
          .as(D2)
          .containsExactly(
              "TRAN000000000001 00000000007 PS-PURCHASE OF GOO 0001-MERCHANDISE PURCHASE AT A STO"
                  + " ONLINE                 100.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $10.00 and a -$10.00 transaction by card 4000001234560001, then a $5.00 purchase by card
   * 4000009876540002, all on 2022-03-15 and with every file they need.
   */
  @Test
  @DisplayName(
      "Card A's $10.00 and -$10.00 give an Account Total line with a blank amount (as the original"
          + " behaves)")
  void zeroAccountTotalIsPrintedBlank(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "10.00"),
                        transaction("TRAN000000000002", CARD_A, "-10.00"),
                        transaction("TRAN000000000003", CARD_B, "5.00"))),
                    RecordsContent.of(CARDXREF, List.of(
                        cardOnAccount(CARD_A, 100000001L),
                        cardOnAccount(CARD_B, 100000002L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.accountTotals()).as(D4 + "; " + C3).containsExactly("");
      check.assertThat(run.amountsAsPrinted())
          .as(D4 + "; " + D3)
          .containsExactly(
              "          10.00",
              "-         10.00",
              "               ",
              "           5.00",
              "+         10.00",
              "+         10.00");
      check.assertThat(run.outline())
          .as(D7)
          .containsExactly(
              "DALYREPT", "blank", "headings", "dashes",
              "TRAN000000000001",
              "TRAN000000000002",
              "Account Total", "dashes",
              "TRAN000000000003",
              "Page Total +10.00", "dashes", "Grand Total +10.00");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("+10.00");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A date parameter of 2022-02-01 to 2022-02-28 and one $25.00 purchase on 2022-02-14, with the
   * card, its type and its category on file.
   */
  @Test
  @DisplayName(
      "A date parameter of 2022-02-01 to 2022-02-28 prints 'Reporting from 2022-02-01 to"
          + " 2022-02-28' and heads the report")
  void datesOfTheReportComeFromTheDateParameter(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction(
                            "TRAN000000000001", CARD_A, "25.00", "2022-02-14 10:00:00.000000"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(
                        dateparmRecord("2022-02-01", "2022-02-28"))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(A1)
          .contains("Reporting from 2022-02-01 to 2022-02-28");
      check.assertThat(run.reportLines())
          .as(D1)
          .startsWith(
              "DALYREPT                              Daily Transaction Report"
                  + "                 Date Range: 2022-02-01 to 2022-02-28",
              "",
              COLUMN_HEADINGS,
              DASHES);
      check.assertThat(run.printedOutline())
          .as(F1 + "; " + F2)
          .containsExactly(
              START,
              "Reporting from 2022-02-01 to 2022-02-28",
              "record TRAN000000000001",
              "TRAN-AMT",
              "WS-PAGE-TOTAL",
              END);
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }

  /**
   * A $1,234.56 purchase then a -$2,000.00 credit by one card, both on 2022-03-15, with the card,
   * its type and its category on file.
   */
  @Test
  @DisplayName(
      "$1,234.56 then -$2,000.00 print as 1,234.56 and -2,000.00, and their page total as"
          + " -2,765.44")
  void amountsPrintWithThousandsCommasAndTheirSign(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.inOrder(TRANFILE, List.of(
                        transaction("TRAN000000000001", CARD_A, "1234.56"),
                        transaction("TRAN000000000002", CARD_A, "-2000.00"))),
                    RecordsContent.of(CARDXREF, List.of(cardOnAccount(CARD_A, 100000001L))),
                    RecordsContent.of(TRANTYPE, List.of(purchaseType())),
                    RecordsContent.of(TRANCATG, List.of(merchandiseCategory())),
                    RecordsContent.inOrder(DATEPARM, List.of(dateparmRecord(DATE_START, DATE_END))),
                    Absent.of(TRANREPT)))
            .observe(ObservationRequest.records(TRANREPT))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(TransactionReportRun::of, (run, check) -> {
      check.assertThat(run.amountsAsPrinted())
          .as(D3)
          .containsExactly(
              "       1,234.56",
              "-      2,000.00",
              "-      2,765.44",
              "-      2,765.44");
      check.assertThat(run.pageTotals()).as(C1 + "; " + C4).containsExactly("-2,765.44");
      check.assertThat(run.grandTotals()).as(C2).containsExactly("-2,765.44");
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANREPT, ComparisonPolicy.recordsChanged()));
  }
}
