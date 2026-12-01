package carddemo.dataexport;

import static carddemo.dataexport.CbexportRules.A1;
import static carddemo.dataexport.CbexportRules.A2;
import static carddemo.dataexport.CbexportRules.B1;
import static carddemo.dataexport.CbexportRules.B2;
import static carddemo.dataexport.CbexportRules.C1;
import static carddemo.dataexport.CbexportRules.C2;
import static carddemo.dataexport.CbexportRules.C3;
import static carddemo.dataexport.CbexportRules.D1;
import static carddemo.dataexport.CbexportRules.D2;
import static carddemo.dataexport.CbexportRules.D3;
import static carddemo.dataexport.CbexportRules.D4;
import static carddemo.dataexport.CbexportRules.D5;
import static carddemo.dataexport.CbexportRules.E1;
import static carddemo.dataexport.CbexportRules.E2;
import static carddemo.dataexport.CbexportRules.F1;
import static carddemo.dataexport.CbexportRules.F2;
import static carddemo.dataexport.CbexportRules.F3;
import static carddemo.dataexport.CbexportRules.F4;
import static org.assertj.core.api.Assertions.tuple;

import carddemo.programs.BothRuns;
import carddemo.records.AccountLayout;
import carddemo.records.CardLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CustomerLayout;
import carddemo.records.TransactionLayout;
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
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the original COBOL program CBEXPORT (step 2 of the CBEXPORT job), compiled and run off the
 * mainframe, and the Java on the same input, states what each case shows, and compares the two
 * runs.
 */
@Tag("mobuild")
class CBEXPORTVerifyTest {

  // Clock pinned to 2024-01-15T10:00:00Z — deterministic WS-EXPORT-DATE/TIME and
  // EXPORT-TIMESTAMP written into every output record.
  private static final Instant FIXED_CLOCK = Instant.parse("2024-01-15T10:00:00Z");

  // --- Dataset NameRefs -------------------------------------------------------

  // CUSTFILE: VSAM KSDS, AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS. Key = CUST-ID (PIC 9(09)) at offset 0.
  static final NameRef<VsamFile> CUSTFILE = NameRef.of("CUSTFILE", VsamFile.class);
  // ACCTFILE: VSAM KSDS, AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS. Key = ACCT-ID (PIC 9(11)) at offset 0.
  static final NameRef<VsamFile> ACCTFILE = NameRef.of("ACCTFILE", VsamFile.class);
  // XREFFILE: VSAM KSDS, AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS. Key = XREF-CARD-NUM (PIC X(16)) at offset 0.
  static final NameRef<VsamFile> XREFFILE = NameRef.of("XREFFILE", VsamFile.class);
  // TRANSACT: VSAM KSDS, AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS. Key = TRAN-ID (PIC X(16)) at offset 0.
  static final NameRef<VsamFile> TRANSACT = NameRef.of("TRANSACT", VsamFile.class);
  // CARDFILE: VSAM KSDS, AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS. Key = CARD-NUM (PIC X(16)) at offset 0.
  static final NameRef<VsamFile> CARDFILE = NameRef.of("CARDFILE", VsamFile.class);
  // EXPFILE: VSAM KSDS, AWS.M2.CARDDEMO.EXPORT.DATA. Key = EXP-KEY (PIC X(4)) at offset 27.
  // FD: FILLER X(27) + EXP-KEY X(4) + FILLER X(469). JCL STEP01 IDCAMS: KEYS(4 27).
  static final NameRef<VsamFile> EXPFILE  = NameRef.of("EXPFILE",  VsamFile.class);

  // --- VSAM cluster definitions -----------------------------------------------

  // CUSTFILE: CUST-ID PIC 9(09) DISPLAY = 9 bytes at offset 0; record 500 bytes.
  private static final VsamClusterDefinition CUSTFILE_CLUSTER =
      VsamClusterDefinition.builder("CUSTIDX")
          .primaryKey("pk", 0, 9)
          .build();

  // ACCTFILE: ACCT-ID PIC 9(11) DISPLAY = 11 bytes at offset 0; record 300 bytes.
  private static final VsamClusterDefinition ACCTFILE_CLUSTER =
      VsamClusterDefinition.builder("ACCTIDX")
          .primaryKey("pk", 0, 11)
          .build();

