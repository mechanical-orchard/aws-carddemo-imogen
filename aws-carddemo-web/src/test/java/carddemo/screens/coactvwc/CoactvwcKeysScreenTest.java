package carddemo.screens.coactvwc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The keys of Account View once its screen is shown (COACTVWC 0000-MAIN with YYYY-STORE-PFKEY
 * of CSSTRPFY): Enter looks the account number up; every function key but F3 and F15 is taken
 * as Enter, and so are Clear, PA1 and PA2, which send no field; there is no invalid-key
 * message. F3 and F15 are in CoactvwcExitScreenTest.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcKeysScreenTest extends CoactvwcConversation {

    /**
     * Enter with an account number shows the account and the customer its cross-reference
     * names, every field of both records, with no message; the prompt stays 'Enter or update id
     * of account to display' and the account number stays the one field that can be typed into.
     */
    @TestTemplate
    void enterWithAnAccountNumberShowsTheAccountAndItsCustomer(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());

        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
    }

    /**
     * Another number typed over the one shown replaces every field: after an account whose
     * customer fills every field, an account with next to nothing in its records leaves nothing
     * of the first on the screen; then account 2 with all its values.
     */
    @TestTemplate
    void anotherNumberTypedOverTheOneShownReplacesEveryField(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_61.id());
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);

        lookUp(screen, ACCOUNT_62.id());
        showing(ACCOUNT_62, CUSTOMER_62).on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /**
     * Enter with nothing touched on an account shown reads the number on the screen again and
     * shows the same account, with no message, as often as it is pressed.
     */
    @TestTemplate
    void enterWithNothingTouchedShowsTheSameAccountAgain(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);

        screen.pressEnter();
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);

        screen.pressEnter();
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /**
     * Every function key from F1 to F24 but F3 and F15 looks the account number up exactly as
     * Enter does: each one in turn shows the account typed with it and no message. 'Invalid key
     * pressed' is never shown.
     */
    @TestTemplate
    void everyOtherFunctionKeyLooksTheAccountUpAsEnterDoes(ScreenTestContext screen) {
        openAccountView(screen);

        for (int key = 1; key <= 24; key++) {
            if (key == 3 || key == 15) {
                continue;
            }
            boolean first = key % 2 == 1;
            screen.fillIn("ACCTSID", first ? ACCOUNT_1.id() : ACCOUNT_2.id());
            screen.pressFunctionKey("F" + key);
            showing(first ? ACCOUNT_1 : ACCOUNT_2, first ? CUSTOMER_1 : CUSTOMER_2).on(screen);
        }
    }

    /**
     * A function key with nothing typed is answered as Enter with nothing typed: F7 on the
     * first display gives 'No input received' with '*' in the account number, and F19, F1 and
     * F13 after it give the same.
     */
    @TestTemplate
    void aFunctionKeyWithNothingTypedIsAnsweredAsEnterWithNothingTyped(ScreenTestContext screen) {
        openAccountView(screen);

        for (String key : new String[] {"F7", "F19", "F1", "F13"}) {
            screen.pressFunctionKey(key);
            prompt().number("*").message(NO_INPUT).on(screen);
        }
    }

    /**
     * A function key with a number that is refused is answered with the refusal of Enter: 'ABC'
     * sent with F12, then F2, F4 and F24 with nothing touched, each give 'Account Filter must  be
     * a non-zero 11 digit number' with 'ABC' still shown.
     */
    @TestTemplate
    void aFunctionKeyWithARefusedNumberIsAnsweredWithTheRefusal(ScreenTestContext screen) {
        openAccountView(screen);

        screen.fillIn("ACCTSID", "ABC");
        for (String key : new String[] {"F12", "F2", "F4", "F24"}) {
            screen.pressFunctionKey(key);
            prompt().number("ABC").message(NOT_A_NUMBER).on(screen);
        }
    }

    /**
     * A function key on an account shown, with nothing touched, shows the account again: F8,
     * F5, F10 and F20 on account 1. A number that is on no file, sent with F9, gets the
     * not-found answer of Enter.
     */
    @TestTemplate
    void aFunctionKeyOnAnAccountShownShowsItAgain(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        for (String key : new String[] {"F8", "F5", "F10", "F20"}) {
            screen.pressFunctionKey(key);
            showing(ACCOUNT_1, CUSTOMER_1).on(screen);
        }

        screen.fillIn("ACCTSID", NO_SUCH_ACCOUNT);
        screen.pressFunctionKey("F9");
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
    }

    /**
     * Clear sends no field. On the first display it is answered as an account number nobody
     * supplied: 'No input received', '*' in the account number, no detail. On an account shown
     * it is answered the same, whatever the screen showed: the details are gone. The
     * conversation goes on from there.
     */
    @TestTemplate
    void clearIsAnsweredAsAnAccountNumberNobodySupplied(ScreenTestContext screen) {
        openAccountView(screen);

        Keys.clear(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        Keys.clear(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /**
     * PA1 sends no field and is answered like Clear: 'No input received' with '*' on the first
     * display, on an account shown and after a refused number, which is not shown again.
     */
    @TestTemplate
    void pa1IsAnsweredAsAnAccountNumberNobodySupplied(ScreenTestContext screen) {
        openAccountView(screen);

        Keys.pa1(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_3.id());
        showing(ACCOUNT_3, CUSTOMER_3).on(screen);

        Keys.pa1(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        Keys.pa1(screen);
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * PA2 sends no field and is answered like Clear: 'No input received' with '*' on the first
     * display, on an account shown and after a number that was not found.
     */
    @TestTemplate
    void pa2IsAnsweredAsAnAccountNumberNobodySupplied(ScreenTestContext screen) {
        openAccountView(screen);

        Keys.pa2(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_50.id());
        showing(ACCOUNT_50, CUSTOMER_50).on(screen);

        Keys.pa2(screen);
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);

        Keys.pa2(screen);
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * Enter with nothing touched repeats the last answer, because the account number comes back
     * as the screen shows it: after 'No input received' the '*' comes back and counts as nothing;
     * after a refused 'ABC' the same refusal with 'ABC' shown; after a number that is on no file
     * the same not-found message.
     */
    @TestTemplate
    void enterWithNothingTouchedRepeatsTheLastAnswer(ScreenTestContext screen) {
        openAccountView(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);
        screen.pressEnter();
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
        screen.pressEnter();
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
    }

    /**
     * Every answer but that of F3 leaves the terminal on this screen under transaction CAVW,
     * and the next key is answered by this program: a first display, nothing supplied, a
     * refusal, a number not found, an account shown, a customer not found, each followed by the
     * next.
     */
    @TestTemplate
    void everyAnswerLeavesTheConversationOnThisScreen(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().on(screen);

        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, "35");
        prompt().number("35").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, ACCOUNT_73.id());
        prompt().number(ACCOUNT_73.id()).message(notInCrossReference(ACCOUNT_73.id())).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, ACCOUNT_72.id());
        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72)).on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }
}
