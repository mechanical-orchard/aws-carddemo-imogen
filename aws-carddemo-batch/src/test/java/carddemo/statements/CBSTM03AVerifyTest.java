package carddemo.statements;

import static carddemo.statements.Cbstm03aRules.A1;
import static carddemo.statements.Cbstm03aRules.A2;
import static carddemo.statements.Cbstm03aRules.A3;
import static carddemo.statements.Cbstm03aRules.A4;
import static carddemo.statements.Cbstm03aRules.A5;
import static carddemo.statements.Cbstm03aRules.B1;
import static carddemo.statements.Cbstm03aRules.B2;
import static carddemo.statements.Cbstm03aRules.C1;
import static carddemo.statements.Cbstm03aRules.C2;
import static carddemo.statements.Cbstm03aRules.D1;
import static carddemo.statements.Cbstm03aRules.D2;
import static carddemo.statements.Cbstm03aRules.D3;
import static carddemo.statements.Cbstm03aRules.D4;
import static carddemo.statements.Cbstm03aRules.D5;
import static carddemo.statements.Cbstm03aRules.D6;
import static carddemo.statements.Cbstm03aRules.D7;
import static carddemo.statements.Cbstm03aRules.D8;
import static carddemo.statements.Cbstm03aRules.D9;
import static carddemo.statements.Cbstm03aRules.E1;
import static carddemo.statements.Cbstm03aRules.E2;
import static carddemo.statements.Cbstm03aRules.E3;
import static carddemo.statements.Cbstm03aRules.E4;
import static carddemo.statements.Cbstm03aRules.E5;
import static carddemo.statements.Cbstm03aRules.E6;
import static carddemo.statements.Cbstm03aRules.F1;
import static carddemo.statements.Cbstm03aRules.F2;
import static carddemo.statements.Cbstm03aRules.F3;
import static carddemo.statements.Cbstm03aRules.F4;
import static carddemo.statements.Cbstm03aRules.F5;

import carddemo.programs.BothRuns;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CustomerLayout;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Compares the original statement program CBSTM03A (job CREASTMT, step STEP040), compiled and run
 * off the mainframe, with its Java version: each case runs both on the same files, checks what the
 * statements show, and compares their output byte for byte.
 */
@Tag("mobuild")
class CBSTM03AVerifyTest {

  private static final Path MOBUILD_OUT = Path.of("src/test/cobol/mobuild/cbstm03a/build");

  // --- Dataset NameRefs -------------------------------------------------------

  static final NameRef<VsamFile> TRNXFILE = NameRef.of("TRNXFILE", VsamFile.class);
  static final NameRef<VsamFile> XREFFILE  = NameRef.of("XREFFILE",  VsamFile.class);
  static final NameRef<VsamFile> ACCTFILE  = NameRef.of("ACCTFILE",  VsamFile.class);
  static final NameRef<VsamFile> CUSTFILE  = NameRef.of("CUSTFILE",  VsamFile.class);
  static final NameRef<FlatFile> STMTFILE  = NameRef.of("STMTFILE",  FlatFile.class);
  static final NameRef<FlatFile> HTMLFILE  = NameRef.of("HTMLFILE",  FlatFile.class);

  // --- VSAM cluster definitions -----------------------------------------------

  // TRNXFILE: primary key = TRNX-CARD-NUM X(16) + TRNX-ID X(16) = 32 bytes at offset 0.
  private static final VsamClusterDefinition TRNXFILE_CLUSTER =
      VsamClusterDefinition.builder("TRNXFILEIDX")
          .primaryKey("pk", 0, 32)
          .build();

