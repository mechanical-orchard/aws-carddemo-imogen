package carddemo.cardlisting;

import static carddemo.cardlisting.CardListingRun.ABENDING;
import static carddemo.cardlisting.CardListingRun.END;
import static carddemo.cardlisting.CardListingRun.ERROR_OPENING;
import static carddemo.cardlisting.CardListingRun.START;
import static carddemo.cardlisting.Cbact02cRules.A1;
import static carddemo.cardlisting.Cbact02cRules.B1;
import static carddemo.cardlisting.Cbact02cRules.B2;
import static carddemo.cardlisting.Cbact02cRules.B3;
import static carddemo.cardlisting.Cbact02cRules.C1;

import carddemo.programs.BothRuns;
import carddemo.records.CardLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.ComparisonPolicy;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleMask;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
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
 * Runs CBACT02C, which lists every card of the card file, and its Java version on the same input,
 * states what each run shows, and compares the two runs byte for byte.
 */
@Tag("mobuild")
class CBACT02CVerifyTest {

  static final NameRef<VsamFile> CARDFILE = NameRef.of("CARDFILE", VsamFile.class);

  private static final VsamClusterDefinition CARDFILE_CLUSTER =
      VsamClusterDefinition.builder("CARDIDX")
          .primaryKey("pk", 0, 16)
          .build();

  private static DataResourceBindings bindings() {
    return DataResourceBindings.builder()
        .bind(CARDFILE, Disposition.INPUT,
            new VsamResourceDefinition("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS", CARDFILE_CLUSTER))
        .build();
  }

  // --- Run the original and the Java from one plan ----------------------------

  private static BothRuns runBoth(ExecutionPlan plan, Path tmp, TestInfo info) throws Exception {
    return BothRuns.run("CBACT02C", CardFileListing::new, plan, tmp, info);
  }

  // --- Card records -----------------------------------------------------------

  /**
   * An active card as the card file holds it, under its card number. The name is padded with
   * spaces to the 50 characters of its field.
   */
  private static RecordsChanged.Record card(
      String number, long account, long securityCode, String name, String expires) {
    return card(number, account, securityCode, name, expires, image -> {});
  }

