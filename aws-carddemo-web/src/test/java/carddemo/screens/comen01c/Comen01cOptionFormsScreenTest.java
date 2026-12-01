package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * What may stand in OPTION when Enter is pressed (COMEN01C PROCESS-ENTER-KEY). The program
 * takes the field up to its last character that is not a space, moves it to the right, turns
 * spaces into zeros and puts the result back into the field before it checks it: a number from
 * 1 to 11 is an option, everything else is answered with 'Please enter a valid option
 * number...' and no transfer.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cOptionFormsScreenTest extends Comen01cConversation {

    /**
     * Enter with nothing typed on the menu as it arrived: 'Please enter a valid option
     * number...', OPTION still empty, the menu complete, no transfer; the same again on the
     * next Enter.
     */
    @TestTemplate
    void enterWithNothingTypedAsksForAValidOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);

        screen.pressEnter();
        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * An option typed and then erased on the menu as it arrived is no option: 'Please enter a
     * valid option number...', OPTION empty, no transfer to option 6.
     */
    @TestTemplate
    void anOptionTypedThenErasedIsNoOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "06");
        Keys.eraseEof(screen, "OPTION");

        screen.pressEnter();

        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * Zero is no option: '0' typed alone comes back as '00' with 'Please enter a valid option
     * number...', and so does '00'.
     */
    @TestTemplate
    void zeroIsRefusedAndShownAsTwoZeros(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);
    }

    /**
     * Twelve is the first number above the eleven options: refused with 'Please enter a valid
     * option number...', OPTION '12', no twelfth program.
     */
    @TestTemplate
    void twelveIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "12");

        assertMenu(screen, "12", INVALID_OPTION);
    }

    /**
     * Every number above eleven is refused the same way and shown as typed: 13, 20 and 99, the
     * largest the field holds.
     */
    @TestTemplate
    void numbersAboveElevenAreRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        for (String number : List.of("13", "20", "99")) {
            choose(screen, number);
            assertMenu(screen, number, INVALID_OPTION);
        }
    }

    /**
     * After a refusal nothing else happens, whatever the refused number is: for 00, 12, 13, 25,
     * 50 and 99 the one answer is 'Please enter a valid option number...' on the complete menu,
     * never 'No access - Admin Only option... ', and the conversation goes on: 11 then gets its
     * own answer.
     */
    @TestTemplate
    void aRefusedNumberGetsExactlyOneAnswer(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        for (String number : List.of("00", "12", "13", "25", "50", "99")) {
            choose(screen, number);
            assertMenu(screen, number, INVALID_OPTION);
        }

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * No refused number gets a second answer: for 00 and for every number from 12 to 99, typed
     * by a regular user, the one answer is 'Please enter a valid option number...' on the
     * complete menu with the number shown as typed, never 'No access - Admin Only option... '.
     * F5 between two of them gets the invalid-key message with the number still shown. After
     * all of them option 6 is taken as on a first attempt.
     */
    @TestTemplate
    void everyRefusedNumberGetsTheSameSingleAnswer(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        String refused = "00";
        choose(screen, refused);
        assertMenu(screen, refused, INVALID_OPTION);
        for (int number = 12; number <= 99; number++) {
            screen.pressFunctionKey("F5");
            assertMenu(screen, refused, INVALID_KEY);

            refused = Integer.toString(number);
            choose(screen, refused);
            assertMenu(screen, refused, INVALID_OPTION);
        }

        choose(screen, "06");
        assertTransactionList(screen);
    }

    /**
     * After refused numbers at both ends of the range a valid option is taken as on a first
     * attempt: 00, then 99, then 06 leads to the transaction list.
     */
    @TestTemplate
    void afterRefusedNumbersAValidOptionIsTaken(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);
        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /**
     * OPTION is sent back with every key, so a refused number nobody touches is refused again:
     * after 12 was refused, Enter gives the same message and '12' again, each time.
     */
    @TestTemplate
    void aRefusedNumberLeftInTheFieldIsRefusedAgain(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressEnter();
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressEnter();
        assertMenu(screen, "12", INVALID_OPTION);
    }

    /**
     * The two zeros the program put in the field for a typed '0' come back with the next Enter
     * and are refused again.
     */
    @TestTemplate
    void theTwoZerosLeftInTheFieldAreRefusedAgain(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);

        screen.pressEnter();

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /**
     * Option 11 left in the field is answered again with 'This option Pending Authorization
     * View is not installed...' on the next Enter.
     */
    @TestTemplate
    void elevenLeftInTheFieldIsAnsweredAgain(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        screen.pressEnter();

        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * After every Enter that shows the menu again OPTION holds the two-digit number the program
     * made of the field: '0' comes back as '00', and '00', '12', '99' and '11' as typed.
     */
    @TestTemplate
    void theOptionComesBackAsTheTwoDigitNumberTheProgramRead(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);
        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);
        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);
        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /** One digit is a whole option number: '6' typed alone leads to the transaction list as '06' does. */
    @TestTemplate
    void sixTypedAloneIsOptionSix(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "6");

        assertTransactionList(screen);
    }

    /** '1' typed alone is option 1 and opens Account View. */
    @TestTemplate
    void oneTypedAloneIsOptionOne(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "1");

        assertAccountView(screen);
    }

    /** '9' typed alone is option 9 and opens Transaction Reports. */
    @TestTemplate
    void nineTypedAloneIsOptionNine(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "9");

        assertReports(screen);
    }

    /** A leading zero is accepted: '01' opens Account View. */
    @TestTemplate
    void zeroOneIsOptionOne(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "01");

        assertAccountView(screen);
    }

    /** '09' opens Transaction Reports. */
    @TestTemplate
    void zeroNineIsOptionNine(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "09");

        assertReports(screen);
    }

    /** Two significant digits: '10' opens Bill Payment. */
    @TestTemplate
    void tenIsOptionTen(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "10");

        assertBillPayment(screen);
    }

    /**
     * A digit followed by a space is that digit: '6' and a space, both positions filled, lead
     * to the transaction list.
     */
    @TestTemplate
    void aDigitFollowedByASpaceIsThatOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "6 ");

        assertTransactionList(screen);
    }

    /**
     * A space followed by a digit is that digit: the leading space is read as a zero, not
     * refused, and ' 6' leads to the transaction list.
     */
    @TestTemplate
    void aSpaceFollowedByADigitIsThatOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, " 6");

        assertTransactionList(screen);
    }

    /**
     * A letter before a valid digit selects nothing: 'A1' is refused with 'Please enter a valid
     * option number...', OPTION shows 'A1', and Account View is not opened.
     */
    @TestTemplate
    void aLetterBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "A1");

        assertMenu(screen, "A1", INVALID_OPTION);
    }

    /** A minus sign is no part of an option number: '-1' is refused and shown as typed, not taken as option 1. */
    @TestTemplate
    void aMinusSignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "-1");

        assertMenu(screen, "-1", INVALID_OPTION);
    }

    /** A plus sign is no part of an option number: '+1' is refused and shown as typed. */
    @TestTemplate
    void aPlusSignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "+1");

        assertMenu(screen, "+1", INVALID_OPTION);
    }

    /** A decimal point is no part of an option number: '.5' is refused and shown as typed, not taken as option 5. */
    @TestTemplate
    void aDecimalPointBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, ".5");

        assertMenu(screen, ".5", INVALID_OPTION);
    }

    /** A currency sign is no part of an option number: '$6' is refused and shown as typed, not taken as option 6. */
    @TestTemplate
    void aCurrencySignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "$6");

        assertMenu(screen, "$6", INVALID_OPTION);
    }

    /**
     * The field holds two characters: of '123' only '12' reaches the program, which refuses it
     * and shows '12'.
     */
    @TestTemplate
    void ofThreeDigitsOnlyTheFirstTwoAreRead(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "123");

        assertMenu(screen, "12", INVALID_OPTION);
    }

    /** Of '006' only '00' is read: refused, OPTION '00', no transfer to option 6. */
    @TestTemplate
    void threeCharactersBeginningWithTwoZerosAreZero(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "006");

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /** Of '061' only '06' is read: the transaction list opens. */
    @TestTemplate
    void threeCharactersBeginningWithAnOptionAreThatOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "061");

        assertTransactionList(screen);
    }
}
