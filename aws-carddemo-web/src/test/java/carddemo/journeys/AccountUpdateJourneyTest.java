package carddemo.journeys;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * Accounts of the sample data fetched on Account Update (COACTUPC, option 2 of COMEN01C), one
 * field changed, and the change validated.
 *
 * <p>None of the fifty customers of the sample data passes the edits of the screen as stored:
 * each has a state and zip code that 1280-EDIT-US-STATE-ZIP-CD does not accept together, and
 * most also a FICO score below 300 or a phone area code that is not in use. Four fail that one
 * edit only, the customers of accounts 00000000010, 00000000016, 00000000024 and 00000000043.
 * For these the one field changed is the zip code, to one of their state, and every field left
 * untouched then passes its edit.
 */
@ScreenTest(config = HarnessConfig.class)
class AccountUpdateJourneyTest extends Journey {

    /** An account as fetched: what a few of its fields show, and a zip code of its state. */
    private record Fetched(String account, String customer, String firstName, String lastName, String state,
            String zip, String limit, String balance, String zipOfTheState) {}

    private static final Fetched ACCOUNT_10 = new Fetched("00000000010", "000000010", "Maybell", "Mann", "CT",
            "44803", "+      5,401.00", "+        159.00", "61234");
    private static final Fetched ACCOUNT_16 = new Fetched("00000000016", "000000016", "Carroll", "Bergstrom", "VT",
            "84390", "+      8,922.00", "+        733.00", "50123");
    private static final Fetched ACCOUNT_24 = new Fetched("00000000024", "000000024", "Stefanie", "Dickinson", "KS",
            "15414", "+      5,174.00", "+        400.00", "66044");
    private static final Fetched ACCOUNT_43 = new Fetched("00000000043", "000000043", "Britney", "Waters", "OK",
            "10050", "+      6,168.00", "+        610.00", "73101");

    private static void assertShown(ScreenTestContext screen, Fetched account, String zip, String info) {
        screen.assertScreenId("COACTUPC");
        show(screen, "ACCTSID", account.account());
        show(screen, "ACSTTUS", "Y");
        show(screen, "ACRDLIM", account.limit());
        show(screen, "ACURBAL", account.balance());
        show(screen, "ACSTNUM", account.customer());
        show(screen, "ACSFNAM", account.firstName());
        show(screen, "ACSLNAM", account.lastName());
        show(screen, "ACSSTTE", account.state());
        show(screen, "ACSZIPC", zip);
        show(screen, "ACSCTRY", "USA");
        show(screen, "INFOMSG", info);
    }

    /**
     * Fetches the account, changes its zip code and presses Enter: 'Changes validated.Press F5
     * to save', with every field showing what it showed and the new zip code. F12 gives the
     * change up and shows the account as fetched again.
     */
    private static void fetchChangeTheZipAndValidate(ScreenTestContext screen, Fetched account) {
        open(screen, "02", "COACTUPC", "CAUP");
        show(screen, "INFOMSG", "Enter or update id of account to update");
        screen.fillIn("ACCTSID", account.account());
        screen.pressEnter();
        assertShown(screen, account, account.zip(), "Update account details presented above.");
        message(screen, "");

        screen.fillIn("ACSZIPC", account.zipOfTheState());
        screen.pressEnter();
        assertShown(screen, account, account.zipOfTheState(), "Changes validated.Press F5 to save");
        message(screen, "");

        screen.pressFunctionKey("F12");
        assertShown(screen, account, account.zip(), "Update account details presented above.");
        message(screen, "");
        press(screen, "F3", "COMEN01C", "CM00");
    }

    /**
     * The four accounts one after the other: each is fetched, its zip code changed to one of
     * its state, and the change validated with no field refused. Nothing is saved, and the
     * account view (COACTVWC) shows the first of them with the zip code it had.
     */
    @TestTemplate
    void oneFieldChangedOnFourAccountsPassesEveryEdit(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        fetchChangeTheZipAndValidate(screen, ACCOUNT_10);
        fetchChangeTheZipAndValidate(screen, ACCOUNT_16);
        fetchChangeTheZipAndValidate(screen, ACCOUNT_24);
        fetchChangeTheZipAndValidate(screen, ACCOUNT_43);

        open(screen, "01", "COACTVWC", "CAVW");
        screen.fillIn("ACCTSID", ACCOUNT_10.account());
        screen.pressEnter();
        screen.assertScreenId("COACTVWC");
        show(screen, "ACSFNAM", "Maybell");
        show(screen, "ACSSTTE", "CT");
        show(screen, "ACSZIPC", "44803");
        message(screen, "");
    }

    /**
     * A field other than the zip code changed on one of these accounts is refused, for the
     * pair of state and zip code that was not touched: 'Invalid zip code for state'. The zip
     * code changed as well, the change passes.
     */
    @TestTemplate
    void aFieldChangedBesideTheStoredZipIsRefusedForTheZip(ScreenTestContext screen) {
        signOn(screen, USER, "COMEN01C", "CM00");
        open(screen, "02", "COACTUPC", "CAUP");
        screen.fillIn("ACCTSID", ACCOUNT_10.account());
        screen.pressEnter();
        assertShown(screen, ACCOUNT_10, "44803", "Update account details presented above.");

        screen.fillIn("ACSTFCO", "500");
        screen.pressEnter();
        assertShown(screen, ACCOUNT_10, "44803", "Update account details presented above.");
        show(screen, "ACSTFCO", "500");
        message(screen, "Invalid zip code for state");

        screen.fillIn("ACSZIPC", "61234");
        screen.pressEnter();
        assertShown(screen, ACCOUNT_10, "61234", "Changes validated.Press F5 to save");
        show(screen, "ACSTFCO", "500");
        message(screen, "");
    }
}
