package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Where the menu leads (COMEN01C PROCESS-ENTER-KEY, the EVALUATE on the option's program, and
 * RETURN-TO-SIGNON-SCREEN): each option from 1 to 10 transfers to its program of the table in
 * COMEN02Y, which starts as entered from the menu with nothing selected; option 11 names a
 * program that is not installed and is answered on the menu; F3 leaves for the sign-on screen
 * whoever handed over.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cOptionsScreenTest extends Comen01cConversation {

    /** Option 1 transfers to Account View: its first screen asking for an account number, no account shown. */
    @TestTemplate
    void optionOneOpensAccountView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "01");

        assertAccountView(screen);
    }

    /** Option 2 transfers to Account Update: its first screen asking for an account number. */
    @TestTemplate
    void optionTwoOpensAccountUpdate(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "02");

        assertAccountUpdate(screen);
    }

    /**
     * Option 3 transfers to the card list: the first page with every card from the first on and
     * both filter fields empty.
     */
    @TestTemplate
    void optionThreeOpensTheCardList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "03");

        assertCardList(screen);
    }

    /** Option 4 transfers to Card View: its first screen asking for account and card number, no card shown. */
    @TestTemplate
    void optionFourOpensCardView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "04");

        assertCardView(screen);
    }

    /** Option 5 transfers to Card Update: its first screen asking for account and card number. */
    @TestTemplate
    void optionFiveOpensCardUpdate(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "05");

        assertCardUpdate(screen);
    }

    /** Option 6 transfers to the transaction list: its first page from the first transaction on, nothing selected. */
    @TestTemplate
    void optionSixOpensTheTransactionList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /** Option 7 transfers to Transaction View: an empty form asking for a transaction id, no message. */
    @TestTemplate
    void optionSevenOpensTransactionView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "07");

        assertTransactionView(screen);
    }

    /**
     * Option 8 is open to a regular user: it transfers to Transaction Add, an empty form with
     * no message; there is no 'No access - Admin Only option... '.
     */
    @TestTemplate
    void optionEightOpensTransactionAddForARegularUser(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "08");

        assertTransactionAdd(screen);
    }

    /** Option 9 transfers to Transaction Reports: its empty form. */
    @TestTemplate
    void optionNineOpensTransactionReports(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "09");

        assertReports(screen);
    }

    /** Option 10 transfers to Bill Payment: an empty form asking for an account id, no account preselected. */
    @TestTemplate
    void optionTenOpensBillPayment(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "10");

        assertBillPayment(screen);
    }

    /**
     * No option is kept from a regular user: every number from 1 to 10 opens its program, whose
     * F3 comes back to the menu, and 11 is answered with its not-installed message. None gets
     * 'No access - Admin Only option... '.
     */
    @TestTemplate
    void aRegularUserReachesEveryOption(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        for (int option = 1; option <= 10; option++) {
            choose(screen, String.format("%02d", option));
            assertTargetOf(screen, option);
            screen.pressFunctionKey("F3");
            assertFreshMenu(screen);
        }

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * Option 11 names a program that is not installed: the menu stays, with 'This option
     * Pending Authorization View is not installed...', OPTION '11' and all eleven lines; no
     * transfer.
     */
    @TestTemplate
    void optionElevenIsNotInstalled(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);

        choose(screen, "11");

        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * The not-installed answer ends nothing: the conversation goes on and option 6, typed over
     * the 11, leads to the transaction list.
     */
    @TestTemplate
    void afterTheNotInstalledMessageAnotherOptionIsTaken(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        choose(screen, "06");

        assertTransactionList(screen);
    }

    /**
     * A target starts as entered from the menu and the user stays signed on across it: option
     * 6, F3 back to the menu, then option 9 opens the reports screen without a new sign-on.
     */
    @TestTemplate
    void theUserStaysSignedOnAcrossATransferAndTheReturn(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "06");
        assertTransactionList(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        choose(screen, "09");

        assertReports(screen);
    }

    /**
     * The menu never returns to the program that handed over: back from the transaction list,
     * F3 on the menu leads to the first sign-on screen, not to the list and not to the menu.
     */
    @TestTemplate
    void f3AfterComingBackFromAProgramLeadsToSignOnNotBackToThatProgram(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        choose(screen, "06");
        assertTransactionList(screen);
        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /**
     * The exit to sign-on carries nothing: after F3 the sign-on screen shows its first screen
     * with an empty message and an empty user id, not 'Thank you for using CardDemo
     * application...' and not the user who was signed on.
     */
    @TestTemplate
    void theExitToSignOnCarriesNeitherTheUserNorTheKey(ScreenTestContext screen) {
        signOn(screen, "USER0002");
        assertFreshMenu(screen);
        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }
}