  /** The same card, with its stored bytes changed before it goes into the file. */
  private static RecordsChanged.Record card(
      String number, long account, long securityCode, String name, String expires,
      Consumer<byte[]> change) {
    CardLayout card = new CardLayout();
    card.cardNumber().set(number);
    card.accountNumber().set(BigInteger.valueOf(account));
    card.verificationCode().set(BigInteger.valueOf(securityCode));
    card.embossedName().set(String.format("%-50s", name));
    card.expirationDate().set(expires);
    card.activeStatus().set("Y");
    byte[] image = card.getBytes();
    change.accept(image);
    return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image);
  }

  /** A card file that exists but holds no cards. */
  @Test
  @DisplayName("An empty card file prints just the start and end lines and returns 0")
  void emptyCardFilePrintsOnlyTheStartAndEndLines(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of())))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.printedLines()).as(A1).containsExactly(START, END);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One active card, 1234567890123456 on account 12345678901, with security code 123. */
  @Test
  @DisplayName(
      "Card 1234567890123456 is printed as one 150-character line holding its record exactly as"
          + " stored")
  void oneCardIsPrintedAsItsWholeRecord(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    card("1234567890123456", 12345678901L, 123, "JOHN DOE", "2027-12-31")))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.cardLines())
          .as(B1)
          .containsExactly(
              "1234567890123456" + "12345678901" + "123"
                  + "JOHN DOE                                          " + "2027-12-31" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.printedSecurityCode("1234567890123456")).as(B3).isEqualTo("123");
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** No card file at all: the file the run reads does not exist. */
  @Test
  @DisplayName("A card file that does not exist cancels the run after ERROR OPENING CARDFILE and ABENDING PROGRAM")
  void missingCardFileCancelsTheRun(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(Absent.of(CARDFILE)))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(C1).isEqualTo(231);
      check.assertThat(run.printedLines())
          .as(C1)
          .containsSubsequence(ERROR_OPENING, ABENDING)
          .doesNotContain(END);
    });

    // A canceled run: compare the return codes and the printed output only. The original's
    // stand-in for the system abend routine writes "CEE3ABD: abend code 999" to the error
    // stream; that line is masked, so the two runs' output can be compared.
    runs.outputsMatch(same -> same
        .exitCodes()
        .console(ConsoleBytes.masking(ConsoleMask.of("CEE3ABD: abend code \\d+\n?"))));
  }

  /**
   * Two active cards, one whose card number starts with a letter and one whose card number is all
   * digits, with security codes 111 and 222.
   */
  @Test
  @DisplayName("Cards with security codes 111 and 222 are listed with both codes in clear (as the original behaves)")
  void securityCodesArePrintedInClear(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    card("A000000000000000", 10000000001L, 111, "ALICE ALPHA", "2028-01-31"),
                    card("0000000000000001", 20000000002L, 222, "ZERO BRAVO", "2028-06-30")))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.printedSecurityCode("A000000000000000")).as(B3).isEqualTo("111");
      check.assertThat(run.printedSecurityCode("0000000000000001")).as(B3).isEqualTo("222");
      // Which of the two is listed first depends on how the card file's character set orders a
      // letter against a digit; that is left to the byte-for-byte comparison below.
      check.assertThat(run.cardLines())
          .as(B1)
          .containsExactlyInAnyOrder(
              "A000000000000000" + "10000000001" + "111"
                  + "ALICE ALPHA                                       " + "2028-01-31" + "Y"
                  + " ".repeat(59),
              "0000000000000001" + "20000000002" + "222"
                  + "ZERO BRAVO                                        " + "2028-06-30" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One active card, 5555555555555555, whose account number holds spaces instead of digits. */
  @Test
  @DisplayName(
      "A card whose 11-digit account number is blank is printed with spaces there, not"
          + " 00000000000")
  void blankAccountNumberIsPrintedAsSpaces(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    // Spaces (0x40 in the card file's character set) in the account number,
                    // bytes 16 to 26.
                    card("5555555555555555", 0, 999, "SPACE ACCT TEST", "2029-12-31",
                        image -> Arrays.fill(image, 16, 27, (byte) 0x40))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.cardLines())
          .as(B1)
          .containsExactly(
              "5555555555555555" + " ".repeat(11) + "999"
                  + "SPACE ACCT TEST                                   " + "2029-12-31" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One active card, 6666666666666661, whose security code holds spaces instead of digits. */
  @Test
  @DisplayName("A card whose 3-digit security code is blank is printed with spaces there, not 000")
  void blankSecurityCodeIsPrintedAsSpaces(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    // Spaces (0x40 in the card file's character set) in the security code,
                    // bytes 27 to 29.
                    card("6666666666666661", 66666666601L, 0, "CVV SPACES TEST", "2030-01-31",
                        image -> Arrays.fill(image, 27, 30, (byte) 0x40))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.cardLines())
          .as(B1)
          .containsExactly(
              "6666666666666661" + "66666666601" + "   "
                  + "CVV SPACES TEST                                   " + "2030-01-31" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One active card, 6666666666666662, whose security code holds zero bytes instead of digits. */
  @Test
  @DisplayName(
      "A card whose 3-digit security code holds zero bytes still ends the run with return code 0")
  void cardWithZeroBytesInItsSecurityCode(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    // Zero bytes in the security code, bytes 27 to 29.
                    card("6666666666666662", 66666666602L, 0, "CVV LOWVAL TEST", "2030-02-28",
                        image -> Arrays.fill(image, 27, 30, (byte) 0x00))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /** One active card, 7777777777777771, whose account number holds zero bytes instead of digits. */
  @Test
  @DisplayName(
      "A card whose 11-digit account number holds zero bytes still ends the run with return code"
          + " 0")
  void cardWithZeroBytesInItsAccountNumber(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    // Zero bytes in the account number, bytes 16 to 26.
                    card("7777777777777771", 0, 777, "ACCT LOWVAL TEST", "2030-03-31",
                        image -> Arrays.fill(image, 16, 27, (byte) 0x00))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.returnCode()).as(A1).isZero();
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Two cards with digit-only card numbers, neither with a valid security code: the first holds
   * spaces there, the second zero bytes.
   */
  @Test
  @DisplayName("Card 8888888888888881 is listed before card 9999999999999991, in ascending card-number order")
  void cardsAreListedInAscendingCardNumberOrder(@TempDir Path tmp, TestInfo info) throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    // Spaces in the security code, bytes 27 to 29.
                    card("8888888888888881", 88888888801L, 0, "BAD CVV ONE", "2030-04-30",
                        image -> Arrays.fill(image, 27, 30, (byte) 0x40)),
                    // Zero bytes in the security code.
                    card("9999999999999991", 99999999901L, 0, "BAD CVV TWO", "2030-05-31",
                        image -> Arrays.fill(image, 27, 30, (byte) 0x00))))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      check.assertThat(run.cardNumbers())
          .as(B2)
          .containsExactly("8888888888888881", "9999999999999991");
      // The second card's zero bytes are left to the byte-for-byte comparison below.
      check.assertThat(run.cardLine(1))
          .as(B1)
          .isEqualTo(
              "8888888888888881" + "88888888801" + "   "
                  + "BAD CVV ONE                                       " + "2030-04-30" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }

  /**
   * Two active cards with digit-only card numbers whose account numbers run the other way:
   * 4000000000000002 on account 10000000001, given first, and 4000000000000001 on account 20000000002.
   */
  @Test
  @DisplayName(
      "Card 4000000000000001 on account 20000000002 is listed before card 4000000000000002 on"
          + " account 10000000001")
  void cardsAreListedByCardNumberNotByAccountNumber(@TempDir Path tmp, TestInfo info)
      throws Exception {
    ExecutionPlan plan =
        ExecutionPlan.builder()
            .bindings(bindings())
            .initialState(
                State.of(RecordsContent.of(CARDFILE, List.of(
                    card("4000000000000002", 10000000001L, 402, "CARD TWO", "2031-02-28"),
                    card("4000000000000001", 20000000002L, 401, "CARD ONE", "2031-01-31")))))
            .observe(ObservationRequest.coverage())
            .build();

    BothRuns runs = runBoth(plan, tmp, info);

    runs.eachShows(CardListingRun::of, (run, check) -> {
      // Listing by account number, or by descending card number, would put 4000000000000002 first.
      check.assertThat(run.cardNumbers())
          .as(B2)
          .containsExactly("4000000000000001", "4000000000000002");
      check.assertThat(run.cardLines())
          .as(B1)
          .containsExactly(
              "4000000000000001" + "20000000002" + "401"
                  + "CARD ONE                                          " + "2031-01-31" + "Y"
                  + " ".repeat(59),
              "4000000000000002" + "10000000001" + "402"
                  + "CARD TWO                                          " + "2031-02-28" + "Y"
                  + " ".repeat(59));
      check.assertThat(run.returnCode()).as(A1).isZero();
      check.assertThat(run.printedLines()).as(A1).startsWith(START).endsWith(END);
    });

    runs.outputsMatch(same -> same.exitCodes().console());
  }
}
