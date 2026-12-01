package carddemo.dataimport;

import static carddemo.dataimport.CbimportRules.A1;
import static carddemo.dataimport.CbimportRules.B1;
import static carddemo.dataimport.CbimportRules.B2;
import static carddemo.dataimport.CbimportRules.B3;
import static carddemo.dataimport.CbimportRules.C1;
import static carddemo.dataimport.CbimportRules.C2;
import static carddemo.dataimport.CbimportRules.C3;
import static carddemo.dataimport.CbimportRules.C4;
import static carddemo.dataimport.CbimportRules.C5;
import static carddemo.dataimport.CbimportRules.D1;
import static carddemo.dataimport.CbimportRules.D2;
import static carddemo.dataimport.CbimportRules.D3;
import static carddemo.dataimport.CbimportRules.E1;
import static carddemo.dataimport.CbimportRules.F1;
import static carddemo.dataimport.CbimportRules.F2;
import static carddemo.dataimport.CbimportRules.F3;
import static org.assertj.core.api.Assertions.tuple;

import carddemo.programs.BothRuns;
import carddemo.dataimport.ImportRun.Account;
import carddemo.dataimport.ImportRun.Card;
import carddemo.dataimport.ImportRun.CrossReference;
import carddemo.dataimport.ImportRun.Customer;
import carddemo.dataimport.ImportRun.ErrorRecord;
import carddemo.dataimport.ImportRun.Transaction;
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
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import carddemo.records.ExportRecordLayout;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the original CBIMPORT program (CBIMPORT job, STEP01) and the Java on the same input, checks
 * what each run shows, then compares the two runs.
 */
@Tag("mobuild")
class CBIMPORTVerifyTest {

  // Clock fixed at 2024-01-15T10:00:00Z, so the printed import date and time and each error
  // record's time stamp are the same on every run.
  private static final Instant FIXED_CLOCK = Instant.parse("2024-01-15T10:00:00Z");

  // --- Files ------------------------------------------------------------------

  // EXPFILE: keyed VSAM file AWS.M2.CARDDEMO.EXPORT.DATA; the key is the 4-byte sequence number
  // at offset 27.
  static final NameRef<VsamFile> EXPFILE  = NameRef.of("EXPFILE",  VsamFile.class);
  static final NameRef<FlatFile> CUSTOUT  = NameRef.of("CUSTOUT",  FlatFile.class);
  static final NameRef<FlatFile> ACCTOUT  = NameRef.of("ACCTOUT",  FlatFile.class);
  static final NameRef<FlatFile> XREFOUT  = NameRef.of("XREFOUT",  FlatFile.class);
  static final NameRef<FlatFile> TRNXOUT  = NameRef.of("TRNXOUT",  FlatFile.class);
  // CARDOUT is given to both programs so card records can be imported; the job on the mainframe
  // has no such file.
  static final NameRef<FlatFile> CARDOUT  = NameRef.of("CARDOUT",  FlatFile.class);
  static final NameRef<FlatFile> ERROUT   = NameRef.of("ERROUT",   FlatFile.class);

  // --- VSAM cluster definition ------------------------------------------------

  // EXPFILE is read in key order; its key is the 4-byte sequence number at offset 27 of each
  // 500-byte export record, as the export file is defined.
  private static final VsamClusterDefinition EXPFILE_CLUSTER =
      VsamClusterDefinition.builder("AWS.M2.CARDDEMO.EXPORT.DATA")
          .primaryKey("pk", 27, 4)
          .build();

