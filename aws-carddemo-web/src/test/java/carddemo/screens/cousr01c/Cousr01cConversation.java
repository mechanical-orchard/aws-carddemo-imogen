package carddemo.screens.cousr01c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the tests of the screen that adds a user (COUSR01C, map COUSR1A, transaction CU01)
 * share: the users on file, the texts the program sends, the way to the form, and what an
 * answer of the form looks like as a whole.
 *
 * <p>{@link #assertForm} asserts the header, the four fields that show what they hold, the whole
 * message and the protection of all twelve fields, because the program builds the header anew
 * and moves no attribute on every send: each answer of a test therefore also checks
 * POPULATE-HEADER-INFO and the map's attributes. What the dark password field holds cannot be
 * read from a screen; the tests show it by the record the next Enter writes.
 */
abstract class Cousr01cConversation extends DualLegTest {

    static final String FIRST_NAME_EMPTY = "First Name can NOT be empty...";
    static final String LAST_NAME_EMPTY = "Last Name can NOT be empty...";
    static final String USER_ID_EMPTY = "User ID can NOT be empty...";
    static final String PASSWORD_EMPTY = "Password can NOT be empty...";
    static final String USER_TYPE_EMPTY = "User Type can NOT be empty...";
    static final String ALREADY_EXISTS = "User ID already exist...";
    static final String UNABLE_TO_ADD = "Unable to Add User...";
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String NEWUSR01_ADDED = "User NEWUSR01 has been added ...";
    static final String NO_MESSAGE = "";

    /** What the sign-on program says when Enter is pressed with no user id. */
    static final String ENTER_USER_ID = "Please enter User ID ...";

    /** The text the sign-on program leaves on an otherwise empty screen when it is left with F3. */
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    /** The five fields of map COUSR1A that are UNPROT, in the order of the map. */
    static final List<String> TYPED_FIELDS = List.of("FNAME", "LNAME", "USERID", "PASSWD", "USRTYPE");

    /** The seven fields of map COUSR1A that are ASKIP: header and message line. */
    static final List<String> PROTECTED_FIELDS =
            List.of("TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ERRMSG");

    /**
     * A user on file.
     *
     * @param id SEC-USR-ID
     * @param firstName SEC-USR-FNAME
     * @param lastName SEC-USR-LNAME
     * @param password SEC-USR-PWD
     * @param type SEC-USR-TYPE
     */
    record Person(String id, String firstName, String lastName, String password, String type) {}

    /** The ten users every test starts with, in the order of the user file: those of the sample data. */
    static final List<Person> SAMPLE_USERS = List.of(
            new Person("ADMIN001", "MARGARET", "GOLD", "PASSWORD", "A"),
            new Person("ADMIN002", "RUSSELL", "RUSSELL", "PASSWORD", "A"),
            new Person("ADMIN003", "RAYMOND", "WHITMORE", "PASSWORD", "A"),
            new Person("ADMIN004", "EMMANUEL", "CASGRAIN", "PASSWORD", "A"),
            new Person("ADMIN005", "GRANVILLE", "LACHAPELLE", "PASSWORD", "A"),
            new Person("USER0001", "LAWRENCE", "THOMAS", "PASSWORD", "U"),
            new Person("USER0002", "AJITH", "KUMAR", "PASSWORD", "U"),
            new Person("USER0003", "LAURITZ", "ALME", "PASSWORD", "U"),
            new Person("USER0004", "AVERARDO", "MAZZI", "PASSWORD", "U"),
            new Person("USER0005", "LEE", "TING", "PASSWORD", "U"));

    /** The ids of {@link #SAMPLE_USERS}. */
    static final List<String> SAMPLE_IDS = SAMPLE_USERS.stream().map(Person::id).toList();

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y); the 23 bytes behind the type are spaces. */
    static byte[] user(Person person) {
        UserRecord record = new UserRecord();
        record.setId(person.id());
        record.setFirstName(person.firstName());
        record.setLastName(person.lastName());
        record.setPassword(person.password());
        record.setType(person.type());
        return record.encode();
    }

    private static byte[] account() {
        AccountRecord record = new AccountRecord();
        record.setId("00000000021");
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal("-310.45"));
        record.setCreditLimit(new BigDecimal("7500.00"));
        record.setCashCreditLimit(new BigDecimal("1500.00"));
        record.setOpenDate(StoredDate.of(LocalDate.of(2020, 6, 1)));
        record.setExpirationDate(StoredDate.of(LocalDate.of(2028, 6, 30)));
        record.setReissueDate(StoredDate.of(LocalDate.of(2024, 6, 30)));
        record.setCurrentCycleCredit(new BigDecimal("0.00"));
        record.setCurrentCycleDebit(new BigDecimal("0.00"));
        record.setAddressZip("60601");
        record.setGroupId("A000000000");
        return record.encode();
    }

    private static byte[] customer() {
        CustomerRecord record = new CustomerRecord();
        record.setId("000000021");
        record.setFirstName("Ines");
        record.setMiddleName("R");
        record.setLastName("Castellan");
        record.setAddressLine1("48 Lakeshore Drive");
        record.setAddressLine2("Suite 9");
        record.setAddressLine3("Chicago");
        record.setAddressStateCode("IL");
        record.setAddressCountryCode("USA");
        record.setAddressZip("60601");
        record.setPhoneNumber1("(312)555-0141");
        record.setPhoneNumber2("(312)555-0142");
        record.setSsn("234567891");
        record.setGovernmentIssuedId("IL-0000000456");
        record.setDateOfBirth(StoredDate.of(LocalDate.of(1975, 11, 30)));
        record.setEftAccountId("0023456789");
        record.setPrimaryCardHolderIndicator("Y");
        record.setFicoCreditScore("702");
        return record.encode();
    }

    private static byte[] card() {
        CardRecord record = new CardRecord();
        record.setNumber("4111000000000021");
        record.setAccountId("00000000021");
        record.setCvvCode("321");
        record.setEmbossedName("INES R CASTELLAN");
        record.setExpirationDate(StoredDate.of(LocalDate.of(2028, 6, 30)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference() {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber("4111000000000021");
        record.setCustomerId("000000021");
        record.setAccountId("00000000021");
        return record.encode();
    }

    private static byte[] transaction() {
        TransactionRecord record = new TransactionRecord();
        record.setId("0000000000000021");
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription("Garden tools");
        record.setAmount(new BigDecimal("-62.30"));
        record.setMerchantId("800000021");
        record.setMerchantName("Lakeshore Hardware");
        record.setMerchantCity("Chicago");
        record.setMerchantZip("60601");
        record.setCardNumber("4111000000000021");
        record.setOriginTimestamp("2024-01-09 16:20:10.000000");
        record.setProcessingTimestamp("2024-01-10 02:00:00.000000");
        return record.encode();
    }

    /**
     * The ten users of the sample data, and one record in each of the other files, so that a
     * record changed by mistake would show.
     */
    @Override
    protected void seed(ScreenData data) {
        records(data, SAMPLE_USERS);
    }

    /** Adds these users and the one record of each other file to a fixture. */
    static void records(ScreenData data, List<Person> users) {
        for (Person person : users) {
            data.add(ScreenData.File.USRSEC, user(person));
        }
        data.add(ScreenData.File.ACCTDAT, account());
        data.add(ScreenData.File.CUSTDAT, customer());
        data.add(ScreenData.File.CARDDAT, card());
        data.add(ScreenData.File.CCXREF, crossReference());
        data.add(ScreenData.File.TRANSACT, transaction());
    }

    // ------------------------------------------------------------------ the user file as it is now

    private static String padded(String text, int length) {
        return String.format("%-" + length + "s", text);
    }

    private static String keyOf(String userId) {
        return HexFormat.of().formatHex(padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1));
    }

    /** The ids of the users on file now, each with its trailing spaces removed, in the order of their bytes. */
    static List<String> usersOnFileNow() {
        return usersOnFileNow(dataDir());
    }

    /** The ids of the users in the user file of a directory of data files. */
    static List<String> usersOnFileNow(Path dir) {
        return DataDump.of(dir).get("USRSEC").keySet().stream()
                .map(key -> new String(HexFormat.of().parseHex(key), StandardCharsets.ISO_8859_1).stripTrailing())
                .toList();
    }

    /** The record of a user as the file holds it now, or null when the file has none under that key. */
    static byte[] recordOnFile(String userId) {
        return recordOnFile(dataDir(), userId);
    }

    /** The record of a user in the user file of a directory of data files, or null. */
    static byte[] recordOnFile(Path dir, String userId) {
        String record = DataDump.of(dir).get("USRSEC").get(keyOf(userId));
        return record == null ? null : HexFormat.of().parseHex(record);
    }

    /**
     * Asserts the record of a user as WRITE-USER-SEC-FILE writes it: 80 bytes, the id in bytes
     * 0 to 7, the first name in 8 to 27, the last name in 28 to 47, the password in 48 to 55
     * and the type in byte 56, each as given and padded on the right with spaces. The 23 bytes
     * behind the type are SEC-USR-FILLER, to which the program moves nothing.
     */
    static void assertRecord(String userId, String firstName, String lastName, String password, String type) {
        assertRecord(dataDir(), userId, firstName, lastName, password, type);
    }

    /** {@link #assertRecord(String, String, String, String, String)} for the user file of a directory of data files. */
    static void assertRecord(Path dir, String userId, String firstName, String lastName, String password,
            String type) {
        byte[] record = recordOnFile(dir, userId);
        assertNotNull(record, "no record of '" + userId + "' in the user file");
        assertEquals(80, record.length, "length of the record of " + userId);
        assertEquals(
                padded(userId, 8) + "|" + padded(firstName, 20) + "|" + padded(lastName, 20) + "|"
                        + padded(password, 8) + "|" + type,
                text(record, 0, 8) + "|" + text(record, 8, 20) + "|" + text(record, 28, 20) + "|"
                        + text(record, 48, 8) + "|" + text(record, 56, 1),
                "id, first name, last name, password and type of the record of " + userId);
    }

    private static String text(byte[] record, int from, int length) {
        return new String(record, from, length, StandardCharsets.ISO_8859_1);
    }

    /** Asserts that the user file holds no record under that id. */
    static void assertNoRecord(String userId) {
        assertNull(recordOnFile(userId), "the user file holds a record of '" + userId + "'");
    }

    /** Asserts that one of the ten users every test starts with is on file as the fixture wrote it, every byte. */
    static void assertUnchanged(String userId) {
        Person person = SAMPLE_USERS.stream().filter(p -> p.id().equals(userId)).findFirst().orElseThrow();
        assertEquals(HexFormat.of().formatHex(user(person)), HexFormat.of().formatHex(recordOnFile(userId)),
                "the record of " + userId);
    }

    /**
     * Asserts that the user file holds the ten users every test starts with, each as the fixture
     * wrote it, and besides them exactly the users named, in the order of the file.
     */
    static void assertUsersOnFile(String... idsBesidesTheSampleUsers) {
        List<String> expected = new ArrayList<>(SAMPLE_IDS);
        expected.addAll(List.of(idsBesidesTheSampleUsers));
        expected.sort((a, b) -> keyOf(a).compareTo(keyOf(b)));
        assertEquals(expected, usersOnFileNow(), "users on file");
        for (String id : SAMPLE_IDS) {
            assertUnchanged(id);
        }
    }

    /** Asserts that the user file is what the fixture wrote: the ten users, nobody added, nothing changed. */
    static void assertNobodyAdded() {
        assertUsersOnFile();
    }

    // ------------------------------------------------------------------ the user file, changed between two keys

    private interface FileChange {
        void on(VsamSqliteFile users) throws Exception;
    }

    private static void changeUserFile(Path dir, String what, FileChange change) {
        try (VsamSqliteFile users = new VsamSqliteFile(ScreenData.File.USRSEC.in(dir).toString())) {
            users.openIO("USRSEC");
            change.on(users);
        } catch (Exception e) {
            throw new IllegalStateException("could not " + what, e);
        }
    }

    /** Deletes a record of the user file from under the running application. */
    static void deleteUser(String userId) {
        changeUserFile(dataDir(), "delete " + userId, users -> {
            byte[] key = padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1);
            users.readAt(key);
            users.delete(key);
        });
    }

    /** Adds a record to the user file from under the running application. */
    static void addUser(Person person) {
        addUser(dataDir(), person);
    }

    /** Adds a record to the user file of a directory of data files. */
    static void addUser(Path dir, Person person) {
        changeUserFile(dir, "add " + person.id(), users -> users.write(user(person)));
    }

    /**
     * Takes the user file away from under the running application, as a file that is closed or
     * not there: a WRITE then answers with a condition that is neither normal nor "duplicate".
     * {@link #reseed} or the fixture of the next test puts the file back.
     */
    static void removeUserFile() {
        removeUserFile(dataDir());
    }

    /** Takes the user file of a directory of data files away. */
    static void removeUserFile(Path dir) {
        try (VsamSqliteClusterAdmin admin =
                VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dir).toString())) {
            admin.deleteCluster("USRSEC");
        } catch (Exception e) {
            throw new IllegalStateException("could not remove the user file", e);
        }
    }

    // ------------------------------------------------------------------ the way to the form

    /** Signs on at the sign-on screen. */
    static void signOn(ScreenTestContext screen, String userId, String password) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", password);
        screen.pressEnter();
    }

    /** Signs on at the sign-on screen with the password every user of the fixture has. */
    static void signOn(ScreenTestContext screen, String userId) {
        signOn(screen, userId, "PASSWORD");
    }

    /** Types an option number on a menu and presses Enter. */
    static void choose(ScreenTestContext screen, String option) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
    }

    /** Signs ADMIN001 on and takes option 2 of the menu for administrators: the form as it arrives. */
    static void openForm(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "02");
        assertFreshForm(screen);
    }

    /**
     * Types into the five fields of the form in the order of the map; a field given as null is
     * not touched.
     */
    static void type(ScreenTestContext screen, String firstName, String lastName, String userId, String password,
            String userType) {
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("FNAME", firstName);
        typed.put("LNAME", lastName);
        typed.put("USERID", userId);
        typed.put("PASSWD", password);
        typed.put("USRTYPE", userType);
        typed.forEach((field, value) -> {
            if (value != null) {
                screen.fillIn(field, value);
            }
        });
    }

    /** Types the complete form these tests use: JOHN SMITH, NEWUSR01, password SECRET01, a regular user. */
    static void typeCompleteForm(ScreenTestContext screen) {
        type(screen, "JOHN", "SMITH", "NEWUSR01", "SECRET01", "U");
    }

    // ------------------------------------------------------------------ what a screen shows

    /** What a field shows, without the blanks around it. */
    static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').strip(), "field " + field);
    }

    /** What a field that can be typed into shows, character for character from its first position. */
    static void holds(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').stripTrailing(), "field " + field);
    }

    /**
     * Whether the screen under test is the original's terminal and not the Java's page. The two
     * are read differently in two respects. A field of a terminal is read with the blanks in
     * front of its value, a field of the page without them. And the lines of a terminal include
     * what its fields hold, while the lines of the page are its text, in which the value of an
     * input does not appear. Where a test expects one of the two of what it reads, it expects
     * it on the terminal and reads the page as the page can be read. Neither difference is one
     * of the program: the comparison of what the two runs show keeps the blanks in front of
     * every field that can be typed into, and Cousr01cWebTest asserts the value of each input
     * as the page carries it.
     */
    static boolean onATerminal(ScreenTestContext screen) {
        return screen.getTarget() == Target.LEGACY;
    }

    /**
     * What the four fields of the form that show their content hold.
     *
     * @param firstName FNAME from its first position, empty for nothing
     * @param lastName LNAME
     * @param userId USERID
     * @param userType USRTYPE
     */
    record Shown(String firstName, String lastName, String userId, String userType) {}

    /** The form with nothing in its fields. */
    static final Shown BLANK = new Shown("", "", "", "");

    /** The complete form of {@link #typeCompleteForm} as a redisplay shows it. */
    static final Shown JOHN_SMITH = new Shown("JOHN", "SMITH", "NEWUSR01", "U");

    /**
     * An answer of the form as every send of it looks: CU01 and COUSR01C in the header, the two
     * titles, date and time, what the four visible fields hold, the whole message line, the
     * five fields that can be typed into and the seven that cannot.
     *
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertForm(ScreenTestContext screen, Shown shown, String message) {
        assertFormAt(screen, "01/15/24", "08:30:00", shown, message);
    }

    /**
     * The form sent at another moment than the usual one: as {@link #assertForm}, with the date
     * and the time of day the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    static void assertFormAt(ScreenTestContext screen, String date, String time, Shown shown, String message) {
        screen.assertScreenId("COUSR01C");
        shows(screen, "TRNNAME", "CU01");
        shows(screen, "PGMNAME", "COUSR01C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        holds(screen, "FNAME", shown.firstName());
        holds(screen, "LNAME", shown.lastName());
        holds(screen, "USERID", shown.userId());
        holds(screen, "USRTYPE", shown.userType());
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        for (String field : TYPED_FIELDS) {
            screen.assertEditable(field);
        }
        for (String field : PROTECTED_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The lines of the screen as a person reads them, without the blanks around them and without empty lines. */
    static List<String> linesOf(ScreenTestContext screen) {
        return screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
    }

    /** Asserts that a text is shown somewhere on the screen. */
    static void assertOnScreen(ScreenTestContext screen, String text) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.stream().anyMatch(line -> line.contains(text)), "'" + text + "' is not on the screen: " + lines);
    }

    /** Asserts that a text is shown nowhere on the screen. */
    static void assertNotOnScreen(ScreenTestContext screen, String text) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.stream().noneMatch(line -> line.contains(text)), "'" + text + "' is on the screen: " + lines);
    }

    /** The form as an arrival shows it: nothing in the fields and no message. */
    static void assertFreshForm(ScreenTestContext screen) {
        assertForm(screen, BLANK, NO_MESSAGE);
    }

    /** The menu for administrators (COADM01C, CA00) as an arrival shows it: nothing in OPTION and no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        screen.assertScreenId("COADM01C");
        shows(screen, "TRNNAME", "CA00");
        shows(screen, "PGMNAME", "COADM01C");
        shows(screen, "OPTN001", "01. User List (Security)");
        shows(screen, "OPTN002", "02. User Add (Security)");
        shows(screen, "OPTN003", "03. User Update (Security)");
        shows(screen, "OPTN004", "04. User Delete (Security)");
        shows(screen, "OPTN005", "05. Transaction Type List/Update (Db2)");
        shows(screen, "OPTN006", "06. Transaction Type Maintenance (Db2)");
        shows(screen, "OPTION", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** The main menu (COMEN01C, CM00) as an arrival shows it: nothing in OPTION and no message. */
    static void assertFreshMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "PGMNAME", "COMEN01C");
        shows(screen, "OPTN001", "01. Account View");
        shows(screen, "OPTION", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
    }

    /**
     * The first screen of the sign-on program (COSGN00C, CC00) as it is shown when control comes
     * to it with no communication area: an empty user id and no message.
     */
    static void assertFirstSignOnScreen(ScreenTestContext screen) {
        assertSignOnScreen(screen, NO_MESSAGE);
        screen.assertNoMessage();
    }

    /**
     * The text the sign-on program leaves when it answers F3: a line of its own on a screen that
     * shows no map, so nothing of the sign-on screen, of the menu for administrators or of the
     * form is there.
     */
    static void assertOnlyTheSignOffText(ScreenTestContext screen) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        for (String text : List.of("COSGN00C", "User ID", "COADM01C", "Admin Menu", "COUSR01C", "Add User",
                "First Name")) {
            assertNotOnScreen(screen, text);
        }
    }

    /** The sign-on screen (COSGN00C, CC00) with an empty user id and that whole message. */
    static void assertSignOnScreen(ScreenTestContext screen, String message) {
        screen.assertScreenId("COSGN00C");
        shows(screen, "TRNNAME", "CC00");
        shows(screen, "PGMNAME", "COSGN00C");
        shows(screen, "USERID", "");
        shows(screen, "ERRMSG", message);
        screen.assertEditable("USERID");
        screen.assertEditable("PASSWD");
    }
}
