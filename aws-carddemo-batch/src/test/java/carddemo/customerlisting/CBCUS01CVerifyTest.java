package carddemo.customerlisting;

import static carddemo.customerlisting.Cbcus01cRules.A1;
import static carddemo.customerlisting.Cbcus01cRules.B1;
import static carddemo.customerlisting.Cbcus01cRules.B2;
import static carddemo.customerlisting.Cbcus01cRules.C1;
import static carddemo.customerlisting.Cbcus01cRules.D1;
import static carddemo.customerlisting.CustomerListing.END;
import static carddemo.customerlisting.CustomerListing.START;

import carddemo.programs.BothRuns;
import carddemo.records.CustomerLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleMask;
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
 * Runs CBCUS01C, which prints every customer of the customer file, as the original COBOL program
 * and as the Java on the same input, and checks what each printed.
 */
@Tag("mobuild")
class CBCUS01CVerifyTest {

  static final NameRef<VsamFile> CUSTFILE = NameRef.of("CUSTFILE", VsamFile.class);

  // CUSTFILE KSDS: primary key = CUST-ID, offset 0, length 9 (PIC 9(09) DISPLAY).
  private static final VsamClusterDefinition CUSTFILE_CLUSTER =
      VsamClusterDefinition.builder("CUSTIDX")
          .primaryKey("pk", 0, 9)
          .build();

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(
            CUSTFILE,
            Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS", CUSTFILE_CLUSTER))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBCUS01C", CustomerFileListing::new, plan, tmp, info);
  }

  /**
   * One customer, 100000001, JOHN Q PUBLIC, with every field filled except the second and third
   * address lines and the second phone number.
   */
  @Test
  @DisplayName(
      "Customer 100000001, JOHN Q PUBLIC, is printed as a 500-character line holding its whole"
          + " record, blank end included")
  void oneCustomerIsPrintedAsItsWholeRecord(@TempDir Path tmp, TestInfo info) throws Exception {
    CustomerLayout cust =
        customer(
            100000001L, "JOHN", "Q", "PUBLIC",
            address("123 MAIN ST", "NY", "10001"),
            phone("212-555-1234"),
            identity(123456789L, "DL123456", "1980-01-15"),
            eftAccount("ACC001"), primaryCardHolder("Y"), creditScore(750));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(State.of(RecordsContent.of(CUSTFILE, List.of(stored(cust)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      // The customer's whole record as stored, field by field.
      String john =
          "100000001" + "JOHN                     " + "Q                        "
              + "PUBLIC                   " + "123 MAIN ST                                       "
              + " ".repeat(100) + "NY" + "USA" + "10001     "
              + "212-555-1234   " + " ".repeat(15) + "123456789" + "DL123456            "
              + "1980-01-15" + "ACC001    " + "Y" + "750" + " ".repeat(168);
      check.assertThat(run.customerLines()).as(B1 + "; " + B2).containsExactly(john, john);
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** A customer file that exists and holds no customer. */
  @Test
  @DisplayName("An empty customer file prints only the start and end lines and returns 0")
  void emptyCustomerFilePrintsOnlyTheStartAndEndLines(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(State.of(RecordsContent.of(CUSTFILE, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      check.assertThat(run.printedLines()).as(A1).containsExactly(START, END);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** No customer file at all. */
  @Test
  @DisplayName(
      "A missing customer file prints ERROR OPENING CUSTFILE and cancels the run with return code"
          + " 231")
  void missingCustomerFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(State.of(Absent.of(CUSTFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(D1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(D1)
          .containsSubsequence("ERROR OPENING CUSTFILE", "ABENDING PROGRAM")
          .doesNotContain(END);
    });

    // The run is canceled: compare the exit code and the printed output only.
    // The original's abend service writes one line to the error stream; the mask leaves it out of
    // the comparison.
    runs.outputsMatch(same -> same
        .exitCodes()
        .console(ConsoleBytes.masking(ConsoleMask.of("CEE3ABD: abend code \\d+\n?"))));
  }

  /** Three customers, 100000001, 100000002 and 999999999, added to the file in that order. */
  @Test
  @DisplayName(
      "Customers 100000001, 100000002 and 999999999 are each printed twice in a row (as the"
          + " original behaves)")
  void threeCustomersArePrintedTwiceEachInARow(@TempDir Path tmp, TestInfo info) throws Exception {
    CustomerLayout cust1 =
        customer(
            100000001L, "ALICE", "B", "COOPER",
            address("1 BROADWAY", "NY", "10004"),
            phone("212-555-0001"),
            identity(111111111L, "DL000001", "1970-01-01"),
            eftAccount("EFT001"), primaryCardHolder("Y"), creditScore(800));
    CustomerLayout cust2 =
        customer(
            100000002L, "BOB", "C", "SMITH",
            address("2 MAIN AVE", "CA", "90001"),
            phone("310-555-0002"),
            identity(222222222L, "DL000002", "1980-12-31"),
            eftAccount("EFT002"), primaryCardHolder("N"), creditScore(0));
    // No middle name and no phone number.
    CustomerLayout cust3 =
        customer(
            999999999L, "ZARA", "", "ZONE",
            address("999 LAST ST", "TX", "00000"),
            identity(999999999L, "DL999999", "1999-09-09"),
            eftAccount("EFT999"), primaryCardHolder("Y"), creditScore(999));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(
                    RecordsContent.of(
                        CUSTFILE, List.of(stored(cust1), stored(cust2), stored(cust3)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      // Each customer's whole record as stored, field by field.
      String alice =
          "100000001" + "ALICE                    " + "B                        "
              + "COOPER                   " + "1 BROADWAY                                        "
              + " ".repeat(100) + "NY" + "USA" + "10004     "
              + "212-555-0001   " + " ".repeat(15) + "111111111" + "DL000001            "
              + "1970-01-01" + "EFT001    " + "Y" + "800" + " ".repeat(168);
      String bob =
          "100000002" + "BOB                      " + "C                        "
              + "SMITH                    " + "2 MAIN AVE                                        "
              + " ".repeat(100) + "CA" + "USA" + "90001     "
              + "310-555-0002   " + " ".repeat(15) + "222222222" + "DL000002            "
              + "1980-12-31" + "EFT002    " + "N" + "000" + " ".repeat(168);
      String zara =
          "999999999" + "ZARA                     " + " ".repeat(25)
              + "ZONE                     " + "999 LAST ST                                       "
              + " ".repeat(100) + "TX" + "USA" + "00000     "
              + " ".repeat(30) + "999999999" + "DL999999            "
              + "1999-09-09" + "EFT999    " + "Y" + "999" + " ".repeat(168);
      check.assertThat(run.customerLines())
          .as(B2 + "; " + C1 + "; " + B1)
          .containsExactly(alice, alice, bob, bob, zara, zara);
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One customer, number 1, whose social security number and credit score are zero. */
  @Test
  @DisplayName("Customer number 1 is printed as 000000001 at the start of its 500-character line")
  void customerNumberOneIsPrintedWithLeadingZeros(@TempDir Path tmp, TestInfo info) throws Exception {
    // No middle name, phone number, government id or bank account.
    CustomerLayout cust =
        customer(
            1L, "BOUNDARY", "", "TEST",
            address("1 BOUNDARY RD", "TX", "00001"),
            identity(0L, "", "0001-01-01"),
            primaryCardHolder("N"), creditScore(0));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(State.of(RecordsContent.of(CUSTFILE, List.of(stored(cust)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      // The customer's whole record as stored, field by field.
      String boundary =
          "000000001" + "BOUNDARY                 " + " ".repeat(25)
              + "TEST                     " + "1 BOUNDARY RD                                     "
              + " ".repeat(100) + "TX" + "USA" + "00001     "
              + " ".repeat(30) + "000000000" + " ".repeat(20)
              + "0001-01-01" + " ".repeat(10) + "N" + "000" + " ".repeat(168);
      check.assertThat(run.customerLines()).as(B1 + "; " + B2).containsExactly(boundary, boundary);
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Three customers added to the customer file out of number order: 300000003 first, then 100000001,
   * then 200000002.
   */
  @Test
  @DisplayName(
      "Customers added as 300000003, 100000001 and 200000002 are printed in number order, 100000001"
          + " first")
  void customersAddedOutOfOrderArePrintedInNumberOrder(@TempDir Path tmp, TestInfo info)
      throws Exception {
    CustomerLayout cust3 =
        customer(
            300000003L, "CAROL", "D", "EVANS",
            address("3 ELM ST", "IL", "60601"),
            phone("312-555-0003"),
            identity(333333333L, "DL000003", "1990-03-03"),
            eftAccount("EFT003"), primaryCardHolder("Y"), creditScore(700));
    CustomerLayout cust1 =
        customer(
            100000001L, "ADAM", "E", "FOSTER",
            address("1 OAK ST", "NY", "10001"),
            phone("212-555-0001"),
            identity(111111111L, "DL000001", "1971-01-01"),
            eftAccount("EFT001"), primaryCardHolder("N"), creditScore(650));
    CustomerLayout cust2 =
        customer(
            200000002L, "BETH", "F", "GRANT",
            address("2 PINE ST", "CA", "90002"),
            phone("310-555-0002"),
            identity(222222222L, "DL000002", "1982-02-02"),
            eftAccount("EFT002"), primaryCardHolder("Y"), creditScore(720));

    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            // Given to the file in this order, which is not the order of their numbers.
            .initialState(
                State.of(
                    RecordsContent.of(
                        CUSTFILE, List.of(stored(cust3), stored(cust1), stored(cust2)))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CustomerListing::of, (run, check) -> {
      // Each customer's whole record as stored, field by field.
      String adam =
          "100000001" + "ADAM                     " + "E                        "
              + "FOSTER                   " + "1 OAK ST                                          "
              + " ".repeat(100) + "NY" + "USA" + "10001     "
              + "212-555-0001   " + " ".repeat(15) + "111111111" + "DL000001            "
              + "1971-01-01" + "EFT001    " + "N" + "650" + " ".repeat(168);
      String beth =
          "200000002" + "BETH                     " + "F                        "
              + "GRANT                    " + "2 PINE ST                                         "
              + " ".repeat(100) + "CA" + "USA" + "90002     "
              + "310-555-0002   " + " ".repeat(15) + "222222222" + "DL000002            "
              + "1982-02-02" + "EFT002    " + "Y" + "720" + " ".repeat(168);
      String carol =
          "300000003" + "CAROL                    " + "D                        "
              + "EVANS                    " + "3 ELM ST                                          "
              + " ".repeat(100) + "IL" + "USA" + "60601     "
              + "312-555-0003   " + " ".repeat(15) + "333333333" + "DL000003            "
              + "1990-03-03" + "EFT003    " + "Y" + "700" + " ".repeat(168);
      check.assertThat(run.customerLines())
          .as(C1 + "; " + B2 + "; " + B1)
          .containsExactly(adam, adam, beth, beth, carol, carol);
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  // --- Builders for the cases above -------------------------------------------

  /**
   * A customer with the given number and name, living in the USA. Unless a detail says otherwise,
   * every other text field is blank, the social security number and credit score are zero, and the
   * customer is a primary card holder.
   */
  @SafeVarargs
  private static CustomerLayout customer(
      long id, String first, String middle, String last, Consumer<CustomerLayout>... details) {
    CustomerLayout cust = new CustomerLayout();
    cust.customerNumber().set(BigInteger.valueOf(id));
    cust.firstName().set(first);
    cust.middleName().set(middle);
    cust.lastName().set(last);
    cust.addressLine1().set("");
    cust.addressLine2().set("");
    cust.addressLine3().set("");
    cust.stateCode().set("");
    cust.countryCode().set("USA");
    cust.zipCode().set("");
    cust.phoneNumber1().set("");
    cust.phoneNumber2().set("");
    cust.socialSecurityNumber().set(BigInteger.valueOf(0L));
    cust.governmentIssuedId().set("");
    cust.dateOfBirth().set("");
    cust.eftAccountId().set("");
    cust.primaryCardHolderIndicator().set("Y");
    cust.ficoCreditScore().set(BigInteger.valueOf(0L));
    for (Consumer<CustomerLayout> detail : details) {
      detail.accept(cust);
    }
    return cust;
  }

  /** The first address line, state and zip code; the second and third address lines stay blank. */
  private static Consumer<CustomerLayout> address(String line1, String state, String zip) {
    return cust -> {
      cust.addressLine1().set(line1);
      cust.stateCode().set(state);
      cust.zipCode().set(zip);
    };
  }

  /** The first phone number; the second stays blank. */
  private static Consumer<CustomerLayout> phone(String number) {
    return cust -> cust.phoneNumber1().set(number);
  }

  private static Consumer<CustomerLayout> identity(
      long socialSecurityNumber, String governmentId, String dateOfBirth) {
    return cust -> {
      cust.socialSecurityNumber().set(BigInteger.valueOf(socialSecurityNumber));
      cust.governmentIssuedId().set(governmentId);
      cust.dateOfBirth().set(dateOfBirth);
    };
  }

  private static Consumer<CustomerLayout> eftAccount(String id) {
    return cust -> cust.eftAccountId().set(id);
  }

  private static Consumer<CustomerLayout> primaryCardHolder(String yesOrNo) {
    return cust -> cust.primaryCardHolderIndicator().set(yesOrNo);
  }

  private static Consumer<CustomerLayout> creditScore(long score) {
    return cust -> cust.ficoCreditScore().set(BigInteger.valueOf(score));
  }

  /** The customer as the customer file holds it, keyed by its first 9 bytes, its number. */
  private static RecordsChanged.Record stored(CustomerLayout cust) {
    byte[] image = cust.getBytes();
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 9), image);
  }
}
