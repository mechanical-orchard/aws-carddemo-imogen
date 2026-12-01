package carddemo.screens.coadm01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

/**
 * What the tests of the menu for administrators (COADM01C, map COADM1A, transaction CA00)
 * share: the records on file, the texts the program sends, and what each kind of answer looks
 * like as a whole.
 *
 * <p>Every helper that describes the menu asserts the header, the six option lines, the six
 * empty lines below them and the protection of all twenty fields as well, because the program
 * builds header and option lines anew and moves no attribute on every send: each answer of a
 * test therefore also checks POPULATE-HEADER-INFO, BUILD-MENU-OPTIONS and the map's attributes.
 */
abstract class Coadm01cConversation extends DualLegTest {

    static final String INVALID_OPTION = "Please enter a valid option number...";
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String NOT_INSTALLED = "This option is not installed ...";

    /** The option lines BUILD-MENU-OPTIONS makes of the table in COADM02Y, OPTN001 to OPTN006. */
    static final List<String> OPTION_LINES = List.of(
            "01. User List (Security)",
            "02. User Add (Security)",
            "03. User Update (Security)",
            "04. User Delete (Security)",
            "05. Transaction Type List/Update (Db2)",
            "06. Transaction Type Maintenance (Db2)");

    /** The lines of the map no option of the table fills, OPTN007 to OPTN012. */
    static final List<String> EMPTY_LINES = List.of("OPTN007", "OPTN008", "OPTN009", "OPTN010", "OPTN011", "OPTN012");

    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME",
            "OPTN001", "OPTN002", "OPTN003", "OPTN004", "OPTN005", "OPTN006",
            "OPTN007", "OPTN008", "OPTN009", "OPTN010", "OPTN011", "OPTN012", "ERRMSG");

    /** The user ids on file in the order of the user file: the ten of the first list page, then four more. */
    static final List<String> USER_IDS = List.of(
            "ADMIN001", "ADMIN002", "USER0001", "USER0002", "USER0003", "USER0004", "USER0005",
            "USER0006", "USER0007", "USER0008", "USER0009", "USER0010", "USER0011", "USER0012");

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String firstName, String lastName, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName(firstName);
        record.setLastName(lastName);
        record.setPassword("PASSWORD");
        record.setType(type);
        return record.encode();
    }

    private static byte[] account() {
        AccountRecord record = new AccountRecord();
        record.setId("00000000011");
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal("-1250.75"));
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

    private static byte[] customer() {
        CustomerRecord record = new CustomerRecord();
        record.setId("000000011");
        record.setFirstName("Amelia");
        record.setMiddleName("Q");
        record.setLastName("Hartwell");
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

    private static byte[] card() {
        CardRecord record = new CardRecord();
        record.setNumber("4111000000000011");
        record.setAccountId("00000000011");
        record.setCvvCode("123");
        record.setEmbossedName("AMELIA Q HARTWELL");
        record.setExpirationDate(StoredDate.of(LocalDate.of(2027, 3, 31)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference() {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber("4111000000000011");
        record.setCustomerId("000000011");
        record.setAccountId("00000000011");
        return record.encode();
    }

    private static byte[] transaction() {
        TransactionRecord record = new TransactionRecord();
        record.setId("0000000000000001");
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription("Books and stationery");
        record.setAmount(new BigDecimal("-45.10"));
        record.setMerchantId("800000001");
        record.setMerchantName("Harbour Books");
        record.setMerchantCity("Seattle");
        record.setMerchantZip("98101");
        record.setCardNumber("4111000000000011");
        record.setOriginTimestamp("2024-01-10 10:15:30.000000");
        record.setProcessingTimestamp("2024-01-11 02:00:00.000000");
        return record.encode();
    }

    /**
     * Two administrators and twelve regular users, so that the user list has a second page, and
     * one record in each of the other files, so that a record changed by mistake would show.
     */
    @Override
    protected void seed(ScreenData data) {
        records(data);
    }

    /** Adds the records every test of the menu starts with. */
    static void records(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "Ada", "Lindqvist", "A"));
        data.add(ScreenData.File.USRSEC, user("ADMIN002", "Bertram", "Oyelaran", "A"));
        for (int n = 1; n <= 12; n++) {
            data.add(ScreenData.File.USRSEC, user(String.format("USER%04d", n), "First" + n, "Last" + n, "U"));
        }
        data.add(ScreenData.File.ACCTDAT, account());
        data.add(ScreenData.File.CUSTDAT, customer());
        data.add(ScreenData.File.CARDDAT, card());
        data.add(ScreenData.File.CCXREF, crossReference());
        data.add(ScreenData.File.TRANSACT, transaction());
    }

    /** The record of a user as it is in the user file now, or null when the file has none for that id. */
    static UserRecord userOnFile(String userId) {
        String key = HexFormat.of().formatHex(userId.getBytes(StandardCharsets.ISO_8859_1));
        String record = DataDump.of(dataDir()).get("USRSEC").get(key);
        return record == null ? null : UserRecord.decode(HexFormat.of().parseHex(record));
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
     * The menu as every send of it looks: the header of POPULATE-HEADER-INFO, the six option
     * lines of BUILD-MENU-OPTIONS and the six empty lines below them, what OPTION shows, the
     * whole message line, the one field that can be typed into and the nineteen that cannot.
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
        screen.assertScreenId("COADM01C");
        shows(screen, "TRNNAME", "CA00");
        shows(screen, "PGMNAME", "COADM01C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        for (int line = 1; line <= OPTION_LINES.size(); line++) {
            shows(screen, String.format("OPTN%03d", line), OPTION_LINES.get(line - 1));
        }
        for (String line : EMPTY_LINES) {
            shows(screen, line, "");
        }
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

    /**
     * The user list (COUSR00C, CU00) as entered from the menu: the first page from the start of
     * the file, no search id, nothing selected.
     */
    static void assertUserList(ScreenTestContext screen) {
        screen.assertScreenId("COUSR00C");
        shows(screen, "TRNNAME", "CU00");
        shows(screen, "USRIDIN", "");
        for (int row = 1; row <= 10; row++) {
            shows(screen, String.format("USRID%02d", row), USER_IDS.get(row - 1));
            shows(screen, String.format("SEL%04d", row), "");
        }
        shows(screen, "FNAME01", "Ada");
        shows(screen, "LNAME01", "Lindqvist");
        shows(screen, "UTYPE01", "A");
        shows(screen, "UTYPE03", "U");
        screen.assertNoMessage();
    }

    /** User Add (COUSR01C, CU01) as entered from the menu: the empty form, no message. */
    static void assertUserAdd(ScreenTestContext screen) {
        screen.assertScreenId("COUSR01C");
        shows(screen, "TRNNAME", "CU01");
        shows(screen, "FNAME", "");
        shows(screen, "LNAME", "");
        shows(screen, "USERID", "");
        shows(screen, "USRTYPE", "");
        screen.assertNoMessage();
    }

    /** User Update (COUSR02C, CU02) as entered from the menu: asking for a user id, no user shown, no message. */
    static void assertUserUpdate(ScreenTestContext screen) {
        screen.assertScreenId("COUSR02C");
        shows(screen, "TRNNAME", "CU02");
        shows(screen, "USRIDIN", "");
        shows(screen, "FNAME", "");
        shows(screen, "LNAME", "");
        shows(screen, "USRTYPE", "");
        screen.assertNoMessage();
    }

    /** User Delete (COUSR03C, CU03) as entered from the menu: asking for a user id, no user shown, no message. */
    static void assertUserDelete(ScreenTestContext screen) {
        screen.assertScreenId("COUSR03C");
        shows(screen, "TRNNAME", "CU03");
        shows(screen, "USRIDIN", "");
        shows(screen, "FNAME", "");
        shows(screen, "LNAME", "");
        shows(screen, "USRTYPE", "");
        screen.assertNoMessage();
    }

    /**
     * The first screen of the program an option number from 1 to 4 transfers to, as it looks
     * when entered from the menu with nothing selected.
     */
    static void assertTargetOf(ScreenTestContext screen, int option) {
        switch (option) {
            case 1 -> assertUserList(screen);
            case 2 -> assertUserAdd(screen);
            case 3 -> assertUserUpdate(screen);
            case 4 -> assertUserDelete(screen);
            default -> throw new IllegalArgumentException("option " + option + " transfers nowhere");
        }
    }
}