  // XREFFILE: XREF-CARD-NUM PIC X(16) = 16 bytes at offset 0; record 50 bytes.
  private static final VsamClusterDefinition XREFFILE_CLUSTER =
      VsamClusterDefinition.builder("CARDXREFIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // TRANSACT: TRAN-ID PIC X(16) = 16 bytes at offset 0; record 350 bytes.
  private static final VsamClusterDefinition TRANSACT_CLUSTER =
      VsamClusterDefinition.builder("TRANSACTIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // CARDFILE: CARD-NUM PIC X(16) = 16 bytes at offset 0; record 150 bytes.
  private static final VsamClusterDefinition CARDFILE_CLUSTER =
      VsamClusterDefinition.builder("CARDIDX")
          .primaryKey("pk", 0, 16)
          .build();

  // EXPFILE: EXP-KEY PIC X(4) = 4 bytes at offset 27; record 500 bytes.
  // EXP-KEY is EXPORT-SEQUENCE-NUM (PIC 9(9) COMP) in EXPORT-RECORD, at byte offset 27.
  private static final VsamClusterDefinition EXPFILE_CLUSTER =
      VsamClusterDefinition.builder("EXPFILEIDX")
          .primaryKey("pk", 27, 4)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(CUSTFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS", CUSTFILE_CLUSTER))
        .bind(ACCTFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", ACCTFILE_CLUSTER))
        .bind(XREFFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", XREFFILE_CLUSTER))
        .bind(TRANSACT, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", TRANSACT_CLUSTER))
        .bind(CARDFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS", CARDFILE_CLUSTER))
        .bind(EXPFILE, Disposition.OUTPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.EXPORT.DATA", EXPFILE_CLUSTER))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBEXPORT", CustomerDataExport::new, plan, tmp, info);
  }

  // --- VSAM record builders --------------------------------------------------

  // A record for a keyed file: its key is the bytes of the record at the given offset and length.
  private static RecordsChanged.Record vsam(byte[] image, int keyOffset, int keyLen) {
    return new RecordsChanged.Record(
        Arrays.copyOfRange(image, keyOffset, keyOffset + keyLen), image);
  }

  // --- Standard plan builder for normal (non-abend) cases --------------------

  private static ExecutionPlan plan(
      List<RecordsChanged.Record> customers,
      List<RecordsChanged.Record> accounts,
      List<RecordsChanged.Record> xrefs,
      List<RecordsChanged.Record> transactions,
      List<RecordsChanged.Record> cards) {
    return ExecutionPlan.builder()
        .bindings(bindings())
        .clock(FIXED_CLOCK)
        .initialState(
            State.of(
                RecordsContent.of(CUSTFILE,  customers),
                RecordsContent.of(ACCTFILE,  accounts),
                RecordsContent.of(XREFFILE,  xrefs),
                RecordsContent.of(TRANSACT,  transactions),
                RecordsContent.of(CARDFILE,  cards),
                Absent.of(EXPFILE)))
        .observe(ObservationRequest.records(EXPFILE))
        .observe(ObservationRequest.coverage())
        .build();
  }

  // --- Empty input files ------------------------------------------------------

  /** All five input files are there and empty, and the export file is not there yet. */
  @Test
  @DisplayName(
      "With all five input files empty the run completes, printing Total Records Exported:"
          + " 000000000")
  void emptyInputFilesCompleteTheRunWithNothingExported(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = plan(List.of(), List.of(), List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(C1).isZero();
      check.assertThat(run.printedLines())
          .as(F3 + "; " + F4)
          .endsWith(
              "CBEXPORT: Export completed",
              "CBEXPORT: Customers Exported: 000000000",
              "CBEXPORT: Accounts Exported: 000000000",
              "CBEXPORT: XRefs Exported: 000000000",
              "CBEXPORT: Transactions Exported: 000000000",
              "CBEXPORT: Cards Exported: 000000000",
              "CBEXPORT: Total Records Exported: 000000000");
      check.assertThat(run.printedLines())
          .as(F2 + "; " + C1)
          .containsSubsequence(
              "CBEXPORT: Processing customer records",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Processing account records",
              "CBEXPORT: Accounts exported: 000000000",
              "CBEXPORT: Processing cross-reference records",
              "CBEXPORT: Cross-references exported: 000000000",
              "CBEXPORT: Processing transaction records",
              "CBEXPORT: Transactions exported: 000000000",
              "CBEXPORT: Processing card records",
              "CBEXPORT: Cards exported: 000000000");
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
      check.assertThat(run.printedLines())
          .as(A1)
          .containsSubsequence(
              "CBEXPORT: Export Date: 2024-01-15", "CBEXPORT: Export Time: 10:00:00");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Customer export cases -------------------------------------------------

  /**
   * One customer, 100000001, with one address line and one phone number; the other four files
   * are empty.
   */
  @Test
  @DisplayName(
      "Customer 100000001, JOHN Q DOE of 123 MAIN ST, NY, is exported with each of its fields as"
          + " given")
  void oneCustomerIsExportedWithEveryField(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record customer = customer(100000001, "JOHN", "DOE", "NY", c -> {
      c.middleName().set("Q");
      c.addressLine1().set("123 MAIN ST");
      c.zipCode().set("10001");
      c.phoneNumber1().set("555-123-4567");
      c.socialSecurityNumber().set(BigInteger.valueOf(123456789));
      c.governmentIssuedId().set("DL123456789");
      c.dateOfBirth().set("1980-06-15");
      c.ficoCreditScore().set(BigInteger.valueOf(750));
    });

    ExecutionPlan plan = plan(
        List.of(customer),
        List.of(), List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.customer(1))
          .as(D1)
          .isEqualTo(new ExportRun.Customer(
              100000001L, "JOHN", "Q", "DOE", List.of("123 MAIN ST", "", ""), "NY", "USA",
              "10001", List.of("555-123-4567", ""), 123456789L, "DL123456789", "1980-06-15",
              "EFT0000001", "Y", 750));
      check.assertThat(run.types()).as(B1).containsExactly("C");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::branch, ExportRun.Exported::region)
          .as(B2)
          .containsExactly(tuple("0001", "NORTH"));
      check.assertThat(run.printedLines())
          .as(F4)
          .contains(
              "CBEXPORT: Customers exported: 000000001",
              "CBEXPORT: Total Records Exported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Account export cases --------------------------------------------------

  /**
   * One active account, 12345678901, with a negative balance and a negative cycle debit; the other
   * four files are empty.
   */
  @Test
  @DisplayName(
      "Account 12345678901, balance -12,345.67 and cycle debit -250.00, is exported with both"
          + " signs kept")
  void oneAccountIsExportedWithItsSignsKept(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record account = account(12345678901L, "-12345.67", a -> {
      a.creditLimit().set(new BigDecimal("50000.00"));
      a.cashCreditLimit().set(new BigDecimal("10000.00"));
      a.openDate().set("2020-01-01");
      a.expirationDate().set("2027-01-01");
      a.reissueDate().set("2024-01-01");
      a.cycleCredit().set(new BigDecimal("500.00"));
      a.cycleDebit().set(new BigDecimal("-250.00"));
      a.zipCode().set("10001");
    });

    ExecutionPlan plan = plan(
        List.of(),
        List.of(account),
        List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.account(1))
          .as(D2)
          .isEqualTo(new ExportRun.Account(
              12345678901L, "Y", "-12345.67", "50000.00", "10000.00", "2020-01-01", "2027-01-01",
              "2024-01-01", "500.00", "-250.00", "10001", "GOLD"));
      check.assertThat(run.types()).as(B1).containsExactly("A");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::branch, ExportRun.Exported::region)
          .as(B2)
          .containsExactly(tuple("0001", "NORTH"));
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Xref export cases -----------------------------------------------------

  /**
   * One card cross-reference, card 4111111111111111 to customer 100000001 and account
   * 12345678901; the other four files are empty.
   */
  @Test
  @DisplayName(
      "Card 4111111111111111, linked to customer 100000001 and account 12345678901, is exported"
          + " with both links")
  void oneCardCrossReferenceIsExported(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = plan(
        List.of(), List.of(),
        List.of(xref("4111111111111111", 100000001, 12345678901L)),
        List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.xref(1))
          .as(D3)
          .isEqualTo(new ExportRun.Xref("4111111111111111", 100000001L, 12345678901L));
      check.assertThat(run.types()).as(B1).containsExactly("X");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "CBEXPORT: Processing cross-reference records",
              "CBEXPORT: Cross-references exported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Transaction export cases ----------------------------------------------

  /**
   * One transaction, TXN0000000000001, a purchase of -500.00 with both of its own timestamps; the
   * other four files are empty.
   */
  @Test
  @DisplayName(
      "Transaction TXN0000000000001 for -500.00 at ACME CORP is exported with its sign and both"
          + " timestamps")
  void oneTransactionIsExportedWithItsAmountNegative(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record purchase =
        transaction("TXN0000000000001", "4111111111111111", "-500.00", t -> {
          t.categoryCode().set(BigInteger.valueOf(1234));
          t.description().set("Purchase at merchant");
          t.merchantName().set("ACME CORP");
          t.merchantCity().set("NEW YORK");
          t.merchantZip().set("10001");
          t.originTimestamp().set("2024-01-15T09:00:00.000000");
          t.processingTimestamp().set("2024-01-15T09:00:01.000000");
        });

    ExecutionPlan plan = plan(
        List.of(), List.of(), List.of(),
        List.of(purchase),
        List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.transaction(1))
          .as(D4)
          .isEqualTo(new ExportRun.Transaction(
              "TXN0000000000001", "DR", 1234, "ONLINE", "Purchase at merchant", "-500.00",
              999000001L, "ACME CORP", "NEW YORK", "10001", "4111111111111111",
              "2024-01-15T09:00:00.000000", "2024-01-15T09:00:01.000000"));
      check.assertThat(run.types()).as(B1).containsExactly("T");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "CBEXPORT: Processing transaction records",
              "CBEXPORT: Transactions exported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Card export cases -----------------------------------------------------

  /**
   * One active card, 4111111111111111 of account 12345678901, with security code 123; the other
   * four files are empty.
   */
  @Test
  @DisplayName(
      "Card 4111111111111111 for JOHN Q DOE, security code 123, is exported with each of its"
          + " fields as given")
  void oneCardIsExportedWithItsSecurityCode(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record card = card("4111111111111111", 12345678901L, "JOHN Q DOE", d -> {
      d.verificationCode().set(BigInteger.valueOf(123));
      d.expirationDate().set("2027-01-01");
    });

    ExecutionPlan plan = plan(
        List.of(), List.of(), List.of(), List.of(),
        List.of(card));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.card(1))
          .as(D5)
          .isEqualTo(new ExportRun.Card(
              "4111111111111111", 12345678901L, 123, "JOHN Q DOE", "2027-01-01", "Y"));
      check.assertThat(run.types()).as(B1).containsExactly("D");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "CBEXPORT: Processing card records", "CBEXPORT: Cards exported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Abend cases -----------------------------------------------------------

  /** None of the five input files exists, and no export file either. */
  @Test
  @DisplayName("With all 5 input files missing, the run is canceled naming only the first, CUSTOMER-INPUT")
  void missingInputFilesCancelTheRunNamingOnlyTheCustomerFile(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    Absent.of(CUSTFILE),
                    Absent.of(ACCTFILE),
                    Absent.of(XREFFILE),
                    Absent.of(TRANSACT),
                    Absent.of(CARDFILE),
                    Absent.of(EXPFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.filesNotOpened()).as(E1).containsExactly("CUSTOMER-INPUT");
      check.assertThat(run.returnCode()).as(E2).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(E2)
          .endsWith("CBEXPORT: ABENDING PROGRAM")
          .doesNotContain(
              "CBEXPORT: Export Date: 2024-01-15",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Export completed");
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
    });

    // A canceled run: exit code and standard output only. The original's stand-in for the cancel
    // service also writes to the error stream, which the Java does not, so that is not compared.
    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The customer file is there and empty; the account file and the three input files after it are
   * missing, and so is the export file.
   */
  @Test
  @DisplayName(
      "A missing account file cancels the run after 1 file opened, yet CBEXPORT: Starting"
          + " Customer Data Export comes first")
  void missingAccountFileStillPrintsTheStartLineFirst(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(CUSTFILE, List.of()),
                    Absent.of(ACCTFILE),
                    Absent.of(XREFFILE),
                    Absent.of(TRANSACT),
                    Absent.of(CARDFILE),
                    Absent.of(EXPFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E2).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
      check.assertThat(run.filesNotOpened()).as(E1).containsExactly("ACCOUNT-INPUT");
      check.assertThat(run.printedLines())
          .as(E2)
          .endsWith("CBEXPORT: ABENDING PROGRAM")
          .doesNotContain(
              "CBEXPORT: Export Date: 2024-01-15",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Export completed");
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The customer and account files are there and empty; the cross-reference file and the two input
   * files after it are missing, and so is the export file.
   */
  @Test
  @DisplayName(
      "A missing cross-reference file cancels the run after 2 files opened: CBEXPORT: ABENDING"
          + " PROGRAM last, no count")
  void missingCrossReferenceFileCancelsTheRunBeforeAnyCount(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(CUSTFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    Absent.of(XREFFILE),
                    Absent.of(TRANSACT),
                    Absent.of(CARDFILE),
                    Absent.of(EXPFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E2).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(E2)
          .endsWith("CBEXPORT: ABENDING PROGRAM")
          .doesNotContain(
              "CBEXPORT: Export Date: 2024-01-15",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Export completed");
      check.assertThat(run.filesNotOpened()).as(E1).containsExactly("XREF-INPUT");
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The customer, account and cross-reference files are there and empty; the transaction and card
   * files are missing, and so is the export file.
   */
  @Test
  @DisplayName(
      "With 3 empty files opened, a missing transaction file cancels the run naming"
          + " TRANSACTION-INPUT")
  void missingTransactionFileCancelsTheRunNamingIt(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(CUSTFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    Absent.of(TRANSACT),
                    Absent.of(CARDFILE),
                    Absent.of(EXPFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E2).isEqualTo(1);
      check.assertThat(run.filesNotOpened()).as(E1).containsExactly("TRANSACTION-INPUT");
      check.assertThat(run.printedLines())
          .as(E2)
          .endsWith("CBEXPORT: ABENDING PROGRAM")
          .doesNotContain(
              "CBEXPORT: Export Date: 2024-01-15",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Export completed");
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  /**
   * The customer, account, cross-reference and transaction files are there and empty; the card
   * file is missing, and so is the export file.
   */
  @Test
  @DisplayName(
      "A missing card file cancels the run before CBEXPORT: Export Date: 2024-01-15 is printed,"
          + " though 4 files opened")
  void missingCardFileCancelsTheRunBeforeTheExportDate(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(CUSTFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(TRANSACT, List.of()),
                    Absent.of(CARDFILE),
                    Absent.of(EXPFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E2).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(A1)
          .doesNotContain("CBEXPORT: Export Date: 2024-01-15", "CBEXPORT: Export Time: 10:00:00");
      check.assertThat(run.filesNotOpened()).as(E1).containsExactly("CARD-INPUT");
      check.assertThat(run.printedLines())
          .as(E2)
          .endsWith("CBEXPORT: ABENDING PROGRAM")
          .doesNotContain(
              "CBEXPORT: Export Date: 2024-01-15",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Export completed");
      check.assertThat(run.printedLines())
          .as(F1)
          .startsWith("CBEXPORT: Starting Customer Data Export");
    });

    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  // --- Data-condition cases --------------------------------------------------

  /**
   * Two customers, 100000001 in California and 100000002 in Texas, given in key order; the other
   * four files are empty.
   */
  @Test
  @DisplayName("Customers in CA and TX are both exported as branch 0001, region NORTH (as the original behaves)")
  void customersInCaliforniaAndTexasAreBothMarkedBranch0001North(@TempDir Path tmp, TestInfo info)
      throws Exception {
    RecordsChanged.Record californian = customer(100000001, "ALICE", "SMITH", "CA", c -> {
      c.phoneNumber1().set("555-200-0001");
      c.governmentIssuedId().set("DL000000001");
      c.dateOfBirth().set("1990-01-01");
      c.ficoCreditScore().set(BigInteger.valueOf(850));
    });
    RecordsChanged.Record texan = customer(100000002, "BOB", "JONES", "TX", c -> {
      c.zipCode().set("75001");
      c.phoneNumber1().set("555-200-0002");
      c.socialSecurityNumber().set(BigInteger.valueOf(200000002));
      c.governmentIssuedId().set("DL000000002");
      c.dateOfBirth().set("1985-06-15");
      c.eftAccountId().set("EFT0000002");
      c.primaryCardHolderIndicator().set("N");
      c.ficoCreditScore().set(BigInteger.valueOf(300));
    });

    ExecutionPlan plan = plan(
        List.of(californian, texan),
        List.of(), List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::branch, ExportRun.Exported::region)
          .as(B2)
          .containsExactly(tuple("0001", "NORTH"), tuple("0001", "NORTH"));
      check.assertThat(run.types()).as(C1).containsExactly("C", "C");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L, 2L);
      check.assertThat(run.customer(1).id()).as(C2).isEqualTo(100000001L);
      check.assertThat(run.customer(2))
          .as(D1)
          .isEqualTo(new ExportRun.Customer(
              100000002L, "BOB", "", "JONES", List.of("", "", ""), "TX", "USA", "75001",
              List.of("555-200-0002", ""), 200000002L, "DL000000002", "1985-06-15", "EFT0000002",
              "N", 300));
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::timestamp)
          .as(A2)
          .containsExactly("2024-01-15 10:00:00.00", "2024-01-15 10:00:00.00");
      check.assertThat(run.printedLines())
          .as(F2 + "; " + F4)
          .containsSubsequence(
              "CBEXPORT: Processing customer records",
              "CBEXPORT: Customers exported: 000000002",
              "CBEXPORT: Processing account records")
          .contains("CBEXPORT: Total Records Exported: 000000002");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Record numbering, counts and record types ------------------------------

  /**
   * One record in each of the five input files: customer 100000001, its account 10000000001, card
   * 5111111111111111 linking them, one transaction on that card and the card itself.
   */
  @Test
  @DisplayName(
      "One record of each kind is numbered 1 to 5 in one running count, not 1 for each kind")
  void fiveKindsAreNumberedOneToFiveInOneCount(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record customer = customer(100000001, "ALICE", "SMITH", "CA", c -> {
      c.zipCode().set("90210");
      c.phoneNumber1().set("555-300-0001");
      c.dateOfBirth().set("1975-03-20");
      c.eftAccountId().set("EFT1000001");
      c.ficoCreditScore().set(BigInteger.valueOf(720));
    });
    RecordsChanged.Record account = account(10000000001L, "1000.00", a -> {
      a.cycleCredit().set(new BigDecimal("200.00"));
      a.cycleDebit().set(new BigDecimal("-100.00"));
      a.zipCode().set("90210");
    });
    RecordsChanged.Record deposit =
        transaction("TXN0000000000002", "5111111111111111", "200.00", t -> {
          t.typeCode().set("CR");
          t.categoryCode().set(BigInteger.valueOf(5000));
          t.source().set("ATM");
          t.description().set("ATM deposit");
          t.merchantId().set(BigInteger.valueOf(100000001));
          t.merchantName().set("FIRST BANK");
          t.originTimestamp().set("2024-01-15T08:00:00.000000");
          t.processingTimestamp().set("2024-01-15T08:00:01.000000");
        });

    ExecutionPlan plan = plan(
        List.of(customer),
        List.of(account),
        List.of(xref("5111111111111111", 100000001, 10000000001L)),
        List.of(deposit),
        List.of(card("5111111111111111", 10000000001L, "ALICE SMITH")));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.numbers()).as(C3).containsExactly(1L, 2L, 3L, 4L, 5L);
      check.assertThat(run.types()).as(C2 + "; " + B1).containsExactly("C", "A", "X", "T", "D");
      check.assertThat(run.printedLines())
          .as(F3 + "; " + F4)
          .endsWith(
              "CBEXPORT: Export completed",
              "CBEXPORT: Customers Exported: 000000001",
              "CBEXPORT: Accounts Exported: 000000001",
              "CBEXPORT: XRefs Exported: 000000001",
              "CBEXPORT: Transactions Exported: 000000001",
              "CBEXPORT: Cards Exported: 000000001",
              "CBEXPORT: Total Records Exported: 000000005");
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "CBEXPORT: Processing customer records",
              "CBEXPORT: Customers exported: 000000001",
              "CBEXPORT: Processing account records",
              "CBEXPORT: Accounts exported: 000000001",
              "CBEXPORT: Processing cross-reference records",
              "CBEXPORT: Cross-references exported: 000000001",
              "CBEXPORT: Processing transaction records",
              "CBEXPORT: Transactions exported: 000000001",
              "CBEXPORT: Processing card records",
              "CBEXPORT: Cards exported: 000000001");
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::timestamp)
          .as(A2)
          .containsExactly(
              "2024-01-15 10:00:00.00",
              "2024-01-15 10:00:00.00",
              "2024-01-15 10:00:00.00",
              "2024-01-15 10:00:00.00",
              "2024-01-15 10:00:00.00");
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::branch, ExportRun.Exported::region)
          .as(B2)
          .containsExactly(
              tuple("0001", "NORTH"),
              tuple("0001", "NORTH"),
              tuple("0001", "NORTH"),
              tuple("0001", "NORTH"),
              tuple("0001", "NORTH"));
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One customer with the lowest id, 1, the lowest SSN, 1, and a FICO score of 300; the other four
   * files are empty.
   */
  @Test
  @DisplayName(
      "One customer and four empty files print Customers Exported: 000000001 and Total Records"
          + " Exported: 000000001")
  void oneCustomerIsCountedOnceInItsKindAndInTheTotal(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record customer = customer(1, "FIRST", "LAST", "AK", c -> {
      c.zipCode().set("99501");
      c.phoneNumber1().set("907-555-0001");
      c.socialSecurityNumber().set(BigInteger.valueOf(1)); // the lowest nine-digit SSN
      c.governmentIssuedId().set("ID000000001");
      c.dateOfBirth().set("2000-01-01");
      c.eftAccountId().set("EFT0000000");
      c.primaryCardHolderIndicator().set("N");
      c.ficoCreditScore().set(BigInteger.valueOf(300)); // the lowest FICO score
    });

    ExecutionPlan plan = plan(
        List.of(customer),
        List.of(), List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.printedLines())
          .as(F4 + "; " + F3)
          .endsWith(
              "CBEXPORT: Export completed",
              "CBEXPORT: Customers Exported: 000000001",
              "CBEXPORT: Accounts Exported: 000000000",
              "CBEXPORT: XRefs Exported: 000000000",
              "CBEXPORT: Transactions Exported: 000000000",
              "CBEXPORT: Cards Exported: 000000000",
              "CBEXPORT: Total Records Exported: 000000001");
      check.assertThat(run.customer(1))
          .as(D1)
          .isEqualTo(new ExportRun.Customer(
              1L, "FIRST", "", "LAST", List.of("", "", ""), "AK", "USA", "99501",
              List.of("907-555-0001", ""), 1L, "ID000000001", "2000-01-01", "EFT0000000", "N",
              300));
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One account with the highest id, 99999999999, and every amount at the most its field holds,
   * the cycle debit negative; the other four files are empty.
   */
  @Test
  @DisplayName(
      "Account 99999999999 with balance 99,999,999.99 prints Processing account records, then"
          + " Accounts exported: 000000001")
  void oneAccountIsReportedInTheAccountSection(@TempDir Path tmp, TestInfo info) throws Exception {
    // The highest eleven-digit id, and the highest balance the field holds.
    RecordsChanged.Record account = account(99999999999L, "99999999.99", a -> {
      a.creditLimit().set(new BigDecimal("99999999.99"));
      a.cashCreditLimit().set(new BigDecimal("99999999.99"));
      a.openDate().set("1990-01-01");
      a.expirationDate().set("2099-12-31");
      a.reissueDate().set("2050-06-15");
      a.cycleCredit().set(new BigDecimal("99999999.99"));
      a.cycleDebit().set(new BigDecimal("-99999999.99"));
      a.zipCode().set("99999");
      a.disclosureGroup().set("PLAT");
    });

    ExecutionPlan plan = plan(
        List.of(),
        List.of(account),
        List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.printedLines())
          .as(F2 + "; " + F4)
          .containsSubsequence(
              "CBEXPORT: Processing customer records",
              "CBEXPORT: Customers exported: 000000000",
              "CBEXPORT: Processing account records",
              "CBEXPORT: Accounts exported: 000000001",
              "CBEXPORT: Processing cross-reference records",
              "CBEXPORT: Cross-references exported: 000000000",
              "CBEXPORT: Processing transaction records",
              "CBEXPORT: Transactions exported: 000000000",
              "CBEXPORT: Processing card records",
              "CBEXPORT: Cards exported: 000000000");
      check.assertThat(run.account(1))
          .as(D2)
          .isEqualTo(new ExportRun.Account(
              99999999999L, "Y", "99999999.99", "99999999.99", "99999999.99", "1990-01-01",
              "2099-12-31", "2050-06-15", "99999999.99", "-99999999.99", "99999", "PLAT"));
      check.assertThat(run.types()).as(B1).containsExactly("A");
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One transaction, TXN0000000000003, a payment of 750.25 received on the web; the other four
   * files are empty.
   */
  @Test
  @DisplayName("A transaction of 750.25 is exported as one record of type T")
  void transactionIsExportedAsARecordOfTypeT(@TempDir Path tmp, TestInfo info) throws Exception {
    // A positive amount.
    RecordsChanged.Record payment =
        transaction("TXN0000000000003", "4000000000000001", "750.25", t -> {
          t.typeCode().set("CR");
          t.categoryCode().set(BigInteger.valueOf(2000));
          t.source().set("WEB");
          t.description().set("Payment received");
          t.merchantId().set(BigInteger.valueOf(1));
          t.merchantName().set("PAYMENT PROC");
          t.merchantCity().set("CHICAGO");
          t.merchantZip().set("60601");
          t.originTimestamp().set("2024-01-15T07:00:00.000000");
          t.processingTimestamp().set("2024-01-15T07:00:02.000000");
        });

    ExecutionPlan plan = plan(
        List.of(), List.of(), List.of(),
        List.of(payment),
        List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.types()).as(B1).containsExactly("T");
      check.assertThat(run.transaction(1))
          .as(D4)
          .isEqualTo(new ExportRun.Transaction(
              "TXN0000000000003", "CR", 2000, "WEB", "Payment received", "750.25", 1L,
              "PAYMENT PROC", "CHICAGO", "60601", "4000000000000001",
              "2024-01-15T07:00:00.000000", "2024-01-15T07:00:02.000000"));
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One transaction, TXN0000000000004, a fee adjustment of 0.00 with category 9999 and merchant
   * 999999999; the other four files are empty.
   */
  @Test
  @DisplayName("A transaction for 0.00 is still exported: Transactions exported: 000000001")
  void transactionForZeroIsStillExported(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record adjustment =
        transaction("TXN0000000000004", "0000000000000000", "0.00", t -> {
          t.typeCode().set("AD");
          t.categoryCode().set(BigInteger.valueOf(9999));
          t.source().set("BATCH");
          t.description().set("Fee adjustment zero");
          t.merchantId().set(BigInteger.valueOf(999999999));
          t.merchantName().set("INTERNAL");
          t.merchantCity().set("BOSTON");
          t.merchantZip().set("02101");
          t.originTimestamp().set("2024-01-15T00:00:00.000000");
          t.processingTimestamp().set("2024-01-15T00:00:00.000000");
        });

    ExecutionPlan plan = plan(
        List.of(), List.of(), List.of(),
        List.of(adjustment),
        List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.types()).as(C1).containsExactly("T");
      check.assertThat(run.printedLines())
          .as(C1 + "; " + F4)
          .contains(
              "CBEXPORT: Transactions exported: 000000001",
              "CBEXPORT: Total Records Exported: 000000001");
      check.assertThat(run.transaction(1))
          .as(D4)
          .isEqualTo(new ExportRun.Transaction(
              "TXN0000000000004", "AD", 9999, "BATCH", "Fee adjustment zero", "0.00", 999999999L,
              "INTERNAL", "BOSTON", "02101", "0000000000000000", "2024-01-15T00:00:00.000000",
              "2024-01-15T00:00:00.000000"));
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- An inactive account ----------------------------------------------------

  /** One account, inactive (status N), with every amount at zero; the other four files are empty. */
  @Test
  @DisplayName("An inactive account (status N) with a 0.00 balance is still exported: Accounts exported: 000000001")
  void inactiveAccountWithNoBalanceIsStillExported(@TempDir Path tmp, TestInfo info)
      throws Exception {
    RecordsChanged.Record account = account(99999999999L, "0.00", a -> {
      a.activeStatus().set("N");
      a.creditLimit().set(new BigDecimal("0.00"));
      a.cashCreditLimit().set(new BigDecimal("0.00"));
      a.openDate().set("2000-01-01");
      a.expirationDate().set("2000-01-01");
      a.reissueDate().set("2000-01-01");
      a.zipCode().set("00000");
      a.disclosureGroup().set("BASE");
    });

    ExecutionPlan plan = plan(
        List.of(),
        List.of(account),
        List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
      check.assertThat(run.types()).as(C1).containsExactly("A");
      check.assertThat(run.printedLines())
          .as(C1 + "; " + F4)
          .contains(
              "CBEXPORT: Accounts exported: 000000001",
              "CBEXPORT: Total Records Exported: 000000001");
      check.assertThat(run.account(1))
          .as(D2)
          .isEqualTo(new ExportRun.Account(
              99999999999L, "N", "0.00", "0.00", "0.00", "2000-01-01", "2000-01-01", "2000-01-01",
              "0.00", "0.00", "00000", "BASE"));
      check.assertThat(run.numbers()).as(C3).containsExactly(1L);
      check.assertThat(run.record(1).timestamp()).as(A2).isEqualTo("2024-01-15 10:00:00.00");
      check.assertThat(run.records())
          .extracting(ExportRun.Exported::branch, ExportRun.Exported::region)
          .as(B2)
          .containsExactly(tuple("0001", "NORTH"));
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- An export file that is not empty ------------------------------------------

  /**
   * The export file already holds one record before the run, and all five input files are there
   * and empty.
   */
  @Test
  @DisplayName(
      "An export file already holding 1 record before the run, with all five input files empty:"
          + " return code 0")
  void exportFileAlreadyHoldingARecord(@TempDir Path tmp, TestInfo info) throws Exception {
    // Build a 500-byte record for EXPFILE: key (4 bytes, binary 1) at offset 27.
    byte[] expRec = new byte[500];
    expRec[27] = 0;
    expRec[28] = 0;
    expRec[29] = 0;
    expRec[30] = 1;

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    RecordsContent.of(CUSTFILE, List.of()),
                    RecordsContent.of(ACCTFILE, List.of()),
                    RecordsContent.of(XREFFILE, List.of()),
                    RecordsContent.of(TRANSACT, List.of()),
                    RecordsContent.of(CARDFILE, List.of()),
                    RecordsContent.of(EXPFILE,  List.of(vsam(expRec, 27, 4)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F3).isZero();
    });

    // Exit code and standard output only, as for the canceled runs.
    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  // --- Several records of each kind, an inactive card, a full customer --------

  /**
   * Two records in each of the five input files, for customers 100000001 and 100000002 and their
   * accounts, cross-references, transactions and cards, each pair given with the higher key first.
   */
  @Test
  @DisplayName(
      "Two records of each kind, given higher key first, are exported C, C, A, A, X, X, T, T, D, D,"
          + " lower key first")
  void twoRecordsOfEachKindAreExportedKindByKindInKeyOrder(@TempDir Path tmp, TestInfo info)
      throws Exception {
    Consumer<CustomerLayout> atElmStreet = c -> c.addressLine1().set("1 ELM ST");

    ExecutionPlan plan = plan(
        List.of(
            customer(100000002, "BOB", "JONES", "CA", atElmStreet),
            customer(100000001, "ALICE", "SMITH", "CA", atElmStreet)),
        List.of(account(10000000002L, "2000.00"), account(10000000001L, "1000.00")),
        List.of(
            xref("5111111111111112", 100000002, 10000000002L),
            xref("5111111111111111", 100000001, 10000000001L)),
        List.of(
            transaction("TXN0000000000012", "5111111111111112", "200.00"),
            transaction("TXN0000000000011", "5111111111111111", "100.00")),
        List.of(
            card("5111111111111112", 10000000002L, "BOB JONES"),
            card("5111111111111111", 10000000001L, "ALICE SMITH")));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.types())
          .as(C2 + "; " + B1)
          .containsExactly("C", "C", "A", "A", "X", "X", "T", "T", "D", "D");
      check.assertThat(List.of(run.customer(1).id(), run.customer(2).id()))
          .as(C2)
          .containsExactly(100000001L, 100000002L);
      check.assertThat(List.of(run.account(3).id(), run.account(4).id()))
          .as(C2)
          .containsExactly(10000000001L, 10000000002L);
      check.assertThat(List.of(run.xref(5).cardNumber(), run.xref(6).cardNumber()))
          .as(C2)
          .containsExactly("5111111111111111", "5111111111111112");
      check.assertThat(List.of(run.transaction(7).id(), run.transaction(8).id()))
          .as(C2)
          .containsExactly("TXN0000000000011", "TXN0000000000012");
      check.assertThat(List.of(run.card(9).cardNumber(), run.card(10).cardNumber()))
          .as(C2)
          .containsExactly("5111111111111111", "5111111111111112");
      check.assertThat(run.numbers())
          .as(C3)
          .containsExactly(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L);
      check.assertThat(run.printedLines())
          .as(F4)
          .containsSubsequence(
              "CBEXPORT: Customers Exported: 000000002",
              "CBEXPORT: Accounts Exported: 000000002",
              "CBEXPORT: XRefs Exported: 000000002",
              "CBEXPORT: Transactions Exported: 000000002",
              "CBEXPORT: Cards Exported: 000000002",
              "CBEXPORT: Total Records Exported: 000000010");
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * Two cards of account 12345678901, 4111111111111111 active (status Y) and 4222222222222222
   * inactive (status N); the other four files are empty.
   */
  @Test
  @DisplayName("Two cards, one of them inactive (status N), are both exported: Cards exported: 000000002")
  void inactiveCardIsExportedToo(@TempDir Path tmp, TestInfo info) throws Exception {
    RecordsChanged.Record active = card("4111111111111111", 12345678901L, "JOHN Q DOE", d -> {
      d.verificationCode().set(BigInteger.valueOf(123));
      d.expirationDate().set("2027-01-01");
    });
    RecordsChanged.Record inactive = card("4222222222222222", 12345678901L, "JANE DOE", d -> {
      d.verificationCode().set(BigInteger.valueOf(789));
      d.expirationDate().set("2023-12-31");
      d.activeStatus().set("N");
    });

    ExecutionPlan plan = plan(
        List.of(), List.of(), List.of(), List.of(),
        List.of(active, inactive));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.types()).as(C1).containsExactly("D", "D");
      check.assertThat(run.printedLines())
          .as(C1 + "; " + F4)
          .contains(
              "CBEXPORT: Cards exported: 000000002",
              "CBEXPORT: Total Records Exported: 000000002");
      check.assertThat(run.card(2))
          .as(D5)
          .isEqualTo(new ExportRun.Card(
              "4222222222222222", 12345678901L, 789, "JANE DOE", "2023-12-31", "N"));
      check.assertThat(run.card(1))
          .as(D5)
          .isEqualTo(new ExportRun.Card(
              "4111111111111111", 12345678901L, 123, "JOHN Q DOE", "2027-01-01", "Y"));
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One customer, 100000003, with all three address lines and both phone numbers filled, each
   * with a different value; the other four files are empty.
   */
  @Test
  @DisplayName(
      "A customer with 3 address lines and 2 phone numbers is exported with each line and number in"
          + " its own place")
  void customerWithThreeAddressLinesAndTwoPhonesIsExportedWhole(@TempDir Path tmp, TestInfo info)
      throws Exception {
    RecordsChanged.Record customer = customer(100000003, "MARY", "LEE", "IL", c -> {
      c.middleName().set("K");
      c.addressLine1().set("123 MAIN ST");
      c.addressLine2().set("APT 4B");
      c.addressLine3().set("BUILDING C");
      c.zipCode().set("60601");
      c.phoneNumber1().set("555-123-4567");
      c.phoneNumber2().set("555-765-4321");
      c.socialSecurityNumber().set(BigInteger.valueOf(333224444));
      c.governmentIssuedId().set("DL300000003");
      c.dateOfBirth().set("1988-11-30");
      c.eftAccountId().set("EFT0000003");
      c.ficoCreditScore().set(BigInteger.valueOf(680));
    });

    ExecutionPlan plan = plan(
        List.of(customer),
        List.of(), List.of(), List.of(), List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ExportRun::of, (run, check) -> {
      check.assertThat(run.customer(1))
          .as(D1)
          .isEqualTo(new ExportRun.Customer(
              100000003L, "MARY", "K", "LEE", List.of("123 MAIN ST", "APT 4B", "BUILDING C"),
              "IL", "USA", "60601", List.of("555-123-4567", "555-765-4321"), 333224444L,
              "DL300000003", "1988-11-30", "EFT0000003", "Y", 680));
      check.assertThat(run.returnCode()).as(F3).isZero();
    });

    runs.outputsMatch(same -> same
        .records(EXPFILE, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Input records ---------------------------------------------------------------
  //
  // Each builder takes the values the cases vary most and fills the rest of the record with the
  // values below. A case changes any other field in the last argument.

  // No address lines or second phone number; the SSN is the customer's id and the government id
  // is "DL" followed by it.
  private static RecordsChanged.Record customer(
      long id, String firstName, String lastName, String state, Consumer<CustomerLayout> change) {
    CustomerLayout c = new CustomerLayout();
    c.customerNumber().set(BigInteger.valueOf(id));
    c.firstName().set(firstName);
    c.lastName().set(lastName);
    c.stateCode().set(state);
    c.countryCode().set("USA");
    c.zipCode().set("90001");
    c.phoneNumber1().set("555-400-0001");
    c.socialSecurityNumber().set(BigInteger.valueOf(id));
    c.governmentIssuedId().set("DL" + id);
    c.dateOfBirth().set("1980-01-01");
    c.eftAccountId().set("EFT0000001");
    c.primaryCardHolderIndicator().set("Y");
    c.ficoCreditScore().set(BigInteger.valueOf(700));
    change.accept(c);
    return vsam(c.getBytes(), 0, 9);
  }

  // An active account with nothing credited or debited in the current cycle.
  private static RecordsChanged.Record account(long id, String balance) {
    return account(id, balance, a -> {});
  }

  private static RecordsChanged.Record account(
      long id, String balance, Consumer<AccountLayout> change) {
    AccountLayout a = new AccountLayout();
    a.accountNumber().set(BigInteger.valueOf(id));
    a.activeStatus().set("Y");
    a.currentBalance().set(new BigDecimal(balance));
    a.creditLimit().set(new BigDecimal("5000.00"));
    a.cashCreditLimit().set(new BigDecimal("1000.00"));
    a.openDate().set("2021-06-01");
    a.expirationDate().set("2026-06-01");
    a.reissueDate().set("2023-06-01");
    a.cycleCredit().set(new BigDecimal("0.00"));
    a.cycleDebit().set(new BigDecimal("0.00"));
    a.zipCode().set("90001");
    a.disclosureGroup().set("GOLD");
    change.accept(a);
    return vsam(a.getBytes(), 0, 11);
  }

  private static RecordsChanged.Record xref(String cardNumber, long customerId, long accountId) {
    CardCrossReferenceLayout x = new CardCrossReferenceLayout();
    x.cardNumber().set(cardNumber);
    x.customerNumber().set(BigInteger.valueOf(customerId));
    x.accountNumber().set(BigInteger.valueOf(accountId));
    return vsam(x.getBytes(), 0, 16);
  }

  // An online purchase (type DR) at ACME CORP in Los Angeles, made at 09:00:00 on the day of the
  // export and processed a second later.
  private static RecordsChanged.Record transaction(String id, String cardNumber, String amount) {
    return transaction(id, cardNumber, amount, t -> {});
  }

  private static RecordsChanged.Record transaction(
      String id, String cardNumber, String amount, Consumer<TransactionLayout> change) {
    TransactionLayout t = new TransactionLayout();
    t.id().set(id);
    t.typeCode().set("DR");
    t.categoryCode().set(BigInteger.valueOf(1000));
    t.source().set("ONLINE");
    t.description().set("Purchase");
    t.amount().set(new BigDecimal(amount));
    t.merchantId().set(BigInteger.valueOf(999000001));
    t.merchantName().set("ACME CORP");
    t.merchantCity().set("LOS ANGELES");
    t.merchantZip().set("90001");
    t.cardNumber().set(cardNumber);
    t.originTimestamp().set("2024-01-15T09:00:00.000000");
    t.processingTimestamp().set("2024-01-15T09:00:01.000000");
    change.accept(t);
    return vsam(t.getBytes(), 0, 16);
  }

  // An active card with security code 456, expiring on 2026-06-01.
  private static RecordsChanged.Record card(String cardNumber, long accountId, String embossedName) {
    return card(cardNumber, accountId, embossedName, d -> {});
  }

  private static RecordsChanged.Record card(
      String cardNumber, long accountId, String embossedName, Consumer<CardLayout> change) {
    CardLayout card = new CardLayout();
    card.cardNumber().set(cardNumber);
    card.accountNumber().set(BigInteger.valueOf(accountId));
    card.verificationCode().set(BigInteger.valueOf(456));
    card.embossedName().set(embossedName);
    card.expirationDate().set("2026-06-01");
    card.activeStatus().set("Y");
    change.accept(card);
    return vsam(card.getBytes(), 0, 16);
  }
}
