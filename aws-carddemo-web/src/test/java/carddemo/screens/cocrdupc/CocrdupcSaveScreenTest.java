package carddemo.screens.cocrdupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a save writes (COCRDUPC 9200-WRITE-PROCESSING 1461-1483): the 91 bytes of the card's
 * record that the program builds anew, field by field; the one record it rewrites; and that
 * nothing else in the conversation writes anything.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcSaveScreenTest extends CocrdupcConversation {

    private static String written(String number) {
        return new String(recordOnFile(number), 0, 91, StandardCharsets.ISO_8859_1);
    }

    /**
     * The record a save writes, built anew and not from the record read: the card number and the
     * account number of the page, the name as the screen held it, the date as year, hyphen,
     * month, hyphen and the fetched day, the status. Card A with month 06: before
     * '9680294154603697', '00000000001', '045', 'Immanuel Kessler', '2025-05-20', 'Y'; after the
     * same numbers, the name in upper case, '2025-06-20', 'Y', and the CVV overwritten. The
     * record is 150 bytes long as before.
     */
    @TestTemplate
    void theRecordASaveWrites(ScreenTestContext screen) {
        assertEquals("968029415460369700000000001045Immanuel Kessler" + " ".repeat(34) + "2025-05-20Y",
                written(CARD_A.number()), "the record before the save");
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);

        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
        assertEquals(150, recordOnFile(CARD_A.number()).length, "length of the record");
    }

    /**
     * A save changes exactly one record: the one whose key is the card number of the page. The
     * other cards, and every record of the user, account, customer, cross-reference and
     * transaction files, are as the fixture wrote them; no card is added and none removed.
     */
    @TestTemplate
    void aSaveChangesOneRecordOfOneFile(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);

        Map<String, Map<String, String>> now = everyRecord();
        assertEquals(asSeeded.keySet(), now.keySet(), "data files");
        for (String file : asSeeded.keySet()) {
            if (!file.equals("CARDDAT")) {
                assertEquals(asSeeded.get(file), now.get(file), "records of " + file);
            }
        }
        assertEquals(asSeeded.get("CARDDAT").keySet(), now.get("CARDDAT").keySet(), "cards on file");
        assertOtherCardsUnchanged(CARD_A);
    }

    /**
     * Every save overwrites the CVV, whatever it was, and a second update of the same card is
     * checked against the CVV the first one left and saves again.
     */
    @TestTemplate
    void aSecondSaveOfTheSameCardGoesThrough(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        String cvvAfterTheFirstSave = written(CARD_A.number()).substring(27, 30);

        screen.pressEnter();
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).month("06").on(screen);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).month("06").status("N").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").status("N").on(screen);

        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "N");
        assertEquals(cvvAfterTheFirstSave, written(CARD_A.number()).substring(27, 30), "CVV after the second save");
    }

    /**
     * A name that was not retyped is stored in upper case, because the screen showed it so and
     * sends it back so: 'Immanuel Kessler' on file becomes 'IMMANUEL KESSLER' when only the
     * status is changed.
     */
    @TestTemplate
    void aNameThatWasNotRetypedIsStoredInUpperCase(ScreenTestContext screen) {
        openCard(screen, CARD_B);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_B).status("N").on(screen);

        assertSaved(screen, "0923877193247330", "00000000002", "ENRICO ROSENBAUM", "2024-08-11", "N");
    }

    /**
     * A name typed in lower case is moved to the record as the screen sent it: 'john smith' is
     * stored as 'john smith'. This screen shows it in upper case the next time it reads the
     * card, and an untouched Enter there is no change.
     */
    @TestTemplate
    void aNameTypedInLowerCaseIsStoredAsTyped(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDNAME", "john smith");
        screen.pressEnter();
        validated(CARD_A).name("john smith").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).name("john smith").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "john smith", "2025-05-20", "Y");

        screen.pressEnter();
        lookUp(screen, CARD_A);
        showing(CARD_A).name("JOHN SMITH").on(screen);
        screen.pressEnter();
        showing(CARD_A).name("JOHN SMITH").message(NO_CHANGE).on(screen);
    }

    /**
     * The account number written is the one on the page, not the one of the record: card A
     * looked up with account 00000000099 and saved now belongs to account 00000000099 in the
     * card file, while its cross-reference still names account 00000000001.
     */
    @TestTemplate
    void aSaveWritesTheAccountNumberOfThePage(ScreenTestContext screen) {
        Map<String, String> crossReferences = everyRecord().get("CCXREF");
        openCardUpdate(screen);
        lookUp(screen, "00000000099", "9680294154603697");
        showing(CARD_A).account("00000000099").on(screen);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        validated(CARD_A).account("00000000099").month("06").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).account("00000000099").month("06").on(screen);

        assertSaved(screen, "9680294154603697", "00000000099", "IMMANUEL KESSLER", "2025-06-20", "Y");
        assertEquals(crossReferences, everyRecord().get("CCXREF"), "cross-references on file");
    }

    /**
     * The expiry date written is the year received, a hyphen, the month received, a hyphen and
     * the day that was fetched: card A with month 11 and year 2026 is stored as '2026-11-20'.
     */
    @TestTemplate
    void theDateWrittenIsYearMonthAndTheFetchedDay(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "11");
        screen.fillIn("EXPYEAR", "2026");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("11").year("2026").on(screen);

        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2026-11-20", "Y");
    }

    /**
     * A date stored with slashes is written back with hyphens, and a lower-case name with a
     * digit in it blocks the save until retyped: the card stored as 'mary o'neil jr 2',
     * '2031/12/05', 'N' is saved as 'MARY ONEIL', '2031-12-05', 'Y'.
     */
    @TestTemplate
    void aDateStoredWithSlashesIsWrittenBackWithHyphens(ScreenTestContext screen) {
        openCard(screen, CARD_ODD);
        screen.fillIn("CRDSTCD", "Y");
        screen.pressEnter();
        refused(CARD_ODD).status("Y").message(NAME_REFUSED).on(screen);

        screen.fillIn("CRDNAME", "MARY ONEIL");
        screen.pressEnter();
        validated(CARD_ODD).name("MARY ONEIL").status("Y").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_ODD).name("MARY ONEIL").status("Y").on(screen);

        assertSaved(screen, "4000000000000072", "00000000072", "MARY ONEIL", "2031-12-05", "Y");
    }

    /**
     * The 59 bytes behind the status are no field of the record the program builds: a save
     * writes the 91 bytes before them and a record of 150 bytes, and a card saved once is
     * fetched, checked and saved again whatever those bytes hold.
     */
    @TestTemplate
    void theBytesBehindTheStatusTakeNoPartInASave(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        rewriteRecord(CARD_A.number(), CARD_A.recordWithUnusedBytes("NOTES OF ANOTHER PROGRAM"));
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");
        assertEquals(150, recordOnFile(CARD_A.number()).length, "length of the record");

        screen.pressEnter();
        lookUp(screen, CARD_A);
        screen.fillIn("EXPMON", "07");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("07").on(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-07-20", "Y");
    }

    /**
     * Nothing is written except by F5 on a validated change: a lookup, the no-change answer, a
     * refusal, a validation, Enter on the validated page, F12, F5 on the shown card, Clear and F3
     * leave every file byte for byte as seeded.
     */
    @TestTemplate
    void nothingIsWrittenWithoutF5OnAValidatedChange(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);

        screen.pressEnter();
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        screen.fillIn("EXPMON", "05");
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);
        screen.pressEnter();
        screen.pressFunctionKey("F12");
        showing(CARD_A).on(screen);
        screen.pressFunctionKey("F5");
        showing(CARD_A).message(NO_CHANGE).on(screen);
        Keys.clear(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        assertNothingWritten(asSeeded);
    }

    /**
     * The refusals write nothing either: a card that was not found, a file that cannot be read
     * are covered where they happen; here 'Record changed by some one else. Please review' and
     * the key after it leave the record as the other user wrote it.
     */
    @TestTemplate
    void aSaveRefusedBecauseOfSomeoneElsesChangeWritesNothing(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        Card theirs = CARD_A.withCvv("999").withStatus("N");
        rewriteCard(theirs);

        screen.pressFunctionKey("F5");
        showing(theirs).message(CHANGED_BY_SOMEONE).on(screen);
        screen.pressFunctionKey("F5");
        showing(theirs).message(NO_CHANGE).on(screen);
        assertOnFile(theirs);
        assertOtherCardsUnchanged(CARD_A);
    }

    /**
     * Any signed-on user may save any card, and the save leaves the user's conversation with
     * the menu intact: after a save and F3 the main menu goes on working.
     */
    @TestTemplate
    void aSaveLeavesTheConversationOfTheSignedOnUserIntact(ScreenTestContext screen) {
        openCard(screen, CARD_B);
        screen.fillIn("EXPYEAR", "2027");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_B).year("2027").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_B);
        showing(CARD_B).year("2027").on(screen);
    }

    /**
     * Boundary values through a save, all four fields changed at once: name 'JOHN SMITH', 'N',
     * month 12, year 2099 on card A are stored as '9680294154603697', '00000000001', 'JOHN
     * SMITH' and forty spaces, '2099-12-20', 'N'.
     */
    @TestTemplate
    void allFourFieldsChangedAtOnceAreStored(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDNAME", "JOHN SMITH");
        screen.fillIn("CRDSTCD", "N");
        screen.fillIn("EXPMON", "12");
        screen.fillIn("EXPYEAR", "2099");
        screen.pressEnter();
        validated(CARD_A).name("JOHN SMITH").status("N").month("12").year("2099").on(screen);
        screen.pressFunctionKey("F5");
        saved(CARD_A).name("JOHN SMITH").status("N").month("12").year("2099").on(screen);

        assertSaved(screen, "9680294154603697", "00000000001", "JOHN SMITH", "2099-12-20", "N");
    }

    /**
     * A name of one letter is stored followed by 49 spaces; month 01 and year 1950 are stored as
     * typed; a card number and an account number with leading zeros keep them. Entered from
     * the card list, row 1.
     */
    @TestTemplate
    void aOneLetterNameAndTheLowestMonthAndYearAreStored(ScreenTestContext screen) {
        openFromTheList(screen, 1);
        showing(ROW_1).on(screen);
        screen.fillIn("CRDNAME", "Q");
        screen.fillIn("EXPMON", "01");
        screen.fillIn("EXPYEAR", "1950");
        screen.pressEnter();
        validated(ROW_1).name("Q").month("01").year("1950").on(screen);
        screen.pressFunctionKey("F5");
        saved(ROW_1).name("Q").month("01").year("1950").on(screen);

        assertSaved(screen, "0500024453765740", "00000000050", "Q", "1950-01-09", "Y");
        assertEquals("0500024453765740" + "00000000050", written(ROW_1.number()).substring(0, 27),
                "the two numbers on file");
    }
}
