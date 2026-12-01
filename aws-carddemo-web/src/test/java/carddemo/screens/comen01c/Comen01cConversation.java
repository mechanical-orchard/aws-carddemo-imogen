package carddemo.screens.comen01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DualLegTest;
import carddemo.harness.ScreenData;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What the tests of the main menu (COMEN01C, map COMEN1A, transaction CM00) share: the records
 * on file, the texts the program sends, and what each kind of answer looks like as a whole.
 *
 * <p>Every helper that describes the menu asserts the header, the eleven option lines, the
 * empty twelfth line and the protection of all twenty fields as well, because the program
 * builds header and option lines anew and moves no attribute on every send: each answer of a
 * test therefore also checks POPULATE-HEADER-INFO, BUILD-MENU-OPTIONS and the map's attributes.
 */
abstract class Comen01cConversation extends DualLegTest {

    static final String INVALID_OPTION = "Please enter a valid option number...";
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String NOT_INSTALLED = "This option Pending Authorization View is not installed...";

    /** The option lines BUILD-MENU-OPTIONS makes of the table in COMEN02Y, OPTN001 to OPTN011. */
    static final List<String> OPTION_LINES = List.of(
            "01. Account View",
            "02. Account Update",
            "03. Credit Card List",
            "04. Credit Card View",
            "05. Credit Card Update",
            "06. Transaction List",
            "07. Transaction View",
            "08. Transaction Add",
            "09. Transaction Reports",
            "10. Bill Payment",
            "11. Pending Authorization View");

    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME",
            "OPTN001", "OPTN002", "OPTN003", "OPTN004", "OPTN005", "OPTN006",
            "OPTN007", "OPTN008", "OPTN009", "OPTN010", "OPTN011", "OPTN012", "ERRMSG");

    static final String ACCOUNT = "00000000011";
    static final String OTHER_ACCOUNT = "00000000022";
    static final String CARD = "4111000000000011";
    static final String SECOND_CARD = "4111000000000029";
    static final String OTHER_CARD = "4222000000000022";
    static final String FIRST_TRANSACTION = "0000000000000001";
    static final String SECOND_TRANSACTION = "0000000000000002";
    static final String THIRD_TRANSACTION = "0000000000000003";

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String password, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("MARGARET-ANNE-LOUISE");
        record.setLastName("VAN DER GOLDSMITH-LE");
        record.setPassword(password);
        record.setType(type);
        return record.encode();
    }

    private static byte[] account(String id, String balance) {
        AccountRecord record = new AccountRecord();
        record.setId(id);
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal(balance));
        record.setCreditLimit(new BigDecimal("5000.00"));
        record.setCashCreditLimit(new BigDecimal("1000.00"));
        record.setOpenDate(StoredDate.of(LocalDate.of(2019, 3, 7)));
        record.setExpirationDate(StoredDate.of(LocalDate.of(2027, 3, 31)));
        record.setReissueDate(StoredDate.of(LocalDate.of(2023, 3, 31)));
        record.setCurrentCycleCredit(new BigDecimal("0.00"));
        record.setCurrentCycleDebit(new BigDecimal("0.00"));
        record.setAddressZip("98101");
        record.setGroupId("A000000000");
        return record.encode();
    }

    private static byte[] customer(String id, String firstName, String lastName) {
        CustomerRecord record = new CustomerRecord();
        record.setId(id);
        record.setFirstName(firstName);
        record.setMiddleName("Q");
        record.setLastName(lastName);
        record.setAddressLine1("12 Harbour Street");
        record.setAddressLine2("Flat 3");
        record.setAddressLine3("Seattle");
        record.setAddressStateCode("WA");
        record.setAddressCountryCode("USA");
        record.setAddressZip("98101");
        record.setPhoneNumber1("(206)555-0101");
        record.setPhoneNumber2("(206)555-0102");
        record.setSsn("123456789");
        record.setGovernmentIssuedId("WA-0000000123");
        record.setDateOfBirth(StoredDate.of(LocalDate.of(1980, 2, 29)));
        record.setEftAccountId("0012345678");
        record.setPrimaryCardHolderIndicator("Y");
        record.setFicoCreditScore("715");
        return record.encode();
    }

    private static byte[] card(String number, String accountId, String name) {
        CardRecord record = new CardRecord();
        record.setNumber(number);
        record.setAccountId(accountId);
        record.setCvvCode("123");
        record.setEmbossedName(name);
        record.setExpirationDate(StoredDate.of(LocalDate.of(2027, 3, 31)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference(String cardNumber, String customerId, String accountId) {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber(cardNumber);
        record.setCustomerId(customerId);
        record.setAccountId(accountId);
        return record.encode();
    }

    private static byte[] transaction(String id, String cardNumber, String description, String amount) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription(description);
        record.setAmount(new BigDecimal(amount));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Seattle");
        record.setMerchantZip("98101");
        record.setCardNumber(cardNumber);
        record.setOriginTimestamp("2024-01-10 10:15:30.000000");
        record.setProcessingTimestamp("2024-01-11 02:00:00.000000");
        return record.encode();
    }

    /**
     * Regular users, an administrator and users of other types, and a little of everything the
     * ten programs behind the options read: two accounts with their customers, three cards and
     * three transactions.
     */
    @Override
    protected void seed(ScreenData data) {
        records(data);
    }

    /** Adds the records every test of the menu starts with. */
    static void records(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "PASSWORD", "A"));
        data.add(ScreenData.File.USRSEC, user("USER0001", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("USER0002", "PASSWORD", "U"));
        data.add(ScreenData.File.USRSEC, user("TYPEX001", "PASSWORD", "X"));
        data.add(ScreenData.File.USRSEC, user("TYPEBLNK", "PASSWORD", " "));
        data.add(ScreenData.File.USRSEC, user("TYPELOWU", "PASSWORD", "u"));
        data.add(ScreenData.File.ACCTDAT, account(ACCOUNT, "1250.75"));
        data.add(ScreenData.File.ACCTDAT, account(OTHER_ACCOUNT, "40.00"));
        data.add(ScreenData.File.CUSTDAT, customer("000000011", "Amelia", "Hartwell"));
        data.add(ScreenData.File.CUSTDAT, customer("000000022", "Benedict", "Okafor"));
        data.add(ScreenData.File.CARDDAT, card(CARD, ACCOUNT, "AMELIA Q HARTWELL"));
        data.add(ScreenData.File.CARDDAT, card(SECOND_CARD, ACCOUNT, "AMELIA Q HARTWELL"));
        data.add(ScreenData.File.CARDDAT, card(OTHER_CARD, OTHER_ACCOUNT, "BENEDICT Q OKAFOR"));
        data.add(ScreenData.File.CCXREF, crossReference(CARD, "000000011", ACCOUNT));
        data.add(ScreenData.File.CCXREF, crossReference(SECOND_CARD, "000000011", ACCOUNT));
        data.add(ScreenData.File.CCXREF, crossReference(OTHER_CARD, "000000022", OTHER_ACCOUNT));
        data.add(ScreenData.File.TRANSACT, transaction(FIRST_TRANSACTION, CARD, "Books and stationery", "45.10"));
        data.add(ScreenData.File.TRANSACT, transaction(SECOND_TRANSACTION, SECOND_CARD, "Ferry ticket", "9.25"));
        data.add(ScreenData.File.TRANSACT, transaction(THIRD_TRANSACTION, OTHER_CARD, "Groceries", "120.00"));
    }

    /** Signs on at the sign-on screen with the password every user of the fixture has. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Types an option number and presses Enter. */
    static void choose(ScreenTestContext screen, String option) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
    }

    /** What a field shows, without the blanks around it. */
    static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').strip(), "field " + field);
    }

    /**
     * The menu as every send of it looks: the header of POPULATE-HEADER-INFO, the eleven option
     * lines of BUILD-MENU-OPTIONS and the empty twelfth, what OPTION shows, the whole message
     * line, the one field that can be typed into and the nineteen that cannot.
     *
     * @param option what OPTION shows, empty for nothing
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertMenu(ScreenTestContext screen, String option, String message) {
        assertMenuAt(screen, "01/15/24", "08:30:00", option, message);
    }

    /**
     * The menu sent at another moment than the usual one: as {@link #assertMenu}, with the date
     * and the time of day the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    static void assertMenuAt(ScreenTestContext screen, String date, String time, String option, String message) {
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "PGMNAME", "COMEN01C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        for (int line = 1; line <= OPTION_LINES.size(); line++) {
            shows(screen, String.format("OPTN%03d", line), OPTION_LINES.get(line - 1));
        }
        shows(screen, "OPTN012", "");
        shows(screen, "OPTION", option);
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        screen.assertEditable("OPTION");
        for (String field : PROTECTED_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The menu as an arrival shows it: nothing in OPTION and no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        assertMenu(screen, "", "");
    }

    /**
     * The first screen of the sign-on program (COSGN00C, transaction CC00) as it is shown when
     * control comes to it with no communication area: an empty user id and no message.
     */
    static void assertFirstSignOnScreen(ScreenTestContext screen) {
        screen.assertScreenId("COSGN00C");
        shows(screen, "TRNNAME", "CC00");
        shows(screen, "PGMNAME", "COSGN00C");
        shows(screen, "USERID", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
        screen.assertEditable("USERID");
        screen.assertEditable("PASSWD");
    }

    /** Account View (COACTVWC, CAVW) as entered from the menu: asking for an account, none shown. */
    static void assertAccountView(ScreenTestContext screen) {
        screen.assertScreenId("COACTVWC");
        shows(screen, "TRNNAME", "CAVW");
        shows(screen, "ACCTSID", "");
        shows(screen, "ACSTNUM", "");
        shows(screen, "ACSLNAM", "");
        shows(screen, "INFOMSG", "Enter or update id of account to display");
        screen.assertNoMessage();
    }

    /** Account Update (COACTUPC, CAUP) as entered from the menu: asking for an account, none shown. */
    static void assertAccountUpdate(ScreenTestContext screen) {
        screen.assertScreenId("COACTUPC");
        shows(screen, "TRNNAME", "CAUP");
        shows(screen, "ACCTSID", "");
        shows(screen, "ACSTNUM", "");
        shows(screen, "ACSLNAM", "");
        shows(screen, "INFOMSG", "Enter or update id of account to update");
        screen.assertNoMessage();
    }

    /** The card list (COCRDLIC, CCLI) as entered from the menu: no filter, every card from the first on. */
    static void assertCardList(ScreenTestContext screen) {
        screen.assertScreenId("COCRDLIC");
        shows(screen, "TRNNAME", "CCLI");
        shows(screen, "ACCTSID", "");
        shows(screen, "CARDSID", "");
        shows(screen, "ACCTNO1", ACCOUNT);
        shows(screen, "CRDNUM1", CARD);
        shows(screen, "CRDNUM2", SECOND_CARD);
        shows(screen, "ACCTNO3", OTHER_ACCOUNT);
        shows(screen, "CRDNUM3", OTHER_CARD);
        shows(screen, "CRDNUM4", "");
    }

    /** Card View (COCRDSLC, CCDL) as entered from the menu: asking for account and card, none shown. */
    static void assertCardView(ScreenTestContext screen) {
        screen.assertScreenId("COCRDSLC");
        shows(screen, "TRNNAME", "CCDL");
        shows(screen, "ACCTSID", "");
        shows(screen, "CARDSID", "");
        shows(screen, "CRDNAME", "");
        shows(screen, "INFOMSG", "Please enter Account and Card Number");
        screen.assertNoMessage();
    }

    /** Card Update (COCRDUPC, CCUP) as entered from the menu: asking for account and card, none shown. */
    static void assertCardUpdate(ScreenTestContext screen) {
        screen.assertScreenId("COCRDUPC");
        shows(screen, "TRNNAME", "CCUP");
        shows(screen, "ACCTSID", "");
        shows(screen, "CARDSID", "");
        shows(screen, "CRDNAME", "");
        shows(screen, "INFOMSG", "Please enter Account and Card Number");
        screen.assertNoMessage();
    }

    /** The transaction list (COTRN00C, CT00) as entered from the menu: the first page, nothing selected. */
    static void assertTransactionList(ScreenTestContext screen) {
        screen.assertScreenId("COTRN00C");
        shows(screen, "TRNNAME", "CT00");
        shows(screen, "TRNIDIN", "");
        shows(screen, "SEL0001", "");
        shows(screen, "TRNID01", FIRST_TRANSACTION);
        shows(screen, "TRNID02", SECOND_TRANSACTION);
        shows(screen, "TRNID03", THIRD_TRANSACTION);
        shows(screen, "TRNID04", "");
    }

    /** Transaction View (COTRN01C, CT01) as entered from the menu: an empty form, no transaction, no message. */
    static void assertTransactionView(ScreenTestContext screen) {
        screen.assertScreenId("COTRN01C");
        shows(screen, "TRNNAME", "CT01");
        shows(screen, "TRNIDIN", "");
        shows(screen, "TRNID", "");
        shows(screen, "CARDNUM", "");
        shows(screen, "TDESC", "");
        screen.assertNoMessage();
    }

    /** Transaction Add (COTRN02C, CT02) as entered from the menu: an empty form, no message. */
    static void assertTransactionAdd(ScreenTestContext screen) {
        screen.assertScreenId("COTRN02C");
        shows(screen, "TRNNAME", "CT02");
        shows(screen, "ACTIDIN", "");
        shows(screen, "CARDNIN", "");
        shows(screen, "TRNAMT", "");
        shows(screen, "CONFIRM", "");
        screen.assertNoMessage();
    }

    /** Transaction Reports (CORPT00C, CR00) as entered from the menu: its empty form, no message. */
    static void assertReports(ScreenTestContext screen) {
        screen.assertScreenId("CORPT00C");
        shows(screen, "TRNNAME", "CR00");
        shows(screen, "MONTHLY", "");
        shows(screen, "YEARLY", "");
        shows(screen, "CUSTOM", "");
        shows(screen, "SDTMM", "");
        shows(screen, "CONFIRM", "");
        screen.assertNoMessage();
    }

    /** Bill Payment (COBIL00C, CB00) as entered from the menu: asking for an account, none preselected. */
    static void assertBillPayment(ScreenTestContext screen) {
        screen.assertScreenId("COBIL00C");
        shows(screen, "TRNNAME", "CB00");
        shows(screen, "ACTIDIN", "");
        shows(screen, "CURBAL", "");
        shows(screen, "CONFIRM", "");
        screen.assertNoMessage();
    }

    /**
     * The first screen of the program an option number from 1 to 10 transfers to, as it looks
     * when entered from the menu with nothing selected.
     */
    static void assertTargetOf(ScreenTestContext screen, int option) {
        switch (option) {
            case 1 -> assertAccountView(screen);
            case 2 -> assertAccountUpdate(screen);
            case 3 -> assertCardList(screen);
            case 4 -> assertCardView(screen);
            case 5 -> assertCardUpdate(screen);
            case 6 -> assertTransactionList(screen);
            case 7 -> assertTransactionView(screen);
            case 8 -> assertTransactionAdd(screen);
            case 9 -> assertReports(screen);
            case 10 -> assertBillPayment(screen);
            default -> throw new IllegalArgumentException("option " + option + " transfers nowhere");
        }
    }
}
