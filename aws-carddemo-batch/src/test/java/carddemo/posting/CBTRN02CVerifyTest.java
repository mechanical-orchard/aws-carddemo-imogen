package carddemo.posting;

import static carddemo.posting.Cbtrn02cRules.*;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import carddemo.programs.BothRuns;
import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamOutputMode;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.MaskRange;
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
 * Runs the original COBOL program CBTRN02C (step 15 of the POSTTRAN job), compiled and run off the
 * mainframe, and the Java on the same input, states what each case shows, and compares the two
 * runs.
 */
@Tag("mobuild")
class CBTRN02CVerifyTest {

  // --- Dataset NameRefs -------------------------------------------------------

  static final NameRef<FlatFile> DALYTRAN = NameRef.of("DALYTRAN", FlatFile.class);
  static final NameRef<VsamFile> TRANFILE = NameRef.of("TRANFILE", VsamFile.class);
  static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
  static final NameRef<FlatFile> DALYREJS = NameRef.of("DALYREJS", FlatFile.class);
  static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
  static final NameRef<VsamFile> TCATBALF = NameRef.of("TCATBALF", VsamFile.class);

  // --- VSAM cluster definitions -----------------------------------------------

  // TRANFILE: primary key = FD-TRANS-ID (16 bytes) at offset 0; record 350 bytes.
  // Opened OUTPUT — program writes new records.
  private static final VsamClusterDefinition TRANFILE_CLUSTER =
      VsamClusterDefinition.builder("TRANFILEIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // XREFFILE: primary key = FD-XREF-CARD-NUM (16 bytes) at offset 0; record 50 bytes.
  // Program reads by primary key (card number from DALYTRAN-CARD-NUM).
  private static final VsamClusterDefinition XREFFILE_CLUSTER =
      VsamClusterDefinition.builder("XREFIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // ACCTFILE: primary key = FD-ACCT-ID (11 bytes, PIC 9(11) DISPLAY) at offset 0; record 300 bytes.
  // Opened I-O: program reads accounts and rewrites them with updated balances.
  private static final VsamClusterDefinition ACCTFILE_CLUSTER =
      VsamClusterDefinition.builder("ACCTIDX")
          .primaryKey("pk", 0, 11)
          .build();

  // TCATBALF: primary key = FD-TRAN-CAT-KEY (11+2+4=17 bytes) at offset 0; record 50 bytes.
  // Opened I-O: program reads and rewrites or creates category balance records.
  private static final VsamClusterDefinition TCATBALF_CLUSTER =
      VsamClusterDefinition.builder("TCATBALIDX")
          .primaryKey("pk", 0, 17)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(DALYTRAN, Disposition.INPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.DALYTRAN.PS", Codecs.fixed(350)))
        // ACCESS MODE IS RANDOM, OPEN OUTPUT: records are written by key in any order.
        .bind(TRANFILE, Disposition.OUTPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", TRANFILE_CLUSTER)
                .withOutputMode(VsamOutputMode.KEYED))
        .bind(XREFFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", XREFFILE_CLUSTER))
        .bind(DALYREJS, Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.DALYREJS(+1)", Codecs.fixed(430)))
        .bind(ACCTFILE, Disposition.IO,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", ACCTFILE_CLUSTER))
        .bind(TCATBALF, Disposition.IO,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TCATBALF.VSAM.KSDS", TCATBALF_CLUSTER))
        .build();
  }

  // Clock pinned to 2024-01-15T00:00:00Z — the same TRAN-PROC-TS in both runs.
  private static final Instant FIXED_CLOCK = Instant.parse("2024-01-15T00:00:00Z");

  // FILLER in TRAN-CAT-BAL-RECORD: offset 28, length 22. The program never sets it, so a newly
  // written record carries whatever the record area held before; it is left out of the comparison.
  private static final MaskRange TCATBAL_FILLER = MaskRange.of(28, 22);

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBTRN02C", TransactionPosting::new, plan, tmp, info);
  }

  // --- Input records ----------------------------------------------------------

  private static final String DAILY_FILE_TIME = "2024-01-10-00.00.00.000000";

  /** A record of a keyed file, under the key found at the given place in it. */
  private static RecordsChanged.Record keyed(byte[] image, int keyOffset, int keyLength) {
    return new RecordsChanged.Record(
        Arrays.copyOfRange(image, keyOffset, keyOffset + keyLength), image);
  }

  /** A daily transaction of type CR, category 1, dated 2024-01-10. */
  private static byte[] transaction(String id, String card, String amount) {
    return transaction(id, card, "CR", 1, amount);
  }

  /** A daily transaction dated 2024-01-10, from the same merchant in every case. */
  private static byte[] transaction(
      String id, String card, String type, int category, String amount) {
    TransactionLayout t = new TransactionLayout();
    t.id().set(id);
    t.typeCode().set(type);
    t.categoryCode().set(BigInteger.valueOf(category));
    t.source().set("ONLINE    ");
    t.description().set("TEST TRANSACTION");
    t.amount().set(new BigDecimal(amount));
    t.merchantId().set(BigInteger.valueOf(100000001L));
    t.merchantName().set("TEST MERCHANT");
    t.merchantCity().set("NEW YORK");
    t.merchantZip().set("10001     ");
    t.cardNumber().set(card);
    t.originTimestamp().set(DAILY_FILE_TIME);
    t.processingTimestamp().set(DAILY_FILE_TIME);
    return t.getBytes();
  }

  /** The cross-reference record linking a card to its customer and account. */
  private static RecordsChanged.Record cardOnAccount(String card, long customer, long account) {
    CardCrossReferenceLayout x = new CardCrossReferenceLayout();
    x.cardNumber().set(card);
    x.customerNumber().set(BigInteger.valueOf(customer));
    x.accountNumber().set(BigInteger.valueOf(account));
    return keyed(x.getBytes(), 0, 16);
  }

  /** An active account with a balance of 1,000.00, opened on 2020-01-01. */
  private static RecordsChanged.Record account(
      long id, String creditLimit, String cycleCredit, String cycleDebit, String expires) {
    return account(id, creditLimit, cycleCredit, cycleDebit, expires, unchanged -> {});
  }

  /** The same account, with one more change made to it before it goes into the file. */
  private static RecordsChanged.Record account(
      long id, String creditLimit, String cycleCredit, String cycleDebit, String expires,
      Consumer<AccountLayout> change) {
    AccountLayout a = new AccountLayout();
    a.accountNumber().set(BigInteger.valueOf(id));
    a.activeStatus().set("Y");
    a.currentBalance().set(new BigDecimal("1000.00"));
    a.creditLimit().set(new BigDecimal(creditLimit));
    a.cashCreditLimit().set(new BigDecimal("2000.00"));
    a.openDate().set("2020-01-01");
    a.expirationDate().set(expires);
    a.reissueDate().set("2023-06-15");
    a.cycleCredit().set(new BigDecimal(cycleCredit));
    a.cycleDebit().set(new BigDecimal(cycleDebit));
    a.zipCode().set("10001     ");
    a.disclosureGroup().set("GRP001    ");
    change.accept(a);
    return keyed(a.getBytes(), 0, 11);
  }

  /** The balance an account already holds for one transaction type and category. */
  private static RecordsChanged.Record categoryBalance(
      long account, String type, int category, String balance) {
    CategoryBalanceLayout c = new CategoryBalanceLayout();
    c.key().accountNumber().set(BigInteger.valueOf(account));
    c.key().typeCode().set(type);
    c.key().categoryCode().set(BigInteger.valueOf(category));
    c.amount().set(new BigDecimal(balance));
    return keyed(c.getBytes(), 0, 17);
  }

  // --- An empty daily file ----------------------------------------------------

  /** An empty daily file; the cross-reference, account and category balance files are empty too. */
  @Test
  @DisplayName(
      "An empty daily file posts nothing and prints 000000000 transactions processed and"
          + " 000000000 rejected")
  void emptyDailyFilePrintsZeroTotals(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(DALYTRAN, List.of()),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.printedLines())
          .as(G1)
          .containsExactly(
              PostingRun.START,
              "TRANSACTIONS PROCESSED :000000000",
              "TRANSACTIONS REJECTED  :000000000",
              PostingRun.END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // ---------------------------------------------------------------------------
  // Posting, rejections and missing files
  // ---------------------------------------------------------------------------

  /**
   * One transaction of 100.00 on card 4000000000000001, whose account has a balance of 1,000.00, a
   * cycle credit of 100.00, a cycle debit of 0.00 and no category balance yet.
   */
  @Test
  @DisplayName("A 100.00 transaction takes the account's balance from 1,000.00 to 1,100.00")
  void positiveAmountIsAddedToTheAccountBalance(@TempDir Path tmp, TestInfo info) throws Exception {
    // Card 4000000000000001 → account 10000000001
    RecordsChanged.Record xref = cardOnAccount("4000000000000001", 100000001L, 10000000001L);

    // Account with ample credit limit and future expiration
    RecordsChanged.Record acct = account(10000000001L, "5000.00", "100.00", "0.00", "2025-12-31");

    // One transaction of 100.00 dated 2024-01-10, before the expiry:
    // 100.00 - 0.00 + 100.00 = 200.00 is within the 5,000.00 limit
    byte[] tran = transaction("0001000000000001", "4000000000000001", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      PostingRun.Account account = run.account(10000000001L);
      check.assertThat(account.currentBalance()).as(D1).isEqualByComparingTo("1100.00");
      check.assertThat(account.cycleCredit()).as(D2).isEqualByComparingTo("200.00");
      check.assertThat(account.cycleDebit()).as(D2).isEqualByComparingTo("0.00");
      check.assertThat(run.categoryBalances()).as(D4).hasSize(1);
      check.assertThat(run.categoryBalance(10000000001L, "CR", 1).balance())
          .as(D4)
          .isEqualByComparingTo("100.00");
      check.assertThat(run.postedIds()).as(C1).containsExactly("0001000000000001");
      check.assertThat(run.postedTransaction("0001000000000001").dailyFields())
          .as(C1)
          .usingRecursiveComparison()
          .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
          .isEqualTo(
              new PostingRun.DailyFields(
                  "0001000000000001",
                  "CR",
                  1,
                  "ONLINE",
                  "TEST TRANSACTION",
                  new BigDecimal("100.00"),
                  100000001L,
                  "TEST MERCHANT",
                  "NEW YORK",
                  "10001",
                  "4000000000000001",
                  "2024-01-10-00.00.00.000000"));
      check.assertThat(run.postedTransaction("0001000000000001").processedAt())
          .as(C2)
          .isEqualTo("2024-01-15-00.00.00.000000");
      check.assertThat(run.printedLines())
          .as(G2)
          .contains("TCATBAL record not found for key : 10000000001CR0001.. Creating.");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of -50.00 on an account with a balance of 1,000.00, a cycle credit of 100.00
   * and a cycle debit of 0.00, which already holds a category balance of 200.00 for its type and
   * category.
   */
  @Test
  @DisplayName("A -50.00 transaction makes the cycle debit -50.00 and leaves the cycle credit at 100.00")
  void negativeAmountGoesToTheCycleDebit(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record xref = cardOnAccount("4000000000000001", 100000001L, 10000000001L);

    RecordsChanged.Record acct = account(10000000001L, "5000.00", "100.00", "0.00", "2025-12-31");

    // A negative amount, a refund: 100.00 - 0.00 + (-50.00) = 50.00 is within the 5,000.00 limit
    byte[] tran = transaction("0001000000000002", "4000000000000001", "-50.00");

    // The account already holds a balance for type CR, category 1
    RecordsChanged.Record held = categoryBalance(10000000001L, "CR", 1, "200.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of(held))))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      PostingRun.Account account = run.account(10000000001L);
      check.assertThat(account.cycleDebit()).as(D2).isEqualByComparingTo("-50.00");
      check.assertThat(account.cycleCredit()).as(D2).isEqualByComparingTo("100.00");
      check.assertThat(account.currentBalance()).as(D1).isEqualByComparingTo("950.00");
      check.assertThat(run.categoryBalance(10000000001L, "CR", 1).balance())
          .as(D4)
          .isEqualByComparingTo("150.00");
      check.assertThat(run.printedLines())
          .as(G2)
          .doesNotContain("TCATBAL record not found for key : 10000000001CR0001.. Creating.");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 on card 9999999999999999, while the cross-reference and account files
   * are empty.
   */
  @Test
  @DisplayName(
      "A transaction on unknown card 9999999999999999 goes to the rejects file as it came, then"
          + " reason 0100")
  void rejectedTransactionIsWrittenWithItsReason(@TempDir Path tmp, TestInfo info) throws Exception {
    // The card is not in the cross-reference file
    byte[] tran = transaction("0001000000000003", "9999999999999999", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejectedIds()).as(E1).containsExactly("0001000000000003");
      PostingRun.Reject reject = run.reject(1);
      check.assertThat(reject.cardNumber()).as(E1).isEqualTo("9999999999999999");
      check.assertThat(reject.trailer()).as(E1).isEqualTo("0100INVALID CARD NUMBER FOUND");
      check.assertThat(reject.reasonCode()).as(B1).isEqualTo(100);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 on card 4000000000000002, which the cross-reference file links to
   * account 10000000002, while the account file is empty.
   */
  @Test
  @DisplayName(
      "A card linked to account 10000000002, which the account file does not hold, is rejected"
          + " with reason 101")
  void cardOfAMissingAccountIsRejected(@TempDir Path tmp, TestInfo info) throws Exception {
    // Card 4000000000000002 → account 10000000002, which is not in the account file
    RecordsChanged.Record xref = cardOnAccount("4000000000000002", 100000002L, 10000000002L);

    byte[] tran = transaction("0001000000000004", "4000000000000002", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejects()).as(B2).hasSize(1);
      PostingRun.Reject reject = run.reject(1);
      check.assertThat(reject.reasonCode()).as(B2).isEqualTo(101);
      check.assertThat(reject.reasonDescription()).as(B2).isEqualTo("ACCOUNT RECORD NOT FOUND");
      check.assertThat(reject.transactionId()).as(E1).isEqualTo("0001000000000004");
      check.assertThat(reject.cardNumber()).as(E1).isEqualTo("4000000000000002");
      check.assertThat(reject.trailer()).as(E1).isEqualTo("0101ACCOUNT RECORD NOT FOUND");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 on an account with a credit limit of 100.00, a cycle credit of 50.00,
   * a cycle debit of 0.00 and an expiry date after the transaction's.
   */
  @Test
  @DisplayName(
      "A 100.00 transaction on a cycle credit of 50.00 makes 150.00, over the 100.00 limit, and"
          + " is rejected with 102")
  void transactionOverTheCreditLimitIsRejected(@TempDir Path tmp, TestInfo info) throws Exception {
    // 50.00 - 0.00 + 100.00 = 150.00 is over the 100.00 limit;
    // the expiry date is after the transaction's, so the limit is the only reason
    RecordsChanged.Record xref = cardOnAccount("4000000000000003", 100000003L, 10000000003L);

    RecordsChanged.Record acct = account(10000000003L, "100.00", "50.00", "0.00", "2025-12-31");

    byte[] tran = transaction("0001000000000005", "4000000000000003", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejectedIds()).as(B3).containsExactly("0001000000000005");
      PostingRun.Reject reject = run.reject(1);
      check.assertThat(reject.reasonCode()).as(B3).isEqualTo(102);
      check.assertThat(reject.reasonDescription()).as(B3).isEqualTo("OVERLIMIT TRANSACTION");
      check.assertThat(run.postedTransactions()).as(B3).isEmpty();
      PostingRun.Account account = run.account(10000000003L);
      check.assertThat(account.currentBalance()).as(A1).isEqualByComparingTo("1000.00");
      check.assertThat(account.cycleCredit()).as(A1).isEqualByComparingTo("50.00");
      check.assertThat(run.categoryBalances()).as(A1).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 dated 2024-01-10 on an account that expired on 2024-01-09, with a
   * credit limit of 5,000.00, a cycle credit of 100.00 and a cycle debit of 0.00.
   */
  @Test
  @DisplayName(
      "A transaction dated 2024-01-10 on an account that expired on 2024-01-09 is rejected with"
          + " reason 103")
  void transactionAfterTheAccountExpiryIsRejected(@TempDir Path tmp, TestInfo info) throws Exception {
    // The account expired on 2024-01-09, the day before the transaction's date, 2024-01-10;
    // 100.00 - 0.00 + 100.00 = 200.00 is within the 5,000.00 limit, so the expiry is the only
    // reason
    RecordsChanged.Record xref = cardOnAccount("4000000000000004", 100000004L, 10000000004L);

    RecordsChanged.Record acct = account(10000000004L, "5000.00", "100.00", "0.00", "2024-01-09");

    byte[] tran = transaction("0001000000000006", "4000000000000004", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejectedIds()).as(B6).containsExactly("0001000000000006");
      PostingRun.Reject reject = run.reject(1);
      check.assertThat(reject.reasonCode()).as(B6).isEqualTo(103);
      check.assertThat(reject.reasonDescription())
          .as(B6)
          .isEqualTo("TRANSACTION RECEIVED AFTER ACCT EXPIRATION");
      check.assertThat(run.postedIds()).as(B6).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /** No daily file at all; the other input files are there, and empty. */
  @Test
  @DisplayName("Without the daily file DALYTRAN the run is canceled with ERROR OPENING DALYTRAN and no totals")
  void missingDailyFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // Opening the missing daily file fails, and the run is canceled
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    Absent.of(DALYTRAN),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(G3)
          .containsSubsequence(PostingRun.START, "ERROR OPENING DALYTRAN", PostingRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F1)
          .noneMatch(line -> line.startsWith("TRANSACTIONS "))
          .doesNotContain(PostingRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * No cross-reference file at all; the daily, account and category balance files are there, and
   * empty.
   */
  @Test
  @DisplayName(
      "Without the cross-reference file XREFFILE the run is canceled with ERROR OPENING CROSS"
          + " REF FILE")
  void missingCrossReferenceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // The daily and transaction files open; opening the missing cross-reference file fails
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(DALYTRAN, List.of()),
                    Absent.of(TRANFILE),
                    Absent.of(XREFFILE),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(G3)
          .containsSubsequence("ERROR OPENING CROSS REF FILE", PostingRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F1)
          .noneMatch(line -> line.startsWith("TRANSACTIONS "))
          .doesNotContain(PostingRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * No account file at all; the daily, cross-reference and category balance files are there, and
   * empty.
   */
  @Test
  @DisplayName(
      "Without the account file ACCTFILE the run is canceled with ERROR OPENING ACCOUNT MASTER"
          + " FILE")
  void missingAccountFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // The four files opened before it open; opening the missing account file fails
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(DALYTRAN, List.of()),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    Absent.of(ACCTFILE),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(G3)
          .containsSubsequence("ERROR OPENING ACCOUNT MASTER FILE", PostingRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F1)
          .noneMatch(line -> line.startsWith("TRANSACTIONS "))
          .doesNotContain(PostingRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * No category balance file at all; the daily, cross-reference and account files are there, and
   * empty.
   */
  @Test
  @DisplayName(
      "Without the category balance file TCATBALF the run is canceled with ERROR OPENING"
          + " TRANSACTION BALANCE FILE")
  void missingCategoryBalanceFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // The five files opened before it open; opening the missing category balance file fails
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(DALYTRAN, List.of()),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(TCATBALF)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(G3)
          .containsSubsequence("ERROR OPENING TRANSACTION BALANCE FILE", PostingRun.ABENDING);
      check.assertThat(run.printedLines())
          .as(F1)
          .noneMatch(line -> line.startsWith("TRANSACTIONS "))
          .doesNotContain(PostingRun.END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // ---------------------------------------------------------------------------
  // A repeated id, values exactly at a limit, and the return code after rejections
  // ---------------------------------------------------------------------------

  /**
   * Two transactions on card 4000000000000001, of 50.00 and then 30.00, both with id
   * 0001000000000001, on an account with room for both under its limit.
   */
  @Test
  @DisplayName(
      "A second transaction reusing id 0001000000000001, which the run has already posted,"
          + " cancels the run with no totals")
  void repeatedTransactionIdCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    // Card 4000000000000001 is linked to account 10000000001; both transactions share one id.
    // The first is posted; writing the second to the transaction file fails, and the run is
    // canceled.
    RecordsChanged.Record xref = cardOnAccount("4000000000000001", 100000001L, 10000000001L);

    RecordsChanged.Record acct = account(10000000001L, "5000.00", "100.00", "0.00", "2025-12-31");

    // Both records carry the same transaction id; only the amounts differ.
    byte[] tran1 = transaction("0001000000000001", "4000000000000001", "50.00");
    byte[] tran2 = transaction("0001000000000001", "4000000000000001", "30.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN,
                        List.of(tran1, tran2)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F2).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(F2)
          .noneMatch(line -> line.startsWith("TRANSACTIONS "))
          .doesNotContain(PostingRun.END);
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "TCATBAL record not found for key : 10000000001CR0001.. Creating.",
              "ERROR WRITING TO TRANSACTION FILE");
      check.assertThat(run.printedLines())
          .as(G3)
          .containsSubsequence("ERROR WRITING TO TRANSACTION FILE", PostingRun.ABENDING);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Two transactions of 100.00: the first on card 9999999999999991, which the cross-reference file
   * does not hold, the second on card 4000000000000011, whose account has room under its limit.
   */
  @Test
  @DisplayName(
      "After rejecting 0001000000000010 for its unknown card, the run goes on and posts"
          + " 0001000000000011")
  void runGoesOnAfterARejection(@TempDir Path tmp, TestInfo info) throws Exception {
    // The first daily record's card is not in the cross-reference file, so it is rejected with
    // reason 100; the second's card is known, so it is posted
    RecordsChanged.Record xref = cardOnAccount("4000000000000011", 100000011L, 10000000011L);

    RecordsChanged.Record acct = account(10000000011L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] badTran = transaction("0001000000000010", "9999999999999991", "100.00");
    byte[] goodTran = transaction("0001000000000011", "4000000000000011", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN,
                        List.of(badTran, goodTran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.postedIds()).as(A1).containsExactly("0001000000000011");
      check.assertThat(run.rejectedIds()).as(A1).containsExactly("0001000000000010");
      check.assertThat(run.printedLines())
          .as(A2)
          .contains("TRANSACTIONS PROCESSED :000000002", "TRANSACTIONS REJECTED  :000000001");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 on an account with a credit limit of 200.00, a cycle credit of
   * 100.00, a cycle debit of 0.00 and an expiry date after the transaction's.
   */
  @Test
  @DisplayName(
      "A 100.00 transaction on a cycle credit of 100.00 reaches the 200.00 limit exactly and is"
          + " posted")
  void transactionReachingTheLimitExactlyIsPosted(@TempDir Path tmp, TestInfo info) throws Exception {
    // 100.00 - 0.00 + 100.00 = 200.00 equals the 200.00 limit, which passes
    RecordsChanged.Record xref = cardOnAccount("4000000000000020", 100000020L, 10000000020L);

    RecordsChanged.Record acct = account(10000000020L, "200.00", "100.00", "0.00", "2025-12-31");

    byte[] tran = transaction("0001000000000020", "4000000000000020", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.postedIds()).as(B3).containsExactly("0001000000000020");
      check.assertThat(run.rejects()).as(B3).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 dated 2024-01-10 on an account that expires on 2024-01-10, with a
   * credit limit of 5,000.00, a cycle credit of 100.00 and a cycle debit of 0.00.
   */
  @Test
  @DisplayName("A transaction dated 2024-01-10 on an account expiring that same day is posted")
  void transactionOnTheExpiryDayIsPosted(@TempDir Path tmp, TestInfo info) throws Exception {
    // The account expires on 2024-01-10, the transaction's own date, which is not after it;
    // 100.00 - 0.00 + 100.00 = 200.00 is within the 5,000.00 limit
    RecordsChanged.Record xref = cardOnAccount("4000000000000021", 100000021L, 10000000021L);

    RecordsChanged.Record acct = account(10000000021L, "5000.00", "100.00", "0.00", "2024-01-10");

    byte[] tran = transaction("0001000000000021", "4000000000000021", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.postedIds()).as(B6).containsExactly("0001000000000021");
      check.assertThat(run.rejects()).as(B6).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 0.00 on card 4000000000000022, whose account has a credit limit of
   * 5,000.00, a cycle credit of 100.00 and a cycle debit of 0.00.
   */
  @Test
  @DisplayName("A transaction of 0.00 is posted like any other and written with amount 0.00")
  void zeroAmountTransactionIsPosted(@TempDir Path tmp, TestInfo info) throws Exception {
    // 100.00 - 0.00 + 0.00 = 100.00 is within the 5,000.00 limit; an amount of zero counts as a
    // credit, not a debit
    RecordsChanged.Record xref = cardOnAccount("4000000000000022", 100000022L, 10000000022L);

    RecordsChanged.Record acct = account(10000000022L, "5000.00", "100.00", "0.00", "2025-12-31");

    byte[] tran = transaction("0001000000000022", "4000000000000022", "0.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.postedIds()).as(C1).containsExactly("0001000000000022");
      PostingRun.PostedTransaction posted = run.postedTransaction("0001000000000022");
      check.assertThat(posted.typeCode()).as(C1).isEqualTo("CR");
      check.assertThat(posted.categoryCode()).as(C1).isEqualTo(1);
      check.assertThat(posted.amount()).as(C1).isEqualByComparingTo("0.00");
      check.assertThat(posted.cardNumber()).as(C1).isEqualTo("4000000000000022");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * Three transactions, ids 0001000000000030 to 0001000000000032 in that order, each on a card the
   * empty cross-reference file does not hold.
   */
  @Test
  @DisplayName("Three rejected transactions end the run with return code 4, not 3")
  void threeRejectionsEndTheRunWithReturnCodeFour(@TempDir Path tmp, TestInfo info) throws Exception {
    // All three cards are unknown, so all three transactions are rejected
    byte[] t1 = transaction("0001000000000030", "9999999999999901", "100.00");
    byte[] t2 = transaction("0001000000000031", "9999999999999902", "200.00");
    byte[] t3 = transaction("0001000000000032", "9999999999999903", "DR", 2, "50.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN,
                        List.of(t1, t2, t3)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.printedLines())
          .as(A2)
          .contains("TRANSACTIONS PROCESSED :000000003", "TRANSACTIONS REJECTED  :000000003");
      check.assertThat(run.printedLines())
          .as(G1)
          .containsExactly(
              PostingRun.START,
              "TRANSACTIONS PROCESSED :000000003",
              "TRANSACTIONS REJECTED  :000000003",
              PostingRun.END);
      check.assertThat(run.rejectedIds())
          .as(E2)
          .containsExactly("0001000000000030", "0001000000000031", "0001000000000032");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // ---------------------------------------------------------------------------
  // Two reasons to reject at once, and category balances
  // ---------------------------------------------------------------------------

  /**
   * One transaction of 100.00, dated 2024-01-10, on an account with a cycle credit of 50.00 and a
   * limit of 100.00 that expired on 2024-01-09: it fails both the limit and the expiry check.
   */
  @Test
  @DisplayName("A transaction both over the limit and after expiry is rejected for the expiry alone, 103 (as the original behaves)")
  void overLimitAndExpiredIsRejectedForTheExpiryAlone(@TempDir Path tmp, TestInfo info) throws Exception {
    // Over the limit: 50.00 - 0.00 + 100.00 = 150.00, more than 100.00
    // After the expiry: the account expired on 2024-01-09, the transaction is dated 2024-01-10
    RecordsChanged.Record xref = cardOnAccount("4000000000000040", 100000040L, 10000000040L);

    RecordsChanged.Record acct = account(10000000040L, "100.00", "50.00", "0.00", "2024-01-09");

    byte[] tran = transaction("0001000000000040", "4000000000000040", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejectedIds()).as(B5).containsExactly("0001000000000040");
      PostingRun.Reject reject = run.reject(1);
      check.assertThat(reject.reasonCode()).as(B5).isEqualTo(103);
      check.assertThat(reject.reasonDescription())
          .as(B5)
          .isEqualTo("TRANSACTION RECEIVED AFTER ACCT EXPIRATION");
      check.assertThat(run.postedIds()).as(B5).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 75.00 with type DR and category 2 on an account with a cycle credit and a
   * cycle debit of 0.00, while the category balance file is empty.
   */
  @Test
  @DisplayName(
      "A first DR transaction of category 2 prints TCATBAL record not found for key :"
          + " 10000000041DR0002.. Creating.")
  void newCategoryBalanceIsAnnouncedWithItsKey(@TempDir Path tmp, TestInfo info) throws Exception {
    // Type code DR and category 2, with no category balance yet, so one is created; the amount
    // is positive, so it goes to the cycle credit
    RecordsChanged.Record xref = cardOnAccount("4000000000000041", 100000041L, 10000000041L);

    RecordsChanged.Record acct = account(10000000041L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] tran = transaction("0001000000000041", "4000000000000041", "DR", 2, "75.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.printedLines())
          .as(G2)
          .contains("TCATBAL record not found for key : 10000000041DR0002.. Creating.");
      check.assertThat(run.categoryBalances())
          .as(D3)
          .extracting(
              PostingRun.CategoryBalance::accountId,
              PostingRun.CategoryBalance::typeCode,
              PostingRun.CategoryBalance::categoryCode)
          .containsExactly(tuple(10000000041L, "DR", 2));
      check.assertThat(run.categoryBalance(10000000041L, "DR", 2).balance())
          .as(D4)
          .isEqualByComparingTo("75.00");
      PostingRun.Account account = run.account(10000000041L);
      check.assertThat(account.cycleCredit()).as(D2).isEqualByComparingTo("75.00");
      check.assertThat(account.cycleDebit()).as(D2).isEqualByComparingTo("0.00");
      check.assertThat(run.postedIds()).as(C1).containsExactly("0001000000000041");
      PostingRun.PostedTransaction posted = run.postedTransaction("0001000000000041");
      check.assertThat(posted.typeCode()).as(C1).isEqualTo("DR");
      check.assertThat(posted.categoryCode()).as(C1).isEqualTo(2);
      check.assertThat(posted.amount()).as(C1).isEqualByComparingTo("75.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * Two transactions of type CR and category 1, 60.00 then 40.00, on one account with a balance
   * of 1,000.00, a cycle credit and a cycle debit of 0.00, while the category balance file is empty.
   */
  @Test
  @DisplayName(
      "Transactions of 60.00 then 40.00 in one category leave its balance at 100.00, not 40.00")
  void twoTransactionsInOneCategoryAddUp(@TempDir Path tmp, TestInfo info) throws Exception {
    // Two valid transactions to the same account, type CR, category 1, no category balance yet.
    // The first creates the category balance at 60.00, the second adds 40.00 to it: 100.00
    RecordsChanged.Record xref = cardOnAccount("4000000000000050", 100000050L, 10000000050L);

    RecordsChanged.Record acct = account(10000000050L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] tran1 = transaction("0001000000000050", "4000000000000050", "60.00");
    byte[] tran2 = transaction("0001000000000051", "4000000000000050", "40.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran1, tran2)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.categoryBalances()).as(D4).hasSize(1);
      check.assertThat(run.categoryBalance(10000000050L, "CR", 1).balance())
          .as(D4)
          .isEqualByComparingTo("100.00");
      PostingRun.Account account = run.account(10000000050L);
      check.assertThat(account.currentBalance()).as(D1).isEqualByComparingTo("1100.00");
      check.assertThat(account.cycleCredit()).as(D2).isEqualByComparingTo("100.00");
      check.assertThat(account.cycleDebit()).as(D2).isEqualByComparingTo("0.00");
      check.assertThat(run.printedLines())
          .as(G2)
          .containsOnlyOnce("TCATBAL record not found for key : 10000000050CR0001.. Creating.");
      check.assertThat(run.postedTransactions())
          .as(C2)
          .extracting(PostingRun.PostedTransaction::processedAt)
          .containsExactly("2024-01-15-00.00.00.000000", "2024-01-15-00.00.00.000000");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // --- Order of the daily file --------------------------------------------------

  /**
   * Two valid transactions on one account, the daily file holding 0001000000000062 before
   * 0001000000000061.
   */
  @Test
  @DisplayName(
      "Daily transactions 0001000000000062 then 0001000000000061 are both posted, and filed 61"
          + " first")
  void transactionsOutOfIdOrderAreBothPosted(@TempDir Path tmp, TestInfo info) throws Exception {
    // Two valid transactions for one account; the second has the lower transaction id.
    RecordsChanged.Record xref = cardOnAccount("4000000000000060", 100000060L, 10000000060L);

    RecordsChanged.Record acct = account(10000000060L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] higherId = transaction("0001000000000062", "4000000000000060", "60.00");
    byte[] lowerId = transaction("0001000000000061", "4000000000000060", "40.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(higherId, lowerId)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.postedIds())
          .as(C3)
          .containsExactly("0001000000000061", "0001000000000062");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * Three transactions in descending id order, 0001000000000073, 0001000000000072 and
   * 0001000000000071; the middle one is on card 9999999999999992, which the cross-reference file
   * does not hold.
   */
  @Test
  @DisplayName(
      "Three daily transactions, one of them rejected, print 000000003 processed and 000000001"
          + " rejected")
  void processedTotalCountsRejectedTransactionsToo(@TempDir Path tmp, TestInfo info) throws Exception {
    // Three transactions in descending id order: valid, unknown card (rejected), valid.
    RecordsChanged.Record xref = cardOnAccount("4000000000000070", 100000070L, 10000000070L);

    RecordsChanged.Record acct = account(10000000070L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] first = transaction("0001000000000073", "4000000000000070", "30.00");
    byte[] unknownCard = transaction("0001000000000072", "9999999999999992", "20.00");
    byte[] last = transaction("0001000000000071", "4000000000000070", "10.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(first, unknownCard, last)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.printedLines())
          .as(A2)
          .contains("TRANSACTIONS PROCESSED :000000003", "TRANSACTIONS REJECTED  :000000001");
      check.assertThat(run.postedIds())
          .as(A1 + "; " + C3)
          .containsExactly("0001000000000071", "0001000000000073");
      check.assertThat(run.rejectedIds()).as(A1).containsExactly("0001000000000072");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // --- Credit-limit check with a cycle debit that is not zero ------------------

  /**
   * An account with a balance of 1,000.00, a cycle credit of 100.00, a cycle debit of -150.00 and
   * a limit of 300.00 receives a transaction of 100.00, then one of 50.00.
   */
  @Test
  @DisplayName(
      "A cycle debit of -150.00 makes a 100.00 transaction count as 350.00 against a 300.00 limit"
          + " (as the original behaves)")
  void earlierPaymentsCountTowardTheCreditLimit(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record xref = cardOnAccount("4000000000000001", 100000001L, 10000000001L);
    RecordsChanged.Record acct = account(10000000001L, "300.00", "100.00", "-150.00", "2025-12-31");

    byte[] overTheLimit = transaction("0001000000000001", "4000000000000001", "100.00");
    byte[] exactlyAtTheLimit = transaction("0001000000000002", "4000000000000001", "50.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN,
                        List.of(overTheLimit, exactlyAtTheLimit)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejectedIds()).as(B4).containsExactly("0001000000000001");
      check.assertThat(run.reject(1).reasonCode()).as(B4).isEqualTo(102);
      check.assertThat(run.postedIds()).as(B4 + "; " + B3).containsExactly("0001000000000002");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // --- A case found by the concolic testing engine ---------------------------------

  /**
   * The daily file holds one record of 350 spaces, while the cross-reference, account and category
   * balance files are empty.
   */
  @Test
  @DisplayName("An entirely blank daily record matches no card and is rejected with reason 100")
  void blankDailyRecordIsRejectedAsAnUnknownCard(@TempDir Path tmp, TestInfo info) throws Exception {
    byte[] blank = new byte[350];
    Arrays.fill(blank, (byte) 0x40); // the space character in the mainframe's character set

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(blank)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejects())
          .as(B1)
          .extracting(PostingRun.Reject::reasonCode, PostingRun.Reject::reasonDescription)
          .containsExactly(tuple(100, "INVALID CARD NUMBER FOUND"));
      check.assertThat(run.reject(1))
          .as(E1)
          .extracting(PostingRun.Reject::transactionId, PostingRun.Reject::cardNumber)
          .containsExactly("", "");
      check.assertThat(run.printedLines())
          .as(A2)
          .contains("TRANSACTIONS PROCESSED :000000001", "TRANSACTIONS REJECTED  :000000001");
      check.assertThat(run.printedLines())
          .as(G1)
          .containsExactly(
              PostingRun.START,
              "TRANSACTIONS PROCESSED :000000001",
              "TRANSACTIONS REJECTED  :000000001",
              PostingRun.END);
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  // --- Cases added for inputs no earlier case had ------------------------------

  /**
   * An account with a credit limit of 100.00, a cycle credit and a cycle debit of 0.00 receives a
   * transaction of 60.00, then one of 50.00.
   */
  @Test
  @DisplayName(
      "After a 60.00 posting, a 50.00 transaction makes 110.00 against a 100.00 limit and is"
          + " rejected with 102")
  void earlierPostingInTheRunCountsTowardTheLimit(@TempDir Path tmp, TestInfo info)
      throws Exception {
    // The first transaction makes the cycle credit 60.00: 0.00 - 0.00 + 60.00 is within 100.00.
    // The second is judged against the account as the first left it: 60.00 - 0.00 + 50.00 =
    // 110.00, over 100.00
    RecordsChanged.Record xref = cardOnAccount("4000000000000090", 100000090L, 10000000090L);
    RecordsChanged.Record acct = account(10000000090L, "100.00", "0.00", "0.00", "2025-12-31");

    byte[] first = transaction("0001000000000090", "4000000000000090", "60.00");
    byte[] second = transaction("0001000000000091", "4000000000000090", "50.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(first, second)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.rejectedIds()).as(B3).containsExactly("0001000000000091");
      check.assertThat(run.reject(1).reasonCode()).as(B3).isEqualTo(102);
      check.assertThat(run.reject(1).reasonDescription()).as(B3).isEqualTo("OVERLIMIT TRANSACTION");
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.postedIds()).as(A1).containsExactly("0001000000000090");
      PostingRun.Account account = run.account(10000000090L);
      check.assertThat(account.cycleCredit()).as(A1).isEqualByComparingTo("60.00");
      check.assertThat(account.currentBalance()).as(A1).isEqualByComparingTo("1060.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One transaction of 100.00 on an account whose active status is N, with a balance of 1,000.00,
   * a credit limit of 5,000.00, cycle totals of 0.00 and an expiry date after the transaction's.
   */
  @Test
  @DisplayName(
      "A 100.00 transaction on an account whose status is inactive is posted all the same (as the"
          + " original behaves)")
  void inactiveAccountStillTakesTransactions(@TempDir Path tmp, TestInfo info) throws Exception {
    // 0.00 - 0.00 + 100.00 = 100.00 is within the 5,000.00 limit and the account has not
    // expired, so only the inactive status could stop the transaction
    RecordsChanged.Record xref = cardOnAccount("4000000000000095", 100000095L, 10000000095L);
    RecordsChanged.Record acct =
        account(10000000095L, "5000.00", "0.00", "0.00", "2025-12-31",
            inactive -> inactive.activeStatus().set("N"));

    byte[] tran = transaction("0001000000000095", "4000000000000095", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.postedIds()).as(B7).containsExactly("0001000000000095");
      check.assertThat(run.rejects()).as(B7).isEmpty();
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.account(10000000095L).currentBalance())
          .as(B7 + "; " + D1)
          .isEqualByComparingTo("1100.00");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * One valid transaction of 100.00 with the clock at 13:45:27 on 2024-01-15, in UTC like the
   * other cases' clock, rather than at midnight.
   */
  @Test
  @DisplayName(
      "With the clock at 13:45:27 on 2024-01-15, a posted transaction's processing time reads"
          + " 13.45.27, not 00.00.00")
  void processingTimeIsTheClockTimeOfDay(@TempDir Path tmp, TestInfo info) throws Exception {
    // The daily record carries 2024-01-10-00.00.00.000000 as its own processing time; the
    // posted transaction takes the clock's instead
    RecordsChanged.Record xref = cardOnAccount("4000000000000096", 100000096L, 10000000096L);
    RecordsChanged.Record acct = account(10000000096L, "5000.00", "0.00", "0.00", "2025-12-31");

    byte[] tran = transaction("0001000000000096", "4000000000000096", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(Instant.parse("2024-01-15T13:45:27Z"))
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(tran)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.postedTransaction("0001000000000096").processedAt())
          .as(C2)
          .isEqualTo("2024-01-15-13.45.27.000000");
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.postedTransaction("0001000000000096").originatedAt())
          .as(C1)
          .isEqualTo("2024-01-10-00.00.00.000000");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * An account holding a category balance of 200.00 for type CR, category 1 receives 50.00 as type
   * CR, category 2, then 30.00 as type DR, category 1.
   */
  @Test
  @DisplayName(
      "A balance held for CR 1 at 200.00 stays 200.00 when 50.00 arrives as CR 2 and 30.00 as DR 1")
  void categoryBalancesDifferingInOnePartOfTheKeyAreKeptApart(@TempDir Path tmp, TestInfo info)
      throws Exception {
    // Each transaction shares all but one part of its key with the balance held: the first
    // differs in the category, the second in the type
    RecordsChanged.Record xref = cardOnAccount("4000000000000001", 100000001L, 10000000001L);
    RecordsChanged.Record acct = account(10000000001L, "5000.00", "0.00", "0.00", "2025-12-31");

    RecordsChanged.Record held = categoryBalance(10000000001L, "CR", 1, "200.00");

    byte[] otherCategory = transaction("0001000000000097", "4000000000000001", "CR", 2, "50.00");
    byte[] otherType = transaction("0001000000000098", "4000000000000001", "DR", 1, "30.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN,
                        List.of(otherCategory, otherType)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of(xref)),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of(acct)),
                    RecordsContent.of(TCATBALF, List.of(held))))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.categoryBalance(10000000001L, "CR", 1).balance())
          .as(D3)
          .isEqualByComparingTo("200.00");
      check.assertThat(run.returnCode()).as(A3).isZero();
      check.assertThat(run.categoryBalances())
          .as(D3)
          .extracting(
              PostingRun.CategoryBalance::accountId,
              PostingRun.CategoryBalance::typeCode,
              PostingRun.CategoryBalance::categoryCode)
          .containsExactly(
              tuple(10000000001L, "CR", 1),
              tuple(10000000001L, "CR", 2),
              tuple(10000000001L, "DR", 1));
      check.assertThat(run.categoryBalance(10000000001L, "CR", 2).balance())
          .as(D4)
          .isEqualByComparingTo("50.00");
      check.assertThat(run.categoryBalance(10000000001L, "DR", 1).balance())
          .as(D4)
          .isEqualByComparingTo("30.00");
      check.assertThat(run.printedLines())
          .as(G2)
          .containsSubsequence(
              "TCATBAL record not found for key : 10000000001CR0002.. Creating.",
              "TCATBAL record not found for key : 10000000001DR0001.. Creating.")
          .doesNotContain("TCATBAL record not found for key : 10000000001CR0001.. Creating.");
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }

  /**
   * Two transactions on cards the empty cross-reference file does not hold, the daily file
   * holding 0001000000000082 before 0001000000000081.
   */
  @Test
  @DisplayName(
      "Rejected transactions 0001000000000082 then 0001000000000081 are written to the rejects file"
          + " in that order")
  void rejectsAreWrittenInDailyFileOrder(@TempDir Path tmp, TestInfo info) throws Exception {
    // Both cards are unknown, so both transactions are rejected; the second has the lower id
    byte[] higherId = transaction("0001000000000082", "9999999999999982", "100.00");
    byte[] lowerId = transaction("0001000000000081", "9999999999999981", "100.00");

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.inOrder(DALYTRAN, List.of(higherId, lowerId)),
                    Absent.of(TRANFILE),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(DALYREJS),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(TCATBALF, List.of())))
            .observe(ObservationRequest.records(TRANFILE))
            .observe(ObservationRequest.records(DALYREJS))
            .observe(ObservationRequest.records(ACCTFILE))
            .observe(ObservationRequest.records(TCATBALF))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(PostingRun::of, (run, check) -> {
      check.assertThat(run.rejectedIds())
          .as(E2)
          .containsExactly("0001000000000082", "0001000000000081");
      check.assertThat(run.returnCode()).as(A3).isEqualTo(4);
      check.assertThat(run.rejects())
          .as(B1)
          .extracting(PostingRun.Reject::reasonCode)
          .containsExactly(100, 100);
      check.assertThat(run.postedIds()).as(A1).isEmpty();
    });

    runs.outputsMatch(same -> same
        .exitCodes()
        .console()
        .records(TRANFILE, ComparisonPolicy.recordsChanged())
        .records(DALYREJS, ComparisonPolicy.recordsChanged())
        .records(ACCTFILE, ComparisonPolicy.recordsChanged())
        .records(TCATBALF, ComparisonPolicy.recordsChanged(TCATBAL_FILLER)));
  }
}
