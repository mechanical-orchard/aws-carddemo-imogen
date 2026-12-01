package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Coming back to the menu from each of the ten programs it transfers to (COMEN01C MAIN-PARA,
 * the arm for a communication area whose context is 0). Whoever hands over, the menu is sent
 * from LOW-VALUES: no message, nothing in OPTION, and the key that left the other screen is not
 * a key pressed on the menu. The user stays signed on and can choose again.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cArrivalScreenTest extends Comen01cConversation {

    /**
     * F3 on the transaction list comes back to the menu as an arrival: no message, OPTION empty
     * (not the '06' typed to leave), and the F3 is not the menu's F3: the user is not sent to
     * the sign-on screen.
     */
    @TestTemplate
    void backFromTheTransactionListTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "06");
        assertTransactionList(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Transaction View, entered by option 7, comes back to the menu: no message, OPTION
     * empty (not '07').
     */
    @TestTemplate
    void backFromTransactionViewTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "07");
        assertTransactionView(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * A transaction opened from the list returns to the list, and only the list's F3 comes back
     * to the menu. Option 7 chosen afterward opens Transaction View empty: the transaction
     * looked at before is not handed on.
     */
    @TestTemplate
    void aTransactionOpenedFromTheListIsNotCarriedIntoOptionSeven(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "06");
        assertTransactionList(screen);
        screen.fillIn("SEL0001", "S");
        screen.pressEnter();
        screen.assertScreenId("COTRN01C");
        shows(screen, "TRNID", FIRST_TRANSACTION);

        screen.pressFunctionKey("F3");
        screen.assertScreenId("COTRN00C");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "07");
        assertTransactionView(screen);
    }

    /**
     * F3 on Transaction Add, entered by option 8, comes back to the menu: no message, OPTION
     * empty (not '08').
     */
    @TestTemplate
    void backFromTransactionAddTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "08");
        assertTransactionAdd(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Bill Payment, entered by option 10, comes back to the menu: no message, OPTION
     * empty (not '10').
     */
    @TestTemplate
    void backFromBillPaymentTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "10");
        assertBillPayment(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Transaction Reports, entered by option 9, comes back to the menu: no message,
     * OPTION empty (not '09').
     */
    @TestTemplate
    void backFromTransactionReportsTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "09");
        assertReports(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Account View, entered by option 1, comes back to the menu: no message, OPTION empty
     * (not '01'); the user chooses another option without signing on again.
     */
    @TestTemplate
    void backFromAccountViewTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "01");
        assertAccountView(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "06");
        assertTransactionList(screen);
    }

    /** F15 on Account View is that program's F3 as well: it comes back to the menu shown anew. */
    @TestTemplate
    void f15OnAccountViewComesBackToTheMenuToo(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "01");
        assertAccountView(screen);

        screen.pressFunctionKey("F15");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Account Update, entered by option 2, comes back to the menu: no message, OPTION
     * empty (not '02').
     */
    @TestTemplate
    void backFromAccountUpdateTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "02");
        assertAccountUpdate(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /** F15 on Account Update comes back to the menu shown anew as its F3 does. */
    @TestTemplate
    void f15OnAccountUpdateComesBackToTheMenuToo(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "02");
        assertAccountUpdate(screen);

        screen.pressFunctionKey("F15");

        assertFreshMenu(screen);
    }

    /**
     * F3 on the card list, entered by option 3, comes back to the menu: no message, OPTION
     * empty (not '03').
     */
    @TestTemplate
    void backFromTheCardListTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "03");
        assertCardList(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /** F15 on the card list comes back to the menu shown anew as its F3 does. */
    @TestTemplate
    void f15OnTheCardListComesBackToTheMenuToo(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "03");
        assertCardList(screen);

        screen.pressFunctionKey("F15");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Card View, entered by option 4, comes back to the menu: no message, OPTION empty
     * (not '04').
     */
    @TestTemplate
    void backFromCardViewTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "04");
        assertCardView(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /** F15 on Card View comes back to the menu shown anew as its F3 does. */
    @TestTemplate
    void f15OnCardViewComesBackToTheMenuToo(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "04");
        assertCardView(screen);

        screen.pressFunctionKey("F15");

        assertFreshMenu(screen);
    }

    /**
     * F3 on Card Update, entered by option 5, comes back to the menu: no message, OPTION empty
     * (not '05').
     */
    @TestTemplate
    void backFromCardUpdateTheMenuIsShownAnew(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "05");
        assertCardUpdate(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /** F15 on Card Update comes back to the menu shown anew as its F3 does. */
    @TestTemplate
    void f15OnCardUpdateComesBackToTheMenuToo(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "05");
        assertCardUpdate(screen);

        screen.pressFunctionKey("F15");

        assertFreshMenu(screen);
    }

    /**
     * An arrival shows nothing of what the menu showed before: after 12 was refused and 09 then
     * led to the reports screen, F3 there brings back a menu with no message (the refusal is
     * gone) and an empty OPTION (neither '12' nor '09').
     */
    @TestTemplate
    void anArrivalShowsNeitherTheEarlierMessageNorTheOptionTyped(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);
        choose(screen, "09");
        assertReports(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * The menu selects nothing for its targets: after a card was looked at in Card View, the
     * card list opens unfiltered from its first card, and Card View and Card Update open empty
     * again.
     */
    @TestTemplate
    void aCardLookedAtBeforeIsNotSelectedForTheNextOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "04");
        screen.fillIn("ACCTSID", ACCOUNT);
        screen.fillIn("CARDSID", CARD);
        screen.pressEnter();
        screen.assertScreenId("COCRDSLC");
        shows(screen, "CRDNAME", "AMELIA Q HARTWELL");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "03");
        assertCardList(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "04");
        assertCardView(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "05");
        assertCardUpdate(screen);
    }

    /**
     * After an account was looked at in Account View, Account View and Account Update open
     * empty again and Bill Payment has no account preselected.
     */
    @TestTemplate
    void anAccountLookedAtBeforeIsNotSelectedForTheNextOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "01");
        screen.fillIn("ACCTSID", OTHER_ACCOUNT);
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        shows(screen, "ACSLNAM", "Okafor");
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "01");
        assertAccountView(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "02");
        assertAccountUpdate(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "10");
        assertBillPayment(screen);
    }
}