  // XREFFILE: primary key = XREF-CARD-NUM X(16) = 16 bytes at offset 0.
  private static final VsamClusterDefinition XREFFILE_CLUSTER =
      VsamClusterDefinition.builder("XREFFILEIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // ACCTFILE: primary key = ACCT-ID 9(11) DISPLAY = 11 bytes at offset 0.
  private static final VsamClusterDefinition ACCTFILE_CLUSTER =
      VsamClusterDefinition.builder("ACCTFILEIDX")
          .primaryKey("pk", 0, 11)
          .build();

  // CUSTFILE: primary key = CUST-ID 9(9) DISPLAY = 9 bytes at offset 0.
  private static final VsamClusterDefinition CUSTFILE_CLUSTER =
      VsamClusterDefinition.builder("CUSTFILEIDX")
          .primaryKey("pk", 0, 9)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(TRNXFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TRNXFILE.VSAM.KSDS", TRNXFILE_CLUSTER))
        .bind(XREFFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.XREFFILE.VSAM.KSDS", XREFFILE_CLUSTER))
        .bind(ACCTFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTFILE.VSAM.KSDS", ACCTFILE_CLUSTER))
        .bind(CUSTFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CUSTFILE.VSAM.KSDS", CUSTFILE_CLUSTER))
        .bind(STMTFILE, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.STMTFILE", Codecs.fixed(80)))
        .bind(HTMLFILE, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.HTMLFILE", Codecs.fixed(100)))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run(MOBUILD_OUT, "cbstm03a", StatementPrinting::new, plan, tmp, info);
  }

  // --- Input records ----------------------------------------------------------

  private static final String NO_MIDDLE_NAME = "";
  private static final String NO_CITY = "";

  private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
  }

  /** A transaction with only its card number and id set. */
  private static RecordsChanged.Record blankTransaction(String cardNum, String trnxId) {
    return keyed(transactionLayout(cardNum, trnxId).getBytes(), 32);
  }

  /** A purchase on the card (type PU, category 1), with its description and amount. */
  @SafeVarargs
  private static RecordsChanged.Record purchase(
      String cardNum,
      String trnxId,
      String description,
      String amount,
      Consumer<CardTransactionLayout>... changes) {
    return transaction(cardNum, trnxId, "PU", 1L, description, amount, changes);
  }

  /** A credit to the card (type CR, category 3); the amount is negative. */
  private static RecordsChanged.Record credit(
      String cardNum, String trnxId, String description, String amount) {
    return transaction(cardNum, trnxId, "CR", 3L, description, amount);
  }

  @SafeVarargs
  private static RecordsChanged.Record transaction(
      String cardNum,
      String trnxId,
      String type,
      long category,
      String description,
      String amount,
      Consumer<CardTransactionLayout>... changes) {
    CardTransactionLayout t = transactionLayout(cardNum, trnxId);
    t.details().typeCode().set(type);
    t.details().categoryCode().set(BigInteger.valueOf(category));
    t.details().description().set(description);
    t.details().amount().set(new BigDecimal(amount));
    for (Consumer<CardTransactionLayout> change : changes) {
      change.accept(t);
    }
    return keyed(t.getBytes(), 32);
  }

  private static CardTransactionLayout transactionLayout(String cardNum, String trnxId) {
    CardTransactionLayout t = new CardTransactionLayout();
    t.key().cardNumber().set(cardNum);
    t.key().id().set(trnxId);
    return t;
  }

  private static Consumer<CardTransactionLayout> inCategory(long category) {
    return t -> t.details().categoryCode().set(BigInteger.valueOf(category));
  }

  private static Consumer<CardTransactionLayout> madeAt(String timestamp) {
    return t -> t.details().originTimestamp().set(timestamp);
  }

  /** A cross-reference record: the card, and the customer and account it belongs to. */
  private static RecordsChanged.Record card(String cardNum, long custId, long acctId) {
    CardCrossReferenceLayout xref = new CardCrossReferenceLayout();
    xref.cardNumber().set(cardNum);
    xref.customerNumber().set(BigInteger.valueOf(custId));
    xref.accountNumber().set(BigInteger.valueOf(acctId));
    return keyed(xref.getBytes(), 16);
  }

  /**
   * A customer with the given names, living at 10 Market Street, Portland OR USA 97201, with a
   * FICO score of 700, unless a change says otherwise.
   */
  @SafeVarargs
  private static RecordsChanged.Record customer(
      long custId,
      String firstName,
      String middleName,
      String lastName,
      Consumer<CustomerLayout>... changes) {
    CustomerLayout cust = customerLayout(custId, firstName, lastName);
    cust.middleName().set(middleName);
    cust.addressLine1().set("10 Market Street");
    cust.addressLine3().set("Portland");
    cust.stateCode().set("OR");
    cust.countryCode().set("USA");
    cust.zipCode().set("97201");
    cust.ficoCreditScore().set(BigInteger.valueOf(700L));
    for (Consumer<CustomerLayout> change : changes) {
      change.accept(cust);
    }
    return keyed(cust.getBytes(), 9);
  }

  /** A customer with only the id, first name and last name set. */
  private static RecordsChanged.Record customerWithNameOnly(
      long custId, String firstName, String lastName) {
    return keyed(customerLayout(custId, firstName, lastName).getBytes(), 9);
  }

  private static CustomerLayout customerLayout(long custId, String firstName, String lastName) {
    CustomerLayout cust = new CustomerLayout();
    cust.customerNumber().set(BigInteger.valueOf(custId));
    cust.firstName().set(firstName);
    cust.lastName().set(lastName);
    return cust;
  }

  /** The first address line, city, state and zip code; the country stays USA. */
  private static Consumer<CustomerLayout> livingAt(
      String addressLine1, String city, String state, String zip) {
    return cust -> {
      cust.addressLine1().set(addressLine1);
      cust.addressLine3().set(city);
      cust.stateCode().set(state);
      cust.zipCode().set(zip);
    };
  }

  private static Consumer<CustomerLayout> addressLine1(String line) {
    return cust -> cust.addressLine1().set(line);
  }

  private static Consumer<CustomerLayout> addressLine2(String line) {
    return cust -> cust.addressLine2().set(line);
  }

  private static Consumer<CustomerLayout> ficoScore(long score) {
    return cust -> cust.ficoCreditScore().set(BigInteger.valueOf(score));
  }

  /**
   * An active account with the given current balance, a credit limit of $5,000.00 and a cash
   * limit of $1,000.00, opened on 15 January 2021, in zip code 97201, unless a change says
   * otherwise.
   */
  @SafeVarargs
  private static RecordsChanged.Record account(
      long acctId, String balance, Consumer<AccountLayout>... changes) {
    AccountLayout acct = accountLayout(acctId);
    acct.currentBalance().set(new BigDecimal(balance));
    acct.cycleCredit().set(new BigDecimal("0.00"));
    acct.cycleDebit().set(new BigDecimal("0.00"));
    acct.disclosureGroup().set("DEFAULT");
    creditLimits("5000.00", "1000.00").accept(acct);
    openedOn("2021-01-15").accept(acct);
    accountZip("97201").accept(acct);
    for (Consumer<AccountLayout> change : changes) {
      change.accept(acct);
    }
    return keyed(acct.getBytes(), 11);
  }

  /** An account with only its id and active status set. */
  private static RecordsChanged.Record accountWithStatusOnly(long acctId) {
    return keyed(accountLayout(acctId).getBytes(), 11);
  }

  private static AccountLayout accountLayout(long acctId) {
    AccountLayout acct = new AccountLayout();
    acct.accountNumber().set(BigInteger.valueOf(acctId));
    acct.activeStatus().set("Y");
    return acct;
  }

  private static Consumer<AccountLayout> creditLimits(String creditLimit, String cashLimit) {
    return acct -> {
      acct.creditLimit().set(new BigDecimal(creditLimit));
      acct.cashCreditLimit().set(new BigDecimal(cashLimit));
    };
  }

  /** The opening date; the account expires five years later and was reissued after three. */
  private static Consumer<AccountLayout> openedOn(String date) {
    LocalDate opened = LocalDate.parse(date);
    return acct -> {
      acct.openDate().set(opened.toString());
      acct.expirationDate().set(opened.plusYears(5).toString());
      acct.reissueDate().set(opened.plusYears(3).toString());
    };
  }

  private static Consumer<AccountLayout> accountZip(String zip) {
    return acct -> acct.zipCode().set(zip);
  }

  // --- TIOT parameters --------------------------------------------------------

  // CBSTM03A uses TIOT addressing to find its DD names (via CBSTM03B). The order must
  // match JCL STEP040: STEPLIB, SYSPRINT/N, SYSOUT/N, TRNXFILE, XREFFILE, ACCTFILE,
  // CUSTFILE, STMTFILE, HTMLFILE.
  private static ExecutionPlan withTiotParameters(ExecutionPlan.Builder b) {
    return b
        .parameter("MOCOBC_JOB_NAME",      "CREASTMT")
        .parameter("MOCOBC_STEP_NAME",      "STEP040")
        .parameter("MOCOBC_TIOT_ENTRIES",
            "STEPLIB,SYSPRINT/N,SYSOUT/N,TRNXFILE,XREFFILE,ACCTFILE,CUSTFILE,STMTFILE,HTMLFILE")
        .build();
  }

  // --- Statement cases --------------------------------------------------------

  /**
   * One transaction on card 1234567890123456, with the cross-reference, account and customer files
   * all empty.
   */
  @Test
  @DisplayName(
      "A transaction on card 1234567890123456, which the cross-reference file does not hold,"
          + " writes 0 statements")
  void transactionOnACardMissingFromTheCrossReferenceFileGetsNoStatement(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        blankTransaction("1234567890123456", "0000000000000001"))),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      check.assertThat(run.textStatements()).as(A1).isEmpty();
      check.assertThat(run.htmlStatements()).as(A1).isEmpty();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card, on account 1 with a balance of $1,000.00, with one $12.50 purchase described Coffee
   * Shop Purchase. Its customer, John M Doe, lives at 123 Main Street, Apt 4B.
   */
  @Test
  @DisplayName(
      "A $12.50 purchase prints as one line: id TX00000000000001, Coffee Shop Purchase, then $"
          + " and 12.50")
  void purchasePrintsAsOneLineWithItsIdDescriptionAndAmount(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-01-15T10:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("1234567890123456", "TX00000000000001", "Coffee Shop Purchase",
                            "12.50"))),
                    RecordsContent.of(XREFFILE, List.of(card("1234567890123456", 1L, 1L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(1L, "1000.00", openedOn("2020-01-01"), accountZip("62701")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(1L, "John", "M", "Doe",
                            livingAt("123 Main Street", "Springfield", "IL", "62701"),
                            addressLine2("Apt 4B"),
                            ficoScore(750L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.transaction(1).line())
          .as(D7)
          .isEqualTo(
              "TX00000000000001 Coffee Shop Purchase                             $       12.50");
      check.assertThat(statement.addressLine1()).as(D3).isEqualTo("123 Main Street");
      check.assertThat(statement.addressLine2()).as(D3).isEqualTo("Apt 4B");
      check.assertThat(statement.accountIdLine())
          .as(D5)
          .isEqualTo("Account ID         :00000000001");
      check.assertThat(statement.ficoScoreLine()).as(D5).isEqualTo("FICO Score         :750");
      check.assertThat(statement.balanceLine())
          .as(D6)
          .isEqualTo("Current Balance    :000001000.00");
      StatementRun.HtmlStatement page = run.htmlStatement(1);
      check.assertThat(page.lines())
          .as(E2)
          .containsSubsequence(
              "<h3>Statement for Account Number: 00000000001         </h3>",
              "<p style=\"font-size:16px\">Bank of XYZ</p>",
              "<p>410 Terry Ave N</p>",
              "<p>Seattle WA 99999</p>");
      check.assertThat(page.lines())
          .as(E4)
          .containsSubsequence(
              "<p>Account ID         : 00000000001         </p>",
              "<p>Current Balance    : 000001000.00 </p>",
              "<p>FICO Score         : 750                 </p>",
              "<p>TX00000000000001</p>",
              "<p>Coffee Shop Purchase                             </p>",
              "<p>       12.50 </p>");
      check.assertThat(page.text()).as(E5).doesNotContain("Total");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with purchases of $45.00 and $60.00 and a credit of $50.00, in that id order. Its
   * customer, Alice Johnson, has no middle name and no city.
   */
  @Test
  @DisplayName("Purchases of $45.00 and $60.00 less a $50.00 credit total $55.00")
  void twoPurchasesLessACreditTotalTheirSignedSum(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("5000000000000001", "TX00000000000001", "Groceries", "45.00"),
                        purchase("5000000000000001", "TX00000000000002", "Gas Station", "60.00",
                            inCategory(2L)),
                        credit("5000000000000001", "TX00000000000003", "Payment Credit",
                            "-50.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("5000000000000001", 5L, 5L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(5L, "3500.00",
                            creditLimits("8000.00", "1500.00"), openedOn("2019-03-15"),
                            accountZip("90210")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(5L, "Alice", NO_MIDDLE_NAME, "Johnson",
                            livingAt("789 Elm Street", NO_CITY, "CA", "90210"), ficoScore(800L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.total()).as(C1).isEqualTo("55.00");
      check.assertThat(statement.transactionIds())
          .as(B2)
          .containsExactly("TX00000000000001", "TX00000000000002", "TX00000000000003");
      check.assertThat(statement.transaction(3).amount()).as(D9).isEqualTo("50.00-");
      check.assertThat(statement.nameLine()).as(D2).isEqualTo("Alice  Johnson");
      check.assertThat(statement.cityLine()).as(D4).isEqualTo(" CA USA 90210");
      StatementRun.HtmlStatement page = run.htmlStatement(1);
      check.assertThat(page.lines()).as(E3).contains("<p style=\"font-size:16px\">Alice  </p>");
      check.assertThat(page.text()).as(E5).doesNotContain("Total").doesNotContain("55.00");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * A card with eleven transactions, one more than the original's table has room for. The card is
   * the last one in the transaction file, which is the case where the original still lists and
   * totals all eleven (see "CREASTMT: more than ten transactions on a card" in
   * docs/known-differences.md).
   */
  @Test
  @DisplayName("Eleven $10.00 transactions on the last card are all listed on its statement")
  void elevenTransactionsOnTheLastCardAreAllListedAndTotaled(@TempDir Path tmp, TestInfo info)
      throws Exception {
    List<RecordsChanged.Record> transactions = new ArrayList<>();
    for (int i = 1; i <= 11; i++) {
      transactions.add(
          purchase("5000000000000001", String.format("TX%014d", i), "Purchase " + i, "10.00"));
    }

    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, transactions),
                    RecordsContent.of(XREFFILE, List.of(card("5000000000000001", 5L, 5L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(5L, "3500.00",
                            creditLimits("8000.00", "1500.00"), openedOn("2019-03-15"),
                            accountZip("90210")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(5L, "Alice", NO_MIDDLE_NAME, "Johnson",
                            livingAt("789 Elm Street", NO_CITY, "CA", "90210"), ficoScore(800L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.transactions()).as(B1).hasSize(11);
      check.assertThat(statement.transactionIds())
          .as(B2)
          .containsExactly(
              "TX00000000000001",
              "TX00000000000002",
              "TX00000000000003",
              "TX00000000000004",
              "TX00000000000005",
              "TX00000000000006",
              "TX00000000000007",
              "TX00000000000008",
              "TX00000000000009",
              "TX00000000000010",
              "TX00000000000011");
      check.assertThat(statement.total()).as(C1).isEqualTo("110.00");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card, 2000000000000000, with no transactions: the transaction file holds one for card
   * 1000000000000000 and one for card 3000000000000000, neither in the cross-reference file. Its
   * customer, Bob Williams, has no middle name, no second address line and no city.
   */
  @Test
  @DisplayName(
      "A card with no transactions still gets a whole statement, START OF STATEMENT to END OF"
          + " STATEMENT, total .00")
  void cardWithNoTransactionsStillGetsAWholeStatement(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("1000000000000000", "TX00000000000001", "Other Card Purchase",
                            "100.00"),
                        purchase("3000000000000000", "TX00000000000002", "Another Card Purchase",
                            "200.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("2000000000000000", 2L, 2L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(2L, "0.00",
                            creditLimits("3000.00", "500.00"), openedOn("2022-07-01"),
                            accountZip("75001")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(2L, "Bob", NO_MIDDLE_NAME, "Williams",
                            livingAt("99 Pine Road", NO_CITY, "TX", "75001"), ficoScore(650L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      check.assertThat(run.textStatements())
          .extracting(StatementRun.TextStatement::lines)
          .as(D1)
          .containsExactly(List.of(
              "*******************************START OF STATEMENT*******************************",
              "Bob  Williams",
              "99 Pine Road",
              "",
              " TX USA 75001",
              "--------------------------------------------------------------------------------",
              "                                 Basic Details",
              "--------------------------------------------------------------------------------",
              "Account ID         :00000000002",
              "Current Balance    :000000000.00",
              "FICO Score         :650",
              "--------------------------------------------------------------------------------",
              "                              TRANSACTION SUMMARY",
              "--------------------------------------------------------------------------------",
              "Tran ID         Tran Details                                         Tran Amount",
              "--------------------------------------------------------------------------------",
              "--------------------------------------------------------------------------------",
              "Total EXP:                                                        $         .00",
              "********************************END OF STATEMENT********************************"));
      check.assertThat(run.textStatements()).as(A1).hasSize(1);
      check.assertThat(run.htmlStatements()).as(A1).hasSize(1);
      check.assertThat(run.textStatement(1).transactions()).as(A1).isEmpty();
      check.assertThat(run.textStatement(1).total()).as(D9).isEqualTo(".00");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Two cards, 4100000000000001 with a $150.00 purchase and 4200000000000001 with a $250.00
   * purchase, on customers and accounts 10 and 11.
   */
  @Test
  @DisplayName(
      "The second card's statement totals $250.00, not the $400.00 it would show carrying the"
          + " first card's $150.00")
  void secondCardsTotalStartsAgainFromZero(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4100000000000001", "TX00000000000001", "Card A Purchase",
                            "150.00"),
                        purchase("4200000000000001", "TX00000000000002", "Card B Purchase",
                            "250.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("4100000000000001", 10L, 10L),
                        card("4200000000000001", 11L, 11L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(10L, "500.00", accountZip("33101")),
                        account(11L, "1200.00",
                            creditLimits("6000.00", "1200.00"), openedOn("2020-06-01"),
                            accountZip("98101")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(10L, "Carol", NO_MIDDLE_NAME, "Davis",
                            livingAt("11 Maple Ave", NO_CITY, "FL", "33101"), ficoScore(720L)),
                        customer(11L, "David", NO_MIDDLE_NAME, "Evans",
                            livingAt("22 Oak Lane", NO_CITY, "WA", "98101"), ficoScore(760L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      StatementRun.TextStatement first = run.textStatement(1);
      StatementRun.TextStatement second = run.textStatement(2);
      check.assertThat(second.total()).as(C2).isEqualTo("250.00");
      check.assertThat(first.transactionIds()).as(B1).containsExactly("TX00000000000001");
      check.assertThat(second.transactionIds()).as(B1).containsExactly("TX00000000000002");
      check.assertThat(first.accountIdLine())
          .as(A2 + "; " + D5)
          .isEqualTo("Account ID         :00000000010");
      check.assertThat(second.accountIdLine())
          .as(A2 + "; " + D5)
          .isEqualTo("Account ID         :00000000011");
      check.assertThat(run.htmlStatements()).as(E1).hasSize(2);
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * A $25.00 purchase on card 1111111111111111 and a $30.00 purchase on card 2222222222222222,
   * while the cross-reference file holds only the first card, on customer and account 1.
   */
  @Test
  @DisplayName(
      "Card 1111111111111111's statement lists its $25.00 purchase only, not card"
          + " 2222222222222222's $30.00")
  void statementListsOnlyItsOwnCardsTransactions(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-01-15T10:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("1111111111111111", "TX00000000000001", "Card 1 Purchase",
                            "25.00"),
                        purchase("2222222222222222", "TX00000000000002", "Card 2 Purchase",
                            "30.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("1111111111111111", 1L, 1L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(1L, "2000.00",
                            creditLimits("10000.00", "2000.00"), openedOn("2021-06-01"),
                            accountZip("10001")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(1L, "Jane", NO_MIDDLE_NAME, "Smith",
                            livingAt("456 Oak Avenue", NO_CITY, "NY", "10001"), ficoScore(680L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      check.assertThat(run.textStatement(1).transactionIds())
          .as(B1)
          .containsExactly("TX00000000000001");
      check.assertThat(run.textStatement(1).total()).as(B1).isEqualTo("25.00");
      check.assertThat(run.textStatements()).as(A1).hasSize(1);
      check.assertThat(run.htmlStatements()).as(A1).hasSize(1);
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  // --- Cases that cancel the run ----------------------------------------------

  /** No transaction file at all, while the other three input files are there and empty. */
  @Test
  @DisplayName("A missing transaction file cancels the run with ERROR OPENING TRNXFILE")
  void missingTransactionFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    Absent.of(TRNXFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(1);
      check.assertThat(run.printedLines()).as(F1).contains("ERROR OPENING TRNXFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR OPENING TRNXFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** A transaction file with no records, and the other three input files empty too. */
  @Test
  @DisplayName(
      "An empty transaction file cancels the run with ERROR READING TRNXFILE (as the original"
          + " behaves)")
  void emptyTransactionFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F2).isEqualTo(1);
      check.assertThat(run.printedLines()).as(F2).contains("ERROR READING TRNXFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR READING TRNXFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * A transaction file with one transaction and no cross-reference file, the customer and account
   * files empty.
   */
  @Test
  @DisplayName("A missing cross-reference file cancels the run with ERROR OPENING XREFFILE")
  void missingCrossReferenceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        blankTransaction("1234567890123456", "0000000000000001"))),
                    Absent.of(XREFFILE),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(1);
      check.assertThat(run.printedLines()).as(F1).contains("ERROR OPENING XREFFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR OPENING XREFFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * A transaction file with one transaction, an empty cross-reference file and account file, and
   * no customer file.
   */
  @Test
  @DisplayName(
      "A missing customer file cancels the run with ERROR OPENING CUSTFILE, even with no card on"
          + " file")
  void missingCustomerFileCancelsTheRunEvenWithNoCard(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        blankTransaction("1234567890123456", "0000000000000001"))),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(CUSTFILE),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(1);
      check.assertThat(run.printedLines()).as(F1).contains("ERROR OPENING CUSTFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR OPENING CUSTFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * A transaction file with one transaction, an empty cross-reference file and customer file, and
   * no account file.
   */
  @Test
  @DisplayName("A missing account file prints ERROR OPENING ACCTFILE, then ABENDING PROGRAM")
  void missingAccountFilePrintsItsErrorThenAbendingProgram(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        blankTransaction("1234567890123456", "0000000000000001"))),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(ACCTFILE),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR OPENING ACCTFILE", "ABENDING PROGRAM");
      check.assertThat(run.printedLines()).as(F1).contains("ERROR OPENING ACCTFILE");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * One card, with one $10.00 purchase, whose cross-reference record names customer and account
   * 99, while the customer file holds customer 1 only and the account file is empty.
   */
  @Test
  @DisplayName("A card naming customer 99, which the customer file does not hold, cancels the run")
  void cardWhoseCustomerIsNotOnFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-01-15T10:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("9999999999999999", "TX00000000000001", "Test Purchase",
                            "10.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        // Customer 99 is not in the customer file.
                        card("9999999999999999", 99L, 99L))),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(CUSTFILE, List.of(
                        // The customer file holds another customer, so it is there but has no
                        // customer 99.
                        customerWithNameOnly(1L, "Other", "Customer"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isEqualTo(1);
      check.assertThat(run.printedLines()).as(F3).contains("ERROR READING CUSTFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR READING CUSTFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- More statement cases ---------------------------------------------------

  /**
   * Two cards, 5000000000000000 on customer and account 20 with no transactions, and
   * 9000000000000001 on customer and account 21 with one $77.50 purchase.
   */
  @Test
  @DisplayName(
      "Two cards make 2 whole HTML pages, each from <!DOCTYPE html> to </html>, in one file (as"
          + " the original behaves)")
  void twoCardsMakeTwoWholeHtmlPagesInOneFile(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-03-10T09:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        // Only the second card in the cross-reference file has a transaction.
                        purchase("9000000000000001", "TX00000000000001", "Card B Purchase",
                            "77.50"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("5000000000000000", 20L, 20L),
                        card("9000000000000001", 21L, 21L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(20L, "0.00",
                            creditLimits("2000.00", "400.00"), openedOn("2023-01-01"),
                            accountZip("02101")),
                        account(21L, "500.00", creditLimits("3000.00", "600.00"),
                            openedOn("2023-06-01")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(20L, "Grace", NO_MIDDLE_NAME, "Hall",
                            livingAt("1 First Street", NO_CITY, "MA", "02101")),
                        customer(21L, "Henry", NO_MIDDLE_NAME, "Irwin",
                            livingAt("2 Second Street", NO_CITY, "OR", "97201"), ficoScore(730L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      check.assertThat(run.htmlStatements()).as(E1).hasSize(2);
      check.assertThat(run.textStatements()).as(A1).hasSize(2);
      check.assertThat(run.htmlStatement(1).lines())
          .as(E1)
          .contains("<h3>Statement for Account Number: 00000000020         </h3>");
      check.assertThat(run.htmlStatement(2).lines())
          .as(E1)
          .contains("<h3>Statement for Account Number: 00000000021         </h3>");
      StatementRun.TextStatement first = run.textStatement(1);
      StatementRun.TextStatement second = run.textStatement(2);
      check.assertThat(first.transactions()).as(A1).isEmpty();
      check.assertThat(first.total()).as(A1).isEqualTo(".00");
      check.assertThat(second.transactionIds()).as(A1).containsExactly("TX00000000000001");
      check.assertThat(first.accountIdLine())
          .as(A2)
          .isEqualTo("Account ID         :00000000020");
      check.assertThat(second.accountIdLine())
          .as(A2)
          .isEqualTo("Account ID         :00000000021");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with one purchase of $0.00, its only transaction. */
  @Test
  @DisplayName("A $0.00 purchase prints as .00, and so does its total, with no 0 before the point"
      + " (as the original behaves)")
  void zeroAmountPrintsWithNoZeroBeforeThePoint(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-03-10T09:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("3000000000000001", "TX00000000000001", "Zero Amount Purchase",
                            "0.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("3000000000000001", 30L, 30L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(30L, "0.00",
                            creditLimits("1000.00", "200.00"), openedOn("2022-05-01"),
                            accountZip("85001")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(30L, "Ivan", NO_MIDDLE_NAME, "Jones",
                            livingAt("30 Zero Lane", NO_CITY, "AZ", "85001"), ficoScore(690L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.transaction(1).line())
          .as(D9 + "; " + D7)
          .isEqualTo(
              "TX00000000000001 Zero Amount Purchase                             $         .00");
      check.assertThat(statement.totalLine())
          .as(D9)
          .isEqualTo(
              "Total EXP:                                                        $         .00");
      check.assertThat(run.htmlStatement(1).lines())
          .as(D9 + "; " + E4)
          .contains("<p>         .00 </p>");
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * A $15.00 purchase on card AAAA000000000001 and a $42.00 purchase on card 0000000000000001,
   * while the cross-reference file holds only the second card, on customer and account 40.
   */
  @Test
  @DisplayName(
      "The transaction file holds card AAAA000000000001, starting with letters, beside card"
          + " 0000000000000001")
  void transactionFileHoldsACardNumberStartingWithLetters(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-03-10T09:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        // In the mainframe's character set letters sort before digits, so the
                        // transaction file holds card AAAA000000000001 first, and the program must
                        // look past it to find the transaction of card 0000000000000001.
                        purchase("AAAA000000000001", "TX00000000000001", "Other Card Purchase",
                            "15.00"),
                        purchase("0000000000000001", "TX00000000000001", "Target Card Purchase",
                            "42.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("0000000000000001", 40L, 40L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(40L, "200.00",
                            creditLimits("4000.00", "800.00"), openedOn("2021-09-01"),
                            accountZip("80201")))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(40L, "Julia", NO_MIDDLE_NAME, "Kent",
                            livingAt("40 Numeric Way", NO_CITY, "CO", "80201"), ficoScore(770L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card whose cross-reference record names customer 1, who is on file, and account 88, which
   * is not: the account file holds account 1 only.
   */
  @Test
  @DisplayName("A card naming customer 1 and account 88, which the account file does not hold,"
      + " cancels the run")
  void cardWhoseAccountIsNotOnFileCancelsTheRun(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-01-15T10:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("8888888888888888", "TX00000000000001", "Test Purchase",
                            "20.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        // Customer 1 is on file; account 88 is not.
                        card("8888888888888888", 1L, 88L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        // The account file holds account 1 only, so it is there but has no
                        // account 88.
                        accountWithStatusOnly(1L))),
                    RecordsContent.of(CUSTFILE, List.of(customerWithNameOnly(1L, "Test", "User"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F4).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(F4 + "; " + A4)
          .contains("ERROR READING ACCTFILE")
          .doesNotContain("ERROR READING CUSTFILE");
      check.assertThat(run.printedLines())
          .as(F5)
          .containsSubsequence("ERROR READING ACCTFILE", "ABENDING PROGRAM");
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- Order of the statements, and further cases -----------------------------

  /**
   * Card 4100000000000001 on customer and account 11 with a $35.00 purchase, and card
   * 4200000000000001 on customer and account 10 with a $65.00 purchase.
   */
  @Test
  @DisplayName(
      "Card 4100000000000001 on account 11 gets its statement before card 4200000000000001 on"
          + " account 10")
  void statementsFollowCardOrderNotAccountOrder(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4100000000000001", "TX00000000000001", "Card A Purchase",
                            "35.00"),
                        purchase("4200000000000001", "TX00000000000002", "Card B Purchase",
                            "65.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("4100000000000001", 11L, 11L),
                        card("4200000000000001", 10L, 10L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(10L, "500.00"),
                        account(11L, "1200.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(10L, "Carol", "A", "Davis"),
                        customer(11L, "David", "B", "Evans"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement first = run.textStatement(1);
      StatementRun.TextStatement second = run.textStatement(2);
      check.assertThat(first.accountIdLine()).as(A2).isEqualTo("Account ID         :00000000011");
      check.assertThat(second.accountIdLine()).as(A2).isEqualTo("Account ID         :00000000010");
      check.assertThat(first.nameLine()).as(A2).isEqualTo("David B Evans");
      check.assertThat(second.nameLine()).as(A2).isEqualTo("Carol A Davis");
      check.assertThat(run.htmlStatement(1).lines())
          .as(A2)
          .contains("<h3>Statement for Account Number: 00000000011         </h3>");
      check.assertThat(run.htmlStatement(2).lines())
          .as(A2)
          .contains("<h3>Statement for Account Number: 00000000010         </h3>");
      check.assertThat(first.transactionIds()).as(B1).containsExactly("TX00000000000001");
      check.assertThat(second.transactionIds()).as(B1).containsExactly("TX00000000000002");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Customer and account 10 hold two cards, 4100000000000001 with a $150.00 purchase and
   * 4200000000000001 with a $250.00 purchase.
   */
  @Test
  @DisplayName(
      "Two cards on account 10 get 2 statements, of $150.00 and $250.00, not one of $400.00 (as the"
          + " original behaves)")
  void twoCardsOnOneAccountGetTwoStatements(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4100000000000001", "TX00000000000001", "Card A Purchase",
                            "150.00"),
                        purchase("4200000000000001", "TX00000000000002", "Card B Purchase",
                            "250.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("4100000000000001", 10L, 10L),
                        card("4200000000000001", 10L, 10L))),
                    RecordsContent.of(ACCTFILE, List.of(account(10L, "500.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(10L, "Carol", "A", "Davis"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.textStatements()).as(A3).hasSize(2);
      StatementRun.TextStatement first = run.textStatement(1);
      StatementRun.TextStatement second = run.textStatement(2);
      check.assertThat(first.accountIdLine()).as(A3).isEqualTo("Account ID         :00000000010");
      check.assertThat(second.accountIdLine()).as(A3).isEqualTo("Account ID         :00000000010");
      check.assertThat(first.total()).as(A3).isEqualTo("150.00");
      check.assertThat(second.total()).as(A3).isEqualTo("250.00");
      check.assertThat(first.transactionIds()).as(B1).containsExactly("TX00000000000001");
      check.assertThat(second.transactionIds()).as(B1).containsExactly("TX00000000000002");
      check.assertThat(run.htmlStatements()).as(A3).hasSize(2);
      check.assertThat(run.htmlStatement(1).lines())
          .as(A3)
          .contains("<h3>Statement for Account Number: 00000000010         </h3>");
      check.assertThat(run.htmlStatement(2).lines())
          .as(A3)
          .contains("<h3>Statement for Account Number: 00000000010         </h3>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with transaction TX00000000000001, Bought Later, made on 10 February, and
   * TX00000000000002, First Bought, made on 1 February.
   */
  @Test
  @DisplayName(
      "Transaction TX00000000000001 of 10 February lists before TX00000000000002 of 1 February")
  void transactionsListInIdOrderNotDateOrder(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4400000000000001", "TX00000000000001", "Bought Later", "40.00",
                            madeAt("2024-02-10 10:00:00.000000")),
                        purchase("4400000000000001", "TX00000000000002", "First Bought", "60.00",
                            madeAt("2024-02-01 10:00:00.000000")))),
                    RecordsContent.of(XREFFILE, List.of(card("4400000000000001", 44L, 44L))),
                    RecordsContent.of(ACCTFILE, List.of(account(44L, "900.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(44L, "Frank", "G", "Hill"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.transactionIds())
          .as(B2)
          .containsExactly("TX00000000000001", "TX00000000000002");
      check.assertThat(statement.transaction(1).description()).as(B2).isEqualTo("Bought Later");
      check.assertThat(statement.transaction(2).description()).as(B2).isEqualTo("First Bought");
      check.assertThat(run.htmlStatement(1).lines())
          .as(B2 + "; " + E4)
          .containsSubsequence("<p>TX00000000000001</p>", "<p>TX00000000000002</p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with one purchase, whose customer's first name is Mary Ann, middle name B, last name
   * Smith.
   */
  @Test
  @DisplayName(
      "First name Mary Ann prints as Mary on the name line, Mary B Smith (as the original behaves)")
  void nameLineCutsEachNameAtItsFirstSpace(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4500000000000001", "TX00000000000001", "Book Store", "18.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("4500000000000001", 45L, 45L))),
                    RecordsContent.of(ACCTFILE, List.of(account(45L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(45L, "Mary Ann", "B", "Smith"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.textStatement(1).nameLine()).as(D2).isEqualTo("Mary B Smith");
      check.assertThat(run.htmlStatement(1).lines())
          .as(D2 + "; " + E3)
          .contains("<p style=\"font-size:16px\">Mary B Smith  </p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with one purchase, whose customer lives in San Francisco, CA, USA, zip 94105. */
  @Test
  @DisplayName(
      "City San Francisco prints as San on the city line, San CA USA 94105 (as the original"
          + " behaves)")
  void cityLineCutsTheCityAtItsFirstSpace(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4600000000000001", "TX00000000000001", "Cable Car Fare",
                            "8.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("4600000000000001", 46L, 46L))),
                    RecordsContent.of(ACCTFILE, List.of(account(46L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(46L, "Linda", "K", "Moore",
                            livingAt("1 Market Street", "San Francisco", "CA", "94105")))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.textStatement(1).cityLine()).as(D4).isEqualTo("San CA USA 94105");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Card 4100000000000001 on account 61, with a balance of -$250.00, and card 4200000000000001 on
   * account 62, with a balance of $1,234,567,890.12, each with one purchase.
   */
  @Test
  @DisplayName(
      "A balance of $1,234,567,890.12 prints as 234567890.12, its tenth digit dropped (as the"
          + " original behaves)")
  void negativeAndTenDigitBalancesPrintAsTheOriginalDoes(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4100000000000001", "TX00000000000001", "Card A Purchase",
                            "12.00"),
                        purchase("4200000000000001", "TX00000000000002", "Card B Purchase",
                            "14.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("4100000000000001", 61L, 61L),
                        card("4200000000000001", 62L, 62L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(61L, "-250.00"),
                        account(62L, "1234567890.12"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(61L, "Nora", "C", "Lane"),
                        customer(62L, "Owen", "D", "Reed"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.textStatement(1).balanceLine())
          .as(D6)
          .isEqualTo("Current Balance    :000000250.00-");
      check.assertThat(run.textStatement(2).balanceLine())
          .as(D6)
          .isEqualTo("Current Balance    :234567890.12");
      check.assertThat(run.htmlStatement(1).lines())
          .as(D6 + "; " + E4)
          .contains("<p>Current Balance    : 000000250.00-</p>");
      check.assertThat(run.htmlStatement(2).lines())
          .as(D6 + "; " + E4)
          .contains("<p>Current Balance    : 234567890.12 </p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with one $642.00 purchase described Grand Plaza Hotel Seattle, two nights, room
   * service and pool, 60 characters long.
   */
  @Test
  @DisplayName(
      "A 60-character description shows only its first 49 characters on the transaction line")
  void longDescriptionShowsItsFirst49Characters(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4700000000000001", "TX00000000000001",
                            "Grand Plaza Hotel Seattle, two nights, room service and pool",
                            "642.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("4700000000000001", 47L, 47L))),
                    RecordsContent.of(ACCTFILE, List.of(account(47L, "2000.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(47L, "Paul", "E", "Young"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.transaction(1).description())
          .as(D8)
          .isEqualTo("Grand Plaza Hotel Seattle, two nights, room servi");
      check.assertThat(statement.transaction(1).line())
          .as(D8 + "; " + D7)
          .isEqualTo(
              "TX00000000000001 Grand Plaza Hotel Seattle, two nights, room servi$      642.00");
      check.assertThat(run.htmlStatement(1).lines())
          .as(D8 + "; " + E4)
          .contains("<p>Grand Plaza Hotel Seattle, two nights, room servi</p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with one $4.75 purchase described SQ *COFFEE SHOP. */
  @Test
  @DisplayName(
      "Description SQ *COFFEE SHOP shows whole on the text line but as SQ in the HTML (as the"
          + " original behaves)")
  void htmlDescriptionStopsAtItsFirstAsterisk(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4800000000000001", "TX00000000000001", "SQ *COFFEE SHOP",
                            "4.75"))),
                    RecordsContent.of(XREFFILE, List.of(card("4800000000000001", 48L, 48L))),
                    RecordsContent.of(ACCTFILE, List.of(account(48L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(48L, "Rita", "F", "Stone"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.htmlStatement(1).lines()).as(E6).contains("<p>SQ </p>");
      check.assertThat(run.textStatement(1).transaction(1).line())
          .as(D7)
          .isEqualTo(
              "TX00000000000001 SQ *COFFEE SHOP                                  $        4.75");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Card 4300000000000001, with one purchase, names customer 7 and account 8. Customer 8, with
   * another name, and account 7, with another balance, are on file too.
   */
  @Test
  @DisplayName(
      "A card on customer 7 and account 8 shows customer 7's name and account 00000000008, not"
          + " those of 8 and 7")
  void statementTakesCustomerAndAccountByTheNumbersItsCardNames(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4300000000000001", "TX00000000000001", "Hardware Store",
                            "33.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("4300000000000001", 7L, 8L))),
                    RecordsContent.of(ACCTFILE, List.of(
                        account(7L, "700.00"),
                        account(8L, "800.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(7L, "Nina", "R", "Patel",
                            addressLine1("7 Seventh Avenue"), ficoScore(707L)),
                        customer(8L, "Oscar", "T", "Quinn",
                            addressLine1("8 Eighth Avenue"), ficoScore(808L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.nameLine()).as(A4).isEqualTo("Nina R Patel");
      check.assertThat(statement.addressLine1()).as(A4).isEqualTo("7 Seventh Avenue");
      check.assertThat(statement.accountIdLine())
          .as(A4 + "; " + D5)
          .isEqualTo("Account ID         :00000000008");
      check.assertThat(statement.balanceLine())
          .as(A4)
          .isEqualTo("Current Balance    :000000800.00");
      check.assertThat(statement.ficoScoreLine()).as(D5).isEqualTo("FICO Score         :707");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with one purchase, whose customer's first address line is Flat 2  Rose Court, with
   * two spaces, and second Old Town.
   */
  @Test
  @DisplayName(
      "Address line Flat 2  Rose Court prints whole on the text statement, double space and all")
  void addressLinesPrintAsHeldEvenWithADoubleSpace(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4900000000000001", "TX00000000000001", "Garden Centre",
                            "27.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("4900000000000001", 49L, 49L))),
                    RecordsContent.of(ACCTFILE, List.of(account(49L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(49L, "Sara", "H", "Turner",
                            addressLine1("Flat 2  Rose Court"), addressLine2("Old Town")))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.addressLine1()).as(D3).isEqualTo("Flat 2  Rose Court");
      check.assertThat(statement.addressLine2()).as(D3).isEqualTo("Old Town");
      check.assertThat(run.htmlStatement(1).lines()).as(E3).contains("<p>Flat 2  </p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with one purchase, on account 4567, whose customer has a FICO score of 820. */
  @Test
  @DisplayName(
      "Account 4567 shows as Account ID 00000004567 with FICO score 820 in the Basic Details")
  void accountNumberShowsElevenDigitsWithItsFicoScore(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("5100000000000001", "TX00000000000001", "Pharmacy", "16.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("5100000000000001", 51L, 4567L))),
                    RecordsContent.of(ACCTFILE, List.of(account(4567L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(51L, "Tom", "J", "Usher", ficoScore(820L)))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.accountIdLine())
          .as(D5)
          .isEqualTo("Account ID         :00000004567");
      check.assertThat(statement.ficoScoreLine()).as(D5).isEqualTo("FICO Score         :820");
      check.assertThat(run.htmlStatement(1).lines())
          .as(E4)
          .containsSubsequence(
              "<p>Account ID         : 00000004567         </p>",
              "<p>FICO Score         : 820                 </p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * Card 4000000000000002, with one purchase, on account 12345678901, which uses all eleven
   * digits.
   */
  @Test
  @DisplayName(
      "The HTML page for account 12345678901 is headed with that number, then Bank of XYZ, 410"
          + " Terry Ave N")
  void htmlStatementIsHeadedWithTheAccountNumberAndTheBank(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("4000000000000002", "TX00000000000001", "Bakery", "9.00"))),
                    RecordsContent.of(XREFFILE, List.of(
                        card("4000000000000002", 52L, 12345678901L))),
                    RecordsContent.of(ACCTFILE, List.of(account(12345678901L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(52L, "Uma", "L", "Vance"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.htmlStatement(1).lines())
          .as(E2)
          .containsSubsequence(
              "<h3>Statement for Account Number: 12345678901         </h3>",
              "<p style=\"font-size:16px\">Bank of XYZ</p>",
              "<p>410 Terry Ave N</p>",
              "<p>Seattle WA 99999</p>");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /**
   * One card with one purchase, whose customer is Mary Major, with no middle name, and whose
   * second address line is Unit 5  Block C, with two spaces.
   */
  @Test
  @DisplayName(
      "Mary Major, with no middle name, shows as Mary in the HTML statement (as the original"
          + " behaves)")
  void htmlNameAndAddressStopAtTheFirstDoubleSpace(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("5300000000000001", "TX00000000000001", "Florist", "22.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("5300000000000001", 53L, 53L))),
                    RecordsContent.of(ACCTFILE, List.of(account(53L, "300.00"))),
                    RecordsContent.of(CUSTFILE, List.of(
                        customer(53L, "Mary", NO_MIDDLE_NAME, "Major",
                            addressLine1("12 High Street"), addressLine2("Unit 5  Block C")))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.htmlStatement(1).lines())
          .as(E3)
          .containsSubsequence(
              "<p style=\"font-size:16px\">Mary  </p>",
              "<p>12 High Street  </p>",
              "<p>Unit 5  </p>");
      StatementRun.TextStatement statement = run.textStatement(1);
      check.assertThat(statement.nameLine()).as(D2).isEqualTo("Mary  Major");
      check.assertThat(statement.addressLine2()).as(D3).isEqualTo("Unit 5  Block C");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with one credit of $50.00, on an account with a balance of $75.25. */
  @Test
  @DisplayName("A $50.00 credit shows as 50.00- in the HTML statement, as on the text line")
  void htmlShowsACreditAsTheTextStatementPrintsIt(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        credit("5400000000000001", "TX00000000000001", "Payment Credit",
                            "-50.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("5400000000000001", 54L, 54L))),
                    RecordsContent.of(ACCTFILE, List.of(account(54L, "75.25"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(54L, "Vera", "M", "White"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      check.assertThat(run.htmlStatement(1).lines())
          .as(E4 + "; " + D9)
          .containsSubsequence(
              "<p>Current Balance    : 000000075.25 </p>",
              "<p>TX00000000000001</p>",
              "<p>Payment Credit                                   </p>",
              "<p>       50.00-</p>");
      check.assertThat(run.textStatement(1).transaction(1).amount()).as(D9).isEqualTo("50.00-");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }

  /** One card with purchases of $20.00 and $30.00, on an account with a balance of $1,000.00. */
  @Test
  @DisplayName(
      "Purchases of $20.00 and $30.00 total $50.00 on the text statement, and the HTML shows no"
          + " total (as the original behaves)")
  void htmlStatementShowsNoTotal(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = withTiotParameters(
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-02-20T12:00:00Z"))
            .initialState(
                State.of(
                    RecordsContent.of(TRNXFILE, List.of(
                        purchase("5500000000000001", "TX00000000000001", "Lunch", "20.00"),
                        purchase("5500000000000001", "TX00000000000002", "Dinner", "30.00"))),
                    RecordsContent.of(XREFFILE, List.of(card("5500000000000001", 55L, 55L))),
                    RecordsContent.of(ACCTFILE, List.of(account(55L, "1000.00"))),
                    RecordsContent.of(CUSTFILE, List.of(customer(55L, "Will", "N", "Xavier"))),
                    Absent.of(STMTFILE),
                    Absent.of(HTMLFILE)))
            .observe(ObservationRequest.records(STMTFILE))
            .observe(ObservationRequest.records(HTMLFILE))
            .observe(ObservationRequest.coverage()));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(StatementRun::of, (run, check) -> {
      StatementRun.HtmlStatement page = run.htmlStatement(1);
      check.assertThat(page.text()).as(E5).doesNotContain("Total").doesNotContain("50.00");
      check.assertThat(page.lines())
          .as(E4)
          .containsSubsequence("<p>       20.00 </p>", "<p>       30.00 </p>");
      check.assertThat(run.textStatement(1).total()).as(C1).isEqualTo("50.00");
      check.assertThat(run.returnCode()).as(A5).isZero();
    });

    runs.outputsMatch(same -> same
        .records(STMTFILE, ComparisonPolicy.recordsChanged())
        .records(HTMLFILE, ComparisonPolicy.recordsChanged())
        .exitCodes()
        .console());
  }
}
