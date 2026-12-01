package carddemo.screens.coactvwc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.ScreenData;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The three reads of Account View (COACTVWC 9000-READ-ACCT): the cross-reference of the
 * account through the alternate index CXACAIX, the account on ACCTDAT, and the customer the
 * cross-reference names on CUSTDAT, each with its normal, not-found and any-other-response
 * outcome. A failed cross-reference read ends the lookup; a failed account read does not, the
 * customer is still read. Nothing is kept between two keys: every Enter reads the files anew.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcFileScreenTest extends CoactvwcConversation {

    /**
     * The customer shown is the one the cross-reference of the account names, whatever else
     * the files hold: account 74, whose cross-reference names customer 2, shows its own ten
     * account fields with the eighteen fields of customer 2, who is also the customer of
     * account 2.
     */
    @TestTemplate
    void theCustomerShownIsTheOneTheCrossReferenceNames(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_74.id());
        showing(ACCOUNT_74, CUSTOMER_2).on(screen);

        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /**
     * A number no cross-reference has: 'Account:00000000099 not found in Cross ref file.
     * Resp:000000013  Reas:0000', the message cut at its 75 characters, the number shown again,
     * no detail. The same for 99999999998, the largest number but one.
     */
    @TestTemplate
    void aNumberWithoutCrossReferenceIsNotFound(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT)
                .message("Account:00000000099 not found in Cross ref file.  Resp:000000013  Reas:0000").on(screen);

        lookUp(screen, "99999999998");
        prompt().number("99999999998")
                .message("Account:99999999998 not found in Cross ref file.  Resp:000000013  Reas:0000").on(screen);
    }

    /**
     * An account that is on ACCTDAT but has no cross-reference is not found in the
     * cross-reference file, and neither the account nor a customer is shown: the account file
     * is not read.
     */
    @TestTemplate
    void anAccountOnFileWithoutCrossReferenceIsNotFound(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_73.id());

        prompt().number(ACCOUNT_73.id())
                .message("Account:00000000073 not found in Cross ref file.  Resp:000000013  Reas:0000").on(screen);
    }

    /**
     * A number that is not found after an account was shown: the not-found message, and the
     * details of the account shown before are gone.
     */
    @TestTemplate
    void aNumberNotFoundAfterAnAccountWasShownClearsTheDetails(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);

        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
    }

    /**
     * With no cross-reference on file at all, every valid number is not found in the
     * cross-reference file, although its account and customer records are there.
     */
    @TestTemplate
    void withAnEmptyCrossReferenceFileEveryNumberIsNotFound(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            accounts(data);
            customers(data);
        });
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());
        prompt().number(ACCOUNT_1.id()).message(notInCrossReference(ACCOUNT_1.id())).on(screen);

        lookUp(screen, ACCOUNT_2.id());
        prompt().number(ACCOUNT_2.id()).message(notInCrossReference(ACCOUNT_2.id())).on(screen);
    }

    /**
     * The cross-reference file cannot be opened: the read ends in the arm for any other
     * response, 'File Error: READ     on CXACAIX   returned RESP ... ,RESP2 ...', the number
     * shown again, no detail, and no other file is read. With the file back and empty the same
     * number is not found; the conversation goes on.
     */
    @TestTemplate
    void aCrossReferenceFileThatCannotBeOpenedIsAFileError(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        takeAway(ScreenData.File.CCXREF);

        lookUp(screen, ACCOUNT_1.id());
        prompt().number(ACCOUNT_1.id()).fileNotOpen("CXACAIX").on(screen);

        screen.pressEnter();
        prompt().number(ACCOUNT_1.id()).fileNotOpen("CXACAIX").on(screen);

        putBackEmpty(ScreenData.File.CCXREF);
        screen.pressEnter();
        prompt().number(ACCOUNT_1.id()).message(notInCrossReference(ACCOUNT_1.id())).on(screen);
    }

    /**
     * The cross-reference is there, the account record is not, the customer is:
     * 'Account:00000000070 not found in Acct Master file.Resp:000000013  Reas:0000'; the
     * customer is read all the same and its eighteen fields are shown, with the ten account
     * fields of a record that was not read: no text and amounts of '+           .00'.
     */
    @TestTemplate
    void anAccountMissingFromTheAccountFileStillShowsItsCustomer(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD);

        prompt().number(ACCOUNT_WITHOUT_RECORD).account(ACCOUNT_NOT_READ).customer(CUSTOMER_70)
                .message("Account:00000000070 not found in Acct Master file.Resp:000000013  Reas:0000").on(screen);
    }

    /**
     * The same after another account was shown: nothing of the account shown before stays in
     * the ten account fields of the answer for the account that is not on file.
     */
    @TestTemplate
    void anAccountMissingFromTheAccountFileShowsNothingOfTheAccountBefore(ScreenTestContext screen) {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_60.id());
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD);

        prompt().number(ACCOUNT_WITHOUT_RECORD).account(ACCOUNT_NOT_READ).customer(CUSTOMER_70)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD)).on(screen);
    }

    /**
     * With no account on file at all, an account with cross-reference and customer is not found
     * in the account master and shows its customer.
     */
    @TestTemplate
    void withAnEmptyAccountFileTheCustomerIsStillShown(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            customers(data);
            crossReferences(data);
        });
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());

        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_NOT_READ).customer(CUSTOMER_1)
                .message(notInAccountMaster(ACCOUNT_1.id())).on(screen);
    }

    /**
     * Neither the account record nor the customer is on file: the message of the account read
     * stays ('Account:00000000071 not found in Acct Master file...', not the customer's), and no
     * detail field is shown.
     */
    @TestTemplate
    void anAccountAndACustomerBothMissingKeepTheAccountMessage(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER);

        prompt().number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)
                .message("Account:00000000071 not found in Acct Master file.Resp:000000013  Reas:0000").on(screen);
    }

    /**
     * The account file cannot be opened: 'File Error: READ     on ACCTDAT   returned RESP ...
     * ,RESP2 ...'; the customer is still read and shown, with the account fields of a record
     * that was not read. For an account whose customer is not on file the file error stays and
     * nothing is shown.
     */
    @TestTemplate
    void anAccountFileThatCannotBeOpenedIsAFileErrorAndTheCustomerIsStillRead(ScreenTestContext screen)
            throws Exception {
        openAccountView(screen);
        takeAway(ScreenData.File.ACCTDAT);

        lookUp(screen, ACCOUNT_1.id());
        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_NOT_READ).customer(CUSTOMER_1).fileNotOpen("ACCTDAT").on(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER);
        prompt().number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER).fileNotOpen("ACCTDAT").on(screen);
    }

    /**
     * Cross-reference and account found, the customer not on file: 'CustId:000000072 not found
     * in customer master.Resp: 000000013  REAS:0000000', cut at 75 characters; the ten account
     * fields are shown and the eighteen customer fields are empty.
     */
    @TestTemplate
    void aCustomerMissingFromTheCustomerFileStillShowsTheAccount(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_72.id());

        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72)
                .message("CustId:000000072 not found in customer master.Resp: 000000013  REAS:0000000").on(screen);
    }

    /**
     * With no customer on file at all, every account with a cross-reference shows its account
     * fields with the customer-not-found message of its customer id.
     */
    @TestTemplate
    void withAnEmptyCustomerFileTheAccountIsStillShown(ScreenTestContext screen) {
        reseed(data -> {
            users(data);
            accounts(data);
            crossReferences(data);
        });
        openAccountView(screen);

        lookUp(screen, ACCOUNT_3.id());
        prompt().number(ACCOUNT_3.id()).account(ACCOUNT_3)
                .message("CustId:000000003 not found in customer master.Resp: 000000013  REAS:0000000").on(screen);

        lookUp(screen, ACCOUNT_99999999999.id());
        prompt().number(ACCOUNT_99999999999.id()).account(ACCOUNT_99999999999)
                .message("CustId:999999999 not found in customer master.Resp: 000000013  REAS:0000000").on(screen);
    }

    /**
     * The customer file cannot be opened, the account is found: 'File Error: READ     on
     * CUSTDAT   returned RESP ... ,RESP2 ...', the ten account fields shown, the customer
     * fields empty.
     */
    @TestTemplate
    void aCustomerFileThatCannotBeOpenedIsAFileErrorAndTheAccountIsShown(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        takeAway(ScreenData.File.CUSTDAT);

        lookUp(screen, ACCOUNT_1.id());

        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_1).fileNotOpen("CUSTDAT").on(screen);
    }

    /**
     * The account record is missing and the customer file cannot be opened: the file error of
     * the customer read replaces the message of the account read, and no detail is shown.
     */
    @TestTemplate
    void aCustomerFileErrorReplacesTheMessageOfAMissingAccount(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        takeAway(ScreenData.File.CUSTDAT);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD);

        prompt().number(ACCOUNT_WITHOUT_RECORD).fileNotOpen("CUSTDAT").on(screen);
    }

    /**
     * An account record changed between two keys shows its new state on the next Enter with
     * nothing touched: a balance that became negative and a status that became N; there is no
     * message about a change.
     */
    @TestTemplate
    void anAccountChangedBetweenTwoKeysShowsItsNewState(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        Account changed = ACCOUNT_1.withStatus("N").withBalance("-50.25", "-         50.25");
        rewriteAccount(changed);
        screen.pressEnter();

        showing(changed, CUSTOMER_1).on(screen);
    }

    /**
     * A customer record changed between two keys shows its new state on the next Enter: the
     * first name 'Zoe' in place of 'Immanuel', everything else as before.
     */
    @TestTemplate
    void aCustomerChangedBetweenTwoKeysShowsItsNewState(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        rewriteCustomer(CUSTOMER_1.withFirstName("Zoe"));
        screen.pressEnter();

        showing(ACCOUNT_1, CUSTOMER_1.withFirstName("Zoe")).on(screen);
    }

    /**
     * The cross-reference of the account shown deleted between two keys: Enter with nothing
     * touched answers 'Account:00000000001 not found in Cross ref file...' and shows no detail.
     */
    @TestTemplate
    void aCrossReferenceDeletedBetweenTwoKeysIsNotFound(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        deleteCrossReference(CARD_1, ACCOUNT_1.id());
        screen.pressEnter();

        prompt().number(ACCOUNT_1.id()).message(notInCrossReference(ACCOUNT_1.id())).on(screen);
    }

    /**
     * The account record of the account shown deleted between two keys: Enter answers
     * 'Account:00000000001 not found in Acct Master file...' with the customer still shown; the
     * customer deleted as well, the same message with no detail at all.
     */
    @TestTemplate
    void anAccountDeletedBetweenTwoKeysIsNotFound(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        deleteAccount(ACCOUNT_1.id());
        screen.pressEnter();
        prompt().number(ACCOUNT_1.id()).account(ACCOUNT_NOT_READ).customer(CUSTOMER_1)
                .message(notInAccountMaster(ACCOUNT_1.id())).on(screen);

        deleteCustomer(CUSTOMER_1.id());
        screen.pressEnter();
        prompt().number(ACCOUNT_1.id()).message(notInAccountMaster(ACCOUNT_1.id())).on(screen);
    }

    /**
     * The customer of the account shown deleted between two keys: Enter shows the account
     * fields with 'CustId:000000002 not found in customer master...'.
     */
    @TestTemplate
    void aCustomerDeletedBetweenTwoKeysIsNotFound(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_2.id());
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);

        deleteCustomer(CUSTOMER_2.id());
        screen.pressEnter();

        prompt().number(ACCOUNT_2.id()).account(ACCOUNT_2).message(notInCustomerMaster(CUSTOMER_2.id())).on(screen);
    }

    /**
     * A number refused as not found is found once its records exist: after cross-reference,
     * account and customer for 00000000099 were added, Enter with nothing touched shows the new
     * account.
     */
    @TestTemplate
    void aNumberNotFoundIsShownOnceItsRecordsExist(ScreenTestContext screen) throws Exception {
        openAccountView(screen);
        lookUp(screen, ACCOUNT_99.id());
        prompt().number(ACCOUNT_99.id()).message(notInCrossReference(ACCOUNT_99.id())).on(screen);

        addCrossReference(CARD_99, CUSTOMER_99.id(), ACCOUNT_99.id());
        addAccount(ACCOUNT_99);
        addCustomer(CUSTOMER_99);
        screen.pressEnter();

        showing(ACCOUNT_99, CUSTOMER_99).on(screen);
    }

    /**
     * Nothing is written by any answer of the screen: after accounts shown, refusals, numbers
     * not found on each of the three files and F3, every record of every file is what it was;
     * the records of both sides are compared whole when the test ends.
     */
    @TestTemplate
    void noAnswerOfTheScreenWritesARecord(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_60.id());
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);
        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);
        screen.clearField("ACCTSID");
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);
        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
        lookUp(screen, ACCOUNT_WITHOUT_RECORD);
        prompt().number(ACCOUNT_WITHOUT_RECORD).account(ACCOUNT_NOT_READ).customer(CUSTOMER_70)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD)).on(screen);
        lookUp(screen, ACCOUNT_72.id());
        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72)).on(screen);
        lookUp(screen, ACCOUNT_61.id());
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }
}