  // --- Bindings ---------------------------------------------------------------

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(EXPFILE,  Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.EXPORT.DATA", EXPFILE_CLUSTER))
        .bind(CUSTOUT,  Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CUSTDATA.IMPORT", Codecs.fixed(500)))
        .bind(ACCTOUT,  Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.ACCTDATA.IMPORT", Codecs.fixed(300)))
        .bind(XREFOUT,  Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CARDXREF.IMPORT", Codecs.fixed(50)))
        .bind(TRNXOUT,  Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.IMPORT", Codecs.fixed(350)))
        .bind(CARDOUT,  Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.CARDDATA.IMPORT", Codecs.fixed(150)))
        .bind(ERROUT,   Disposition.OUTPUT,
            new FlatFileDefinition("AWS.M2.CARDDEMO.IMPORT.ERRORS",   Codecs.fixed(132)))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBIMPORT", CustomerDataImport::new, plan, tmp, info);
  }

  // --- An empty export file ---------------------------------------------------

  /** An export file that holds no records. */
  @Test
  @DisplayName("An empty export file still prints every end line, all eight counts 000000000")
  void emptyExportFileStillPrintsEveryCountAsZero(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of());

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.printedLines())
          .as(F1 + "; " + F3)
          .endsWith(
              "CBIMPORT: Import validation completed",
              "CBIMPORT: No validation errors detected",
              "CBIMPORT: Import completed",
              "CBIMPORT: Total Records Read: 000000000",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
      check.assertThat(run.printedLines())
          .as(A1)
          .startsWith(
              "CBIMPORT: Starting Customer Data Import",
              "CBIMPORT: Import Date: 2024-01-15",
              "CBIMPORT: Import Time: 10:00:00");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Export records ---------------------------------------------------------

  // The key is the 4-byte sequence number at offset 27 of the export record.
  private static RecordsChanged.Record expRecord(ExportRecordLayout rec) {
    byte[] image = rec.getBytes();
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 27, 31), image);
  }

  // Each exported(...) builder writes one export record of the matching type (C, A, X, T or D)
  // with the given sequence number, carrying every field of the customer, account,
  // cross-reference, transaction or card it is given. The same values, written the same way,
  // are what a case expects to find in the matching output file.

  private static RecordsChanged.Record exported(int sequence, Customer customer) {
    return exportedAs("C", sequence, customer);
  }

  // A customer's fields under a type letter of the case's choosing.
  private static RecordsChanged.Record exportedAs(String type, int sequence, Customer customer) {
    ExportRecordLayout rec = blankRecord(type, sequence);
    var data = rec.customerData();
    data.customerNumber().set(BigInteger.valueOf(customer.id()));
    data.firstName().set(customer.firstName());
    data.middleName().set(customer.middleName());
    data.lastName().set(customer.lastName());
    for (int i = 0; i < customer.addressLines().size(); i++) {
      data.addressLines().get(i).addressLine().set(customer.addressLines().get(i));
    }
    data.stateCode().set(customer.state());
    data.countryCode().set(customer.country());
    data.zipCode().set(customer.zip());
    for (int i = 0; i < customer.phoneNumbers().size(); i++) {
      data.phoneNumbers().get(i).phoneNumber().set(customer.phoneNumbers().get(i));
    }
    data.socialSecurityNumber().set(BigInteger.valueOf(customer.ssn()));
    data.governmentIssuedId().set(customer.governmentId());
    data.dateOfBirth().set(customer.birthDate());
    data.eftAccountId().set(customer.eftAccountId());
    data.primaryCardHolderIndicator().set(customer.primaryCardHolder());
    data.ficoCreditScore().set(BigInteger.valueOf(customer.creditScore()));
    return expRecord(rec);
  }

  private static RecordsChanged.Record exported(int sequence, Account account) {
    ExportRecordLayout rec = blankRecord("A", sequence);
    var data = rec.accountData();
    data.accountNumber().set(BigInteger.valueOf(account.id()));
    data.activeStatus().set(account.activeStatus());
    data.currentBalance().set(new BigDecimal(account.balance()));
    data.creditLimit().set(new BigDecimal(account.creditLimit()));
    data.cashCreditLimit().set(new BigDecimal(account.cashCreditLimit()));
    data.openDate().set(account.openDate());
    data.expirationDate().set(account.expiryDate());
    data.reissueDate().set(account.reissueDate());
    data.cycleCredit().set(new BigDecimal(account.cycleCredit()));
    data.cycleDebit().set(new BigDecimal(account.cycleDebit()));
    data.zipCode().set(account.zip());
    data.disclosureGroup().set(account.groupId());
    return expRecord(rec);
  }

  private static RecordsChanged.Record exported(int sequence, CrossReference crossReference) {
    ExportRecordLayout rec = blankRecord("X", sequence);
    var data = rec.cardCrossReferenceData();
    data.cardNumber().set(crossReference.cardNumber());
    data.customerNumber().set(BigInteger.valueOf(crossReference.customerId()));
    data.accountNumber().set(BigInteger.valueOf(crossReference.accountId()));
    return expRecord(rec);
  }

  private static RecordsChanged.Record exported(int sequence, Transaction transaction) {
    ExportRecordLayout rec = blankRecord("T", sequence);
    var data = rec.transactionData();
    data.id().set(transaction.id());
    data.typeCode().set(transaction.typeCode());
    data.categoryCode().set(BigInteger.valueOf(transaction.categoryCode()));
    data.source().set(transaction.source());
    data.description().set(transaction.description());
    data.amount().set(new BigDecimal(transaction.amount()));
    data.merchantId().set(BigInteger.valueOf(transaction.merchantId()));
    data.merchantName().set(transaction.merchantName());
    data.merchantCity().set(transaction.merchantCity());
    data.merchantZip().set(transaction.merchantZip());
    data.cardNumber().set(transaction.cardNumber());
    data.originTimestamp().set(transaction.originalTimestamp());
    data.processingTimestamp().set(transaction.processedTimestamp());
    return expRecord(rec);
  }

  private static RecordsChanged.Record exported(int sequence, Card card) {
    ExportRecordLayout rec = blankRecord("D", sequence);
    var data = rec.cardData();
    data.cardNumber().set(card.number());
    data.accountNumber().set(BigInteger.valueOf(card.accountId()));
    data.verificationCode().set(BigInteger.valueOf(card.securityCode()));
    data.embossedName().set(card.embossedName());
    data.expirationDate().set(card.expiryDate());
    data.activeStatus().set(card.activeStatus());
    return expRecord(rec);
  }

  // A record that carries only a type letter and a sequence number, for types the import does
  // not know.
  private static RecordsChanged.Record recordOfType(String type, int sequence) {
    return expRecord(blankRecord(type, sequence));
  }

  private static ExportRecordLayout blankRecord(String type, int sequence) {
    ExportRecordLayout rec = new ExportRecordLayout();
    rec.initializeWithFiller();
    rec.kindCode().set(type);
    rec.sequenceNumber().set(BigInteger.valueOf(sequence));
    return rec;
  }

  // --- Standard plan builder for normal (non-abend) cases --------------------

  private static ExecutionPlan planWithRecords(List<RecordsChanged.Record> records) {
    return ExecutionPlan.builder()
        .bindings(bindings())
        .clock(FIXED_CLOCK)
        .initialState(
            State.of(
                RecordsContent.of(EXPFILE, records),
                Absent.of(CUSTOUT),
                Absent.of(ACCTOUT),
                Absent.of(XREFOUT),
                Absent.of(TRNXOUT),
                Absent.of(CARDOUT),
                Absent.of(ERROUT)))
        .observe(ObservationRequest.records(CUSTOUT))
        .observe(ObservationRequest.records(ACCTOUT))
        .observe(ObservationRequest.records(XREFOUT))
        .observe(ObservationRequest.records(TRNXOUT))
        .observe(ObservationRequest.records(CARDOUT))
        .observe(ObservationRequest.records(ERROUT))
        .observe(ObservationRequest.coverage())
        .build();
  }

  // --- One record of each type, and the printed lines -------------------------

  /**
   * One customer record, customer 100000001, with one address line and one phone number, run on a
   * clock fixed at 2024-01-15 10:00:00.
   */
  @Test
  @DisplayName(
      "A run prints its start line, then the clock's date as 2024-01-15 and its time as 10:00:00")
  void runPrintsItsStartLineThenTheImportDateAndTime(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Customer(100000001, "JOHN", "Q", "DOE", List.of("123 MAIN ST", "", ""),
            "NY", "USA", "10001", List.of("555-123-4567", ""), 123456789, "DL123456789",
            "1980-06-15", "EFT0000001", "Y", 750))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.printedLines())
          .as(A1)
          .startsWith(
              "CBIMPORT: Starting Customer Data Import",
              "CBIMPORT: Import Date: 2024-01-15",
              "CBIMPORT: Import Time: 10:00:00");
      check.assertThat(run.customers())
          .as(C1)
          .containsExactly(
              new Customer(100000001, "JOHN", "Q", "DOE", List.of("123 MAIN ST", "", ""), "NY",
                  "USA", "10001", List.of("555-123-4567", ""), 123456789, "DL123456789",
                  "1980-06-15", "EFT0000001", "Y", 750));
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000001",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One account record, account 12345678901, with a balance of -12,345.67 and a cycle debit of
   * -250.00.
   */
  @Test
  @DisplayName(
      "An account's balance of -12,345.67 is written as -12,345.67, its sign and cents kept")
  void accountKeepsItsNegativeBalanceAndCents(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Account(12345678901L, "Y", "-12345.67", "50000.00", "10000.00",
            "2020-01-01", "2027-01-01", "2024-01-01", "500.00", "-250.00", "10001", "GOLD"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.accounts())
          .as(C2)
          .containsExactly(
              new Account(12345678901L, "Y", "-12345.67", "50000.00", "10000.00", "2020-01-01",
                  "2027-01-01", "2024-01-01", "500.00", "-250.00", "10001", "GOLD"));
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000001",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** One card cross-reference record for card 4111111111111111. */
  @Test
  @DisplayName(
      "A cross-reference keeps card 4111111111111111, customer 100000001 and account 12345678901")
  void crossReferenceKeepsItsCardCustomerAndAccount(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new CrossReference("4111111111111111", 100000001, 12345678901L))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.crossReferences())
          .as(C3)
          .containsExactly(new CrossReference("4111111111111111", 100000001, 12345678901L));
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000001",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** One transaction record, transaction TXN0000000000001, with an amount of -500.00. */
  @Test
  @DisplayName("A transaction of -500.00 is written as -500.00, with every other field unchanged")
  void transactionKeepsItsNegativeAmount(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Transaction("TXN0000000000001", "DR", 1234, "ONLINE",
            "Purchase at merchant", "-500.00", 999000001, "ACME CORP", "NEW YORK", "10001",
            "4111111111111111", "2024-01-15T09:00:00.000000", "2024-01-15T09:00:01.000000"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactions())
          .as(C4)
          .containsExactly(
              new Transaction("TXN0000000000001", "DR", 1234, "ONLINE", "Purchase at merchant",
                  "-500.00", 999000001, "ACME CORP", "NEW YORK", "10001", "4111111111111111",
                  "2024-01-15T09:00:00.000000", "2024-01-15T09:00:01.000000"));
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000001",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** One card record, card 4111111111111111 of account 12345678901, with security code 123. */
  @Test
  @DisplayName(
      "A card record keeps card 4111111111111111, security code 123 and its other fields"
          + " unchanged")
  void cardKeepsEveryFieldOfItsExportRecord(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1,
            new Card("4111111111111111", 12345678901L, 123, "JOHN Q DOE", "2027-01-01", "Y"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.cards())
          .as(C5)
          .containsExactly(
              new Card("4111111111111111", 12345678901L, 123, "JOHN Q DOE", "2027-01-01", "Y"));
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000001",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** One record of type Z, a type the import does not know, with sequence number 1. */
  @Test
  @DisplayName(
      "A record of unknown type Z becomes one 132-character error line with sequence number"
          + " 0000001")
  void unknownTypeBecomesOneErrorLine(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(recordOfType("Z", 1)));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(B2).isZero();
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().stripTrailing())
          .containsExactly(
              "2024011510000000+0000     |Z|0000001|Unknown record type encountered");
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().length())
          .containsExactly(132);
      check.assertThat(run.errorRecord(1).timeStamp())
          .as(D2)
          .isEqualTo("2024011510000000+0000     ");
      check.assertThat(run.errorRecord(1).sequence()).as(D3).isEqualTo("0000001");
      check.assertThat(run.errorRecords()).as(B2).hasSize(1);
      check.assertThat(run.customers()).as(B2).isEmpty();
      check.assertThat(run.accounts()).as(B2).isEmpty();
      check.assertThat(run.crossReferences()).as(B2).isEmpty();
      check.assertThat(run.transactions()).as(B2).isEmpty();
      check.assertThat(run.cards()).as(B2).isEmpty();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000001",
              "CBIMPORT: Unknown Record Types: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Unknown types, an inactive account and a missing export file -----------

  /**
   * Six records: one of type Z, a type the import does not know, first in key order, then one
   * customer, account, cross-reference, transaction and card record.
   */
  @Test
  @DisplayName(
      "An unknown type Z is rejected and the 5 records after it are still imported, one in each"
          + " file")
  void unknownTypeIsRejectedAndTheRecordsAfterItAreImported(@TempDir Path tmp, TestInfo info) throws Exception {
    // In key order Z (1) comes first, then C, A, X, T and D (2 to 6): the run meets Z first.
    ExecutionPlan plan = planWithRecords(List.of(
        recordOfType("Z", 1),
        exported(2, new Customer(100000002, "ALICE", "", "SMITH", List.of("", "", ""), "CA",
            "USA", "90001", List.of("", ""), 987654321, "", "1990-03-20", "EFT0000002", "Y",
            680)),
        exported(3, new Account(99999999901L, "Y", "1000.00", "5000.00", "1000.00", "2021-06-01",
            "2026-06-01", "2023-06-01", "0.00", "0.00", "90001", "STD")),
        exported(4, new CrossReference("4111222233334444", 100000002, 99999999901L)),
        exported(5, new Transaction("TXN0000000000002", "CR", 5000, "BRANCH", "Payment received",
            "250.00", 0, "BRANCH PAYMENT", "LOS ANGELES", "90001", "4111222233334444",
            "2024-01-15T08:30:00.000000", "2024-01-15T08:30:01.000000")),
        exported(6,
            new Card("4111222233334444", 99999999901L, 456, "ALICE SMITH", "2026-06-01", "Y"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(B2).isZero();
      check.assertThat(run.errorRecords())
          .as(B2)
          .extracting(ErrorRecord::type, ErrorRecord::sequence)
          .containsExactly(tuple("Z", "0000001"));
      check.assertThat(run.customers()).as(B2).hasSize(1);
      check.assertThat(run.accounts()).as(B2).hasSize(1);
      check.assertThat(run.crossReferences()).as(B2).hasSize(1);
      check.assertThat(run.transactions()).as(B2).hasSize(1);
      check.assertThat(run.cards()).as(B2).hasSize(1);
      check.assertThat(run.customer(1).id()).as(B1).isEqualTo(100000002L);
      check.assertThat(run.account(1).id()).as(B1).isEqualTo(99999999901L);
      check.assertThat(run.crossReference(1).cardNumber()).as(B1).isEqualTo("4111222233334444");
      check.assertThat(run.transaction(1).id()).as(B1).isEqualTo("TXN0000000000002");
      check.assertThat(run.card(1).number()).as(B1).isEqualTo("4111222233334444");
      check.assertThat(run.printedLines())
          .as(F1 + "; " + F3)
          .endsWith(
              "CBIMPORT: Import validation completed",
              "CBIMPORT: No validation errors detected",
              "CBIMPORT: Import completed",
              "CBIMPORT: Total Records Read: 000000006",
              "CBIMPORT: Customers Imported: 000000001",
              "CBIMPORT: Accounts Imported: 000000001",
              "CBIMPORT: XRefs Imported: 000000001",
              "CBIMPORT: Transactions Imported: 000000001",
              "CBIMPORT: Cards Imported: 000000001",
              "CBIMPORT: Errors Written: 000000001",
              "CBIMPORT: Unknown Record Types: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** Three records of types P, Q and R, none of them a type the import knows. */
  @Test
  @DisplayName("After writing 3 error records the run still prints No validation errors detected (as the original behaves)")
  void rejectedRecordsStillEndWithNoValidationErrorsDetected(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = planWithRecords(
        List.of(recordOfType("P", 1), recordOfType("Q", 2), recordOfType("R", 3)));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.printedLines())
          .as(F2)
          .containsSubsequence(
              "CBIMPORT: No validation errors detected", "CBIMPORT: Errors Written: 000000003");
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().stripTrailing())
          .containsExactly(
              "2024011510000000+0000     |P|0000001|Unknown record type encountered",
              "2024011510000000+0000     |Q|0000002|Unknown record type encountered",
              "2024011510000000+0000     |R|0000003|Unknown record type encountered");
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().length())
          .containsOnly(132);
      check.assertThat(run.returnCode()).as(B2).isZero();
      check.assertThat(run.errorRecords()).as(B2).hasSize(3);
      check.assertThat(run.customers()).as(B2).isEmpty();
      check.assertThat(run.accounts()).as(B2).isEmpty();
      check.assertThat(run.crossReferences()).as(B2).isEmpty();
      check.assertThat(run.transactions()).as(B2).isEmpty();
      check.assertThat(run.cards()).as(B2).isEmpty();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000003",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000003",
              "CBIMPORT: Unknown Record Types: 000000003");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One account record, account 55555555501, inactive (status N), with every amount zero.
   */
  @Test
  @DisplayName(
      "An inactive account with every amount 0.00 is imported with status N and each amount 0.00")
  void inactiveAccountWithZeroAmountsIsImportedAsItIs(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Account(55555555501L, "N", "0.00", "0.00", "0.00", "2015-01-01",
            "2020-01-01", "2018-01-01", "0.00", "0.00", "00000", "NONE"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.accounts())
          .as(C2)
          .containsExactly(
              new Account(55555555501L, "N", "0.00", "0.00", "0.00", "2015-01-01", "2020-01-01",
                  "2018-01-01", "0.00", "0.00", "00000", "NONE"));
      check.assertThat(run.printedLines())
          .as(B1)
          .contains("CBIMPORT: Accounts Imported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** No export file at all; the run's plan looks at no file afterwards. */
  @Test
  @DisplayName("A missing export file cancels the run: its open error, then ABENDING PROGRAM, return code 1")
  void missingExportFileCancelsTheRunBeforeAnyRecordIsRead(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .clock(FIXED_CLOCK)
            .initialState(
                State.of(
                    Absent.of(EXPFILE),
                    Absent.of(CUSTOUT),
                    Absent.of(ACCTOUT),
                    Absent.of(XREFOUT),
                    Absent.of(TRNXOUT),
                    Absent.of(CARDOUT),
                    Absent.of(ERROUT)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(E1).isEqualTo(1);
      check.assertThat(run.printedLines())
          .as(E1)
          .anyMatch(line -> line.startsWith("ERROR: Cannot open EXPORT-INPUT, Status: "))
          .endsWith("CBIMPORT: ABENDING PROGRAM")
          .doesNotContain("CBIMPORT: Import completed");
      check.assertThat(run.printedLines())
          .as(A1)
          .startsWith("CBIMPORT: Starting Customer Data Import")
          .noneMatch(line -> line.startsWith("CBIMPORT: Import Date: "));
    });

    // Only the return code and the printed output are compared: when the original cancels
    // itself it also writes a report to the error stream, and the Java does not.
    runs.outputsMatch(same -> same.exitCodes().stdout());
  }

  // --- Largest and zero values, and two customers -----------------------------

  /**
   * One account record, account 99999999999, with each of its five amounts at 9,999,999,999.99.
   */
  @Test
  @DisplayName(
      "An account's amounts of 9,999,999,999.99, the largest its fields hold, are written"
          + " unchanged")
  void accountKeepsTheLargestAmountsItsFieldsHold(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Account(99999999999L, "Y", "9999999999.99", "9999999999.99",
            "9999999999.99", "1990-01-01", "2099-12-31", "2050-01-01", "9999999999.99",
            "9999999999.99", "99999", "PLATINUM"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.accounts())
          .as(C2)
          .containsExactly(
              new Account(99999999999L, "Y", "9999999999.99", "9999999999.99", "9999999999.99",
                  "1990-01-01", "2099-12-31", "2050-01-01", "9999999999.99", "9999999999.99",
                  "99999", "PLATINUM"));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One transaction record, transaction TXN0000000000003, with an amount of 0.00 and category
   * code 0.
   */
  @Test
  @DisplayName(
      "A transaction of 0.00 with category code 0 is written with amount 0.00 and category 0")
  void transactionKeepsAZeroAmountAndCategory(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Transaction("TXN0000000000003", "CR", 0, "ADJUST", "Zero adjustment",
            "0.00", 0, "INTERNAL", "ANYTOWN", "00000", "0000000000000000",
            "2024-01-15T10:00:00.000000", "2024-01-15T10:00:00.000000"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactions())
          .as(C4)
          .containsExactly(
              new Transaction("TXN0000000000003", "CR", 0, "ADJUST", "Zero adjustment", "0.00", 0,
                  "INTERNAL", "ANYTOWN", "00000", "0000000000000000", "2024-01-15T10:00:00.000000",
                  "2024-01-15T10:00:00.000000"));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One card record, card 0000000000000000 of account 10000000001, inactive (status N), with
   * security code 0.
   */
  @Test
  @DisplayName(
      "An inactive card with security code 0 is imported with status N and security code 0")
  void inactiveCardWithSecurityCodeZeroIsImportedAsItIs(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1,
            new Card("0000000000000000", 10000000001L, 0, "INACTIVE HOLDER", "2000-01-01", "N"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.cards())
          .as(C5)
          .containsExactly(
              new Card("0000000000000000", 10000000001L, 0, "INACTIVE HOLDER", "2000-01-01", "N"));
      check.assertThat(run.printedLines())
          .as(B1)
          .contains("CBIMPORT: Cards Imported: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** Two customer records, sequence numbers 1 and 2, for customers 100000010 and 100000011. */
  @Test
  @DisplayName("Two customer records are counted as 2 records read and 2 customers imported")
  void twoCustomerRecordsAreCountedAsTwoReadAndTwoImported(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Customer(100000010, "FIRST", "", "CUSTOMER", List.of("", "", ""), "TX",
            "USA", "75001", List.of("", ""), 111223333, "", "1975-11-30", "EFT0000010", "Y",
            800)),
        exported(2, new Customer(100000011, "SECOND", "", "CUSTOMER", List.of("", "", ""), "FL",
            "USA", "33001", List.of("", ""), 222334444, "", "1985-07-04", "EFT0000011", "N",
            620))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000002",
              "CBIMPORT: Customers Imported: 000000002",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
      check.assertThat(run.customers())
          .as(C1)
          .containsExactly(
              new Customer(100000010, "FIRST", "", "CUSTOMER", List.of("", "", ""), "TX", "USA",
                  "75001", List.of("", ""), 111223333, "", "1975-11-30", "EFT0000010", "Y", 800),
              new Customer(100000011, "SECOND", "", "CUSTOMER", List.of("", "", ""), "FL", "USA",
                  "33001", List.of("", ""), 222334444, "", "1985-07-04", "EFT0000011", "N", 620));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- More largest and zero values -------------------------------------------

  /**
   * One transaction record, transaction TXN9999999999999, with an amount of 999999999.99, category
   * code 9999 and merchant id 999999999.
   */
  @Test
  @DisplayName("A transaction of 999,999,999.99, the largest its field holds, is written unchanged")
  void transactionKeepsTheLargestAmountItsFieldHolds(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Transaction("TXN9999999999999", "CR", 9999, "SETTLE",
            "Max credit settlement", "999999999.99", 999999999, "MAX MERCHANT NAME", "MAX CITY",
            "99999", "9999999999999999", "2024-01-15T10:00:00.000000",
            "2024-01-15T10:00:00.000001"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.transactions())
          .as(C4)
          .containsExactly(
              new Transaction("TXN9999999999999", "CR", 9999, "SETTLE", "Max credit settlement",
                  "999999999.99", 999999999, "MAX MERCHANT NAME", "MAX CITY", "99999",
                  "9999999999999999", "2024-01-15T10:00:00.000000", "2024-01-15T10:00:00.000001"));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One card record, card 9999999999999999 of account 99999999999, active, with security code 999.
   */
  @Test
  @DisplayName("A card with security code 999, the largest the field holds, is written with 999")
  void cardKeepsSecurityCode999(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1,
            new Card("9999999999999999", 99999999999L, 999, "MAX CVV HOLDER", "2099-12-31", "Y"))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.cards())
          .as(C5)
          .containsExactly(
              new Card("9999999999999999", 99999999999L, 999, "MAX CVV HOLDER", "2099-12-31", "Y"));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One customer record, customer 100000099, with credit score 0 and SSN 0, and not the primary
   * card holder.
   */
  @Test
  @DisplayName("A customer with credit score 0 and SSN 0 is written with both still 0")
  void customerWithCreditScoreAndSsnZeroIsImportedAsItIs(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Customer(100000099, "MINIMAL", "Z", "HOLDER", List.of("", "", ""), "AK",
            "USA", "00000", List.of("", ""), 0, "NONE", "2000-01-01", "EFT0000000", "N", 0))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.customers())
          .as(C1)
          .containsExactly(
              new Customer(100000099, "MINIMAL", "Z", "HOLDER", List.of("", "", ""), "AK", "USA",
                  "00000", List.of("", ""), 0, "NONE", "2000-01-01", "EFT0000000", "N", 0));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One customer record whose id and SSN are 999999999 and credit score 999, the largest each
   * field holds.
   */
  @Test
  @DisplayName("A customer with id and SSN 999999999 and credit score 999 is written unchanged")
  void customerKeepsTheLargestIdSsnAndCreditScore(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Customer(999999999, "MAX", "M", "BOUNDARY", List.of("", "", ""), "WY",
            "USA", "99999", List.of("", ""), 999999999, "MAX000000000000", "1900-01-01",
            "EFT9999999", "Y", 999))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.customers())
          .as(C1)
          .containsExactly(
              new Customer(999999999, "MAX", "M", "BOUNDARY", List.of("", "", ""), "WY", "USA",
                  "99999", List.of("", ""), 999999999, "MAX000000000000", "1900-01-01",
                  "EFT9999999", "Y", 999));
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  // --- Key order, error numbering, letter case and address lines --------------

  /**
   * Two customer records loaded out of key order: sequence number 256 (customer 100000020) first,
   * then sequence number 2 (customer 100000030).
   */
  @Test
  @DisplayName(
      "Customers loaded as sequence 256 then 2 are imported in key order: customer 100000030 first")
  void recordsAreImportedInSequenceOrderNotLoadOrder(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(256, new Customer(100000020, "LOADED", "", "FIRST", List.of("", "", ""), "OH",
            "USA", "43001", List.of("", ""), 333445555, "", "1970-02-02", "EFT0000020", "Y",
            710)),
        exported(2, new Customer(100000030, "LOADED", "", "SECOND", List.of("", "", ""), "PA",
            "USA", "15001", List.of("", ""), 444556666, "", "1982-08-08", "EFT0000030", "N",
            650))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.customers())
          .as(B3)
          .extracting(Customer::id)
          .containsExactly(100000030L, 100000020L);
      check.assertThat(run.returnCode()).as(F1).isZero();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000002",
              "CBIMPORT: Customers Imported: 000000002",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000000",
              "CBIMPORT: Unknown Record Types: 000000000");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /** One record of type R, a type the import does not know, with sequence number 12,345,678. */
  @Test
  @DisplayName(
      "A rejected record numbered 12,345,678 is reported as 2345678 (as the original behaves)")
  void rejectedRecordNumberedAboveSevenDigitsKeepsItsLastSeven(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(recordOfType("R", 12345678)));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.errorRecord(1).sequence()).as(D3).isEqualTo("2345678");
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().stripTrailing())
          .containsExactly(
              "2024011510000000+0000     |R|2345678|Unknown record type encountered");
      check.assertThat(run.errorRecords())
          .as(D1)
          .extracting(record -> record.line().length())
          .containsExactly(132);
      check.assertThat(run.returnCode()).as(B2).isZero();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000001",
              "CBIMPORT: Customers Imported: 000000000",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000001",
              "CBIMPORT: Unknown Record Types: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * A record of type c (lower case) carrying customer 100000040, then two C records that carry
   * the same customer, 100000050.
   */
  @Test
  @DisplayName(
      "A lower-case c is rejected and two C records for one customer both go in: 2 customers, 1"
          + " unknown type")
  void lowerCaseTypeIsRejectedAndARepeatedCustomerIsImportedTwice(@TempDir Path tmp,
      TestInfo info) throws Exception {
    Customer repeated =
        new Customer(100000050, "REPEATED", "", "CUSTOMER", List.of("", "", ""), "MA", "USA",
            "02101", List.of("", ""), 666778888, "", "1965-12-12", "EFT0000050", "Y", 720);

    ExecutionPlan plan = planWithRecords(List.of(
        exportedAs("c", 1, new Customer(100000040, "LOWER", "", "CASE", List.of("", "", ""),
            "NJ", "USA", "07001", List.of("", ""), 555667777, "", "1991-04-04", "EFT0000040",
            "Y", 700)),
        exported(2, repeated),
        exported(3, repeated)));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.customers())
          .as(B1)
          .extracting(Customer::id)
          .containsExactly(100000050L, 100000050L);
      check.assertThat(run.errorRecords())
          .as(B2)
          .extracting(ErrorRecord::type, ErrorRecord::sequence)
          .containsExactly(tuple("c", "0000001"));
      check.assertThat(run.returnCode()).as(B2).isZero();
      check.assertThat(run.printedLines())
          .as(F3)
          .endsWith(
              "CBIMPORT: Total Records Read: 000000003",
              "CBIMPORT: Customers Imported: 000000002",
              "CBIMPORT: Accounts Imported: 000000000",
              "CBIMPORT: XRefs Imported: 000000000",
              "CBIMPORT: Transactions Imported: 000000000",
              "CBIMPORT: Cards Imported: 000000000",
              "CBIMPORT: Errors Written: 000000001",
              "CBIMPORT: Unknown Record Types: 000000001");
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }

  /**
   * One customer record, customer 100000060, with three different address lines and two
   * different phone numbers.
   */
  @Test
  @DisplayName(
      "A customer's third address line BUILDING 3 and second phone 555-100-0002 are each written"
          + " in their own place")
  void customerKeepsEachAddressLineAndPhoneNumberInItsPlace(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan = planWithRecords(List.of(
        exported(1, new Customer(100000060, "MARY", "K", "JONES",
            List.of("12 FIRST ST", "APT 2", "BUILDING 3"), "IL", "USA", "60601",
            List.of("555-100-0001", "555-100-0002"), 777889999, "DL600000060", "1988-09-09",
            "EFT0000060", "Y", 760))));

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(ImportRun::of, (run, check) -> {
      check.assertThat(run.customers())
          .as(C1)
          .containsExactly(
              new Customer(100000060, "MARY", "K", "JONES",
                  List.of("12 FIRST ST", "APT 2", "BUILDING 3"), "IL", "USA", "60601",
                  List.of("555-100-0001", "555-100-0002"), 777889999, "DL600000060",
                  "1988-09-09", "EFT0000060", "Y", 760));
      check.assertThat(run.returnCode()).as(F1).isZero();
    });

    runs.outputsMatch(same -> same
        .records(CUSTOUT, ComparisonPolicy.recordsChanged())
        .records(ACCTOUT, ComparisonPolicy.recordsChanged())
        .records(XREFOUT, ComparisonPolicy.recordsChanged())
        .records(TRNXOUT, ComparisonPolicy.recordsChanged())
        .records(CARDOUT, ComparisonPolicy.recordsChanged())
        .records(ERROUT, ComparisonPolicy.recordsChanged())
        .exitCodes().console());
  }
}
