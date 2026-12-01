package carddemo.screens.coadm01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What the menu makes of what is typed into OPTION (COADM01C PROCESS-ENTER-KEY): the field is
 * read up to its last character that is not a space, moved to the right, its spaces turned
 * into zeros, and put back into the field before it is checked. What is not a number, zero,
 * or above the six options of the table is refused with 'Please enter a valid option
 * number...', and a refused number selects nothing.
 */
@ScreenTest(config = HarnessConfig.class)
class Coadm01cOptionFormsScreenTest extends Coadm01cConversation {

    /**
     * Enter with nothing typed on the menu as it arrived: 'Please enter a valid option
     * number...', OPTION still empty and still the field to type into, the menu complete, no
     * transfer.
     */
    @TestTemplate
    void enterWithNothingTypedAsksForAValidOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        screen.pressEnter();

        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * After every Enter that shows the menu again OPTION holds the number as two digits, not
     * what was typed: '0' comes back as '00', '00' as '00', '7' as '07', '07' as '07' and '99'
     * as '99', each with the refusal.
     */
    @TestTemplate
    void aRefusedNumberComesBackAsTwoDigits(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);

        choose(screen, "7");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);

        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, "99");
        assertMenu(screen, "99", INVALID_OPTION);
    }

    /**
     * The number is put back as two digits with the not-installed answer as well: '5' comes
     * back as '05', and '06' as '06'.
     */
    @TestTemplate
    void anOptionThatIsNotInstalledComesBackAsTwoDigits(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "5");
        assertMenu(screen, "05", NOT_INSTALLED);

        screen.pressFunctionKey("F5");
        assertFreshMenu(screen);

        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * An option typed on the menu as it arrived and then erased is a field with nothing in it:
     * Enter is refused, OPTION stays empty, and option 1 is not taken.
     */
    @TestTemplate
    void anOptionTypedThenErasedOnTheMenuAsItArrivedIsNoOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        screen.fillIn("OPTION", "01");
        Keys.eraseEof(screen, "OPTION");

        screen.pressEnter();

        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * A refused number left in the field is sent back with the next key although nobody typed:
     * after 07 is refused, Enter with nothing touched refuses 07 again, and again.
     */
    @TestTemplate
    void aRefusedNumberLeftInTheFieldIsRefusedAgainOnEveryEnter(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "07");
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressEnter();
        assertMenu(screen, "07", INVALID_OPTION);

        screen.pressEnter();
        assertMenu(screen, "07", INVALID_OPTION);
    }

    /**
     * The '00' the program made of a typed '0' is sent back the same way: Enter with nothing
     * touched refuses it again and OPTION still shows '00'.
     */
    @TestTemplate
    void aRefusedZeroLeftInTheFieldIsRefusedAgain(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "0");
        assertMenu(screen, "00", INVALID_OPTION);

        screen.pressEnter();

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /** A single zero is no option: refused, OPTION '00', no transfer. */
    @TestTemplate
    void aSingleZeroIsNoOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "0");

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /** Two zeros are no option: refused, OPTION '00', no transfer. */
    @TestTemplate
    void twoZerosAreNoOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "00");

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /** 07 is the first number above the six options: refused, OPTION '07', no transfer. */
    @TestTemplate
    void sevenIsTheFirstNumberRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "07");

        assertMenu(screen, "07", INVALID_OPTION);
    }

    /** A single 7 is the same number: refused, and it comes back as '07'. */
    @TestTemplate
    void aSingleSevenIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "7");

        assertMenu(screen, "07", INVALID_OPTION);
    }

    /**
     * 08 and 09, for which the table has room and no entry, and 10, 12 and 99 are refused like
     * any number above the six options, each shown as typed.
     */
    @TestTemplate
    void eightNineTenTwelveAndNinetyNineAreRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        for (String number : new String[] {"08", "09", "10", "12", "99"}) {
            choose(screen, number);
            assertMenu(screen, number, INVALID_OPTION);
        }
    }

    /**
     * Every number from 07 to 99 gets the one answer 'Please enter a valid option number...',
     * with the number shown and the menu complete, also after 00. An invalid key after each
     * shows the refused number still in the field and nothing else. No number is answered as
     * not installed, and none transfers; 06 after them all is still answered as option 6.
     */
    @TestTemplate
    void everyNumberFromSevenToNinetyNineGetsTheSameSingleAnswer(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        choose(screen, "00");
        assertMenu(screen, "00", INVALID_OPTION);

        for (int number = 7; number <= 99; number++) {
            String typed = String.format("%02d", number);
            choose(screen, typed);
            assertMenu(screen, typed, INVALID_OPTION);

            screen.pressFunctionKey("F5");
            assertMenu(screen, typed, INVALID_KEY);
        }

        choose(screen, "06");
        assertMenu(screen, "06", NOT_INSTALLED);
    }

    /**
     * A refused number selects nothing and the conversation goes on: after 00, 07, 08, 09, 10,
     * 25, 50 and 99, each refused once, option 1 leads to the user list.
     */
    @TestTemplate
    void afterRefusedNumbersAnOptionIsStillTaken(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        for (String number : new String[] {"00", "07", "08", "09", "10", "25", "50", "99"}) {
            choose(screen, number);
            assertMenu(screen, number, INVALID_OPTION);
        }

        choose(screen, "01");
        assertUserList(screen);
    }

    /**
     * One digit is a whole option number: '1' leads to the user list, '2' to User Add, '3' to
     * the update form and '4' to the delete form, each exactly as with its leading zero.
     */
    @TestTemplate
    void aSingleDigitIsAWholeOptionNumber(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        for (int option = 1; option <= 4; option++) {
            choose(screen, Integer.toString(option));
            assertTargetOf(screen, option);

            screen.pressFunctionKey("F3");
            assertFreshMenu(screen);
        }
    }

    /**
     * A digit followed by a space is that option: '1' and a space lead to the user list.
     */
    @TestTemplate
    void aDigitFollowedByASpaceIsThatOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "1 ");

        assertUserList(screen);
    }

    /**
     * '5' and a space are option 5: 'This option is not installed ...', and OPTION shows '05'.
     */
    @TestTemplate
    void fiveFollowedByASpaceIsOptionFive(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "5 ");

        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * A space followed by a digit is that option: a space and '1' lead to the user list; a
     * leading space is not refused.
     */
    @TestTemplate
    void aSpaceFollowedByADigitIsThatOption(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, " 1");

        assertUserList(screen);
    }

    /**
     * A space and '5' are option 5, shown as '05' with the not-installed answer; a space and
     * '7' are 07, refused and shown as '07'.
     */
    @TestTemplate
    void aSpaceBeforeFiveOrSevenBecomesAZero(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, " 7");
        assertMenu(screen, "07", INVALID_OPTION);

        choose(screen, " 5");
        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /**
     * A letter before a digit is no number: 'A1' is refused and shown as typed; the valid digit
     * behind the letter does not open the user list.
     */
    @TestTemplate
    void aLetterBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "A1");

        assertMenu(screen, "A1", INVALID_OPTION);
    }

    /** A minus sign before a digit is no part of an option number: '-1' is refused and shown as typed, not option 1. */
    @TestTemplate
    void aMinusSignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "-1");

        assertMenu(screen, "-1", INVALID_OPTION);
    }

    /** A plus sign before a digit is refused the same way: '+1' is shown as typed, not option 1. */
    @TestTemplate
    void aPlusSignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "+1");

        assertMenu(screen, "+1", INVALID_OPTION);
    }

    /** A decimal point before a digit is refused: '.5' is shown as typed and is not option 5. */
    @TestTemplate
    void aDecimalPointBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, ".5");

        assertMenu(screen, ".5", INVALID_OPTION);
    }

    /** A currency sign before a digit is refused: '$4' is shown as typed and is not option 4. */
    @TestTemplate
    void aCurrencySignBeforeADigitIsRefused(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "$4");

        assertMenu(screen, "$4", INVALID_OPTION);
    }

    /**
     * The field holds two characters: of '123' only '12' reaches the program, which refuses it
     * and shows '12'.
     */
    @TestTemplate
    void ofThreeDigitsOnlyTheFirstTwoAreRead(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "123");

        assertMenu(screen, "12", INVALID_OPTION);
    }

    /** Of '006' only '00' is read: refused, OPTION '00', no answer for option 6. */
    @TestTemplate
    void threeCharactersBeginningWithTwoZerosAreZero(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "006");

        assertMenu(screen, "00", INVALID_OPTION);
    }

    /** Of '051' only '05' is read: 'This option is not installed ...', OPTION '05'. */
    @TestTemplate
    void threeCharactersBeginningWithOptionFiveAreOptionFive(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "051");

        assertMenu(screen, "05", NOT_INSTALLED);
    }

    /** Of '011' only '01' is read: option 1, the user list. */
    @TestTemplate
    void threeCharactersBeginningWithOptionOneAreOptionOne(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);

        choose(screen, "011");

        assertUserList(screen);
    }
}
