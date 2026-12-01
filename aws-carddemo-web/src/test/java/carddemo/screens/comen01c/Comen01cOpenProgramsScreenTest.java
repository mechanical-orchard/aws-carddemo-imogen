package carddemo.screens.comen01c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The menu reached with nobody signed on. Account View, Account Update, the card list, Card
 * View and Card Update run when started with no communication area, and their F3 transfers to
 * COMEN01C with one of their own: a blank user id, user type 'U', context 0. The menu's only
 * test on entry is whether a communication area came (MAIN-PARA), so it shows itself and works
 * as for a regular user.
 */
@ScreenTest(config = HarnessConfig.class)
class Comen01cOpenProgramsScreenTest extends Comen01cConversation {

    /**
     * Account View started with F3 and nothing carried over ends on the menu: transaction CM00,
     * program COMEN01C, no message; not the sign-on screen and not the Account View screen.
     * Enter with nothing typed is then answered by the menu.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void accountViewStartedWithF3EndsOnTheMenu(ScreenTestContext screen) {
        assertFreshMenu(screen);

        screen.pressEnter();

        assertMenu(screen, "", INVALID_OPTION);
    }

    /**
     * Account Update started with F3 and nothing carried over ends on the menu with no message;
     * a refused number is then answered by the menu.
     */
    @StartAt(value = "CAUP", key = "F3")
    @TestTemplate
    void accountUpdateStartedWithF3EndsOnTheMenu(ScreenTestContext screen) {
        assertFreshMenu(screen);

        choose(screen, "12");

        assertMenu(screen, "12", INVALID_OPTION);
    }

    /**
     * The card list started with F3 and nothing carried over ends on the menu with no message;
     * an invalid key is then answered by the menu.
     */
    @StartAt(value = "CCLI", key = "F3")
    @TestTemplate
    void theCardListStartedWithF3EndsOnTheMenu(ScreenTestContext screen) {
        assertFreshMenu(screen);

        screen.pressFunctionKey("F5");

        assertMenu(screen, "", INVALID_KEY);
    }

    /**
     * Card View started with F3 and nothing carried over ends on the menu with no message;
     * option 11 is then answered by the menu.
     */
    @StartAt(value = "CCDL", key = "F3")
    @TestTemplate
    void cardViewStartedWithF3EndsOnTheMenu(ScreenTestContext screen) {
        assertFreshMenu(screen);

        choose(screen, "11");

        assertMenu(screen, "11", NOT_INSTALLED);
    }

    /**
     * Card Update started with F3 and nothing carried over ends on the menu with no message;
     * F3 on the menu then leads to the first sign-on screen.
     */
    @StartAt(value = "CCUP", key = "F3")
    @TestTemplate
    void cardUpdateStartedWithF3EndsOnTheMenu(ScreenTestContext screen) {
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");

        assertFirstSignOnScreen(screen);
    }

    /**
     * Account View started with Enter and nothing carried over shows its search screen to a
     * terminal nobody signed on at; F3 there ends on the menu with no message, not on the
     * sign-on screen.
     */
    @StartAt("CAVW")
    @TestTemplate
    void f3OnAccountViewStartedWithoutSignOnEndsOnTheMenu(ScreenTestContext screen) {
        assertAccountView(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * Account Update started with Enter and nothing carried over shows its search screen; F3
     * there ends on the menu with no message, not on the sign-on screen.
     */
    @StartAt("CAUP")
    @TestTemplate
    void f3OnAccountUpdateStartedWithoutSignOnEndsOnTheMenu(ScreenTestContext screen) {
        assertAccountUpdate(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * The card list started with Enter and nothing carried over shows its first page; F3 there
     * ends on the menu with no message, not on the sign-on screen.
     */
    @StartAt("CCLI")
    @TestTemplate
    void f3OnTheCardListStartedWithoutSignOnEndsOnTheMenu(ScreenTestContext screen) {
        assertCardList(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * Card View started with Enter and nothing carried over shows its search screen; F3 there
     * ends on the menu with no message, not on the sign-on screen.
     */
    @StartAt("CCDL")
    @TestTemplate
    void f3OnCardViewStartedWithoutSignOnEndsOnTheMenu(ScreenTestContext screen) {
        assertCardView(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * Card Update started with Enter and nothing carried over shows its search screen; F3 there
     * ends on the menu with no message, not on the sign-on screen.
     */
    @StartAt("CCUP")
    @TestTemplate
    void f3OnCardUpdateStartedWithoutSignOnEndsOnTheMenu(ScreenTestContext screen) {
        assertCardUpdate(screen);

        screen.pressFunctionKey("F3");

        assertFreshMenu(screen);
    }

    /**
     * On the menu reached this way nobody has signed on, and it works all the same: option 6
     * opens the transaction list with no sign-on in between, F3 there comes back to the menu,
     * and F3 on the menu shows the first sign-on screen.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void theMenuReachedWithoutSignOnOpensTheTransactionList(ScreenTestContext screen) {
        assertFreshMenu(screen);

        choose(screen, "06");
        assertTransactionList(screen);

        screen.pressFunctionKey("F3");
        assertFreshMenu(screen);

        screen.pressFunctionKey("F3");
        assertFirstSignOnScreen(screen);
    }

    /**
     * Every option transfers from the menu reached without a sign-on, as for a regular user:
     * each number from 1 to 10 opens its program's first screen and that program's F3 comes back
     * to the menu; 11 and 12 get the menu's own two answers.
     */
    @StartAt(value = "CAVW", key = "F3")
    @TestTemplate
    void theMenuReachedWithoutSignOnLetsEveryOptionThrough(ScreenTestContext screen) {
        assertFreshMenu(screen);

        for (int option = 1; option <= 10; option++) {
            choose(screen, String.format("%02d", option));
            assertTargetOf(screen, option);
            screen.pressFunctionKey("F3");
            assertFreshMenu(screen);
        }

        choose(screen, "11");
        assertMenu(screen, "11", NOT_INSTALLED);

        choose(screen, "12");
        assertMenu(screen, "12", INVALID_OPTION);
    }
}
