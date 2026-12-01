package carddemo.screens.cousr02c;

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
 * What the tests of the screen that updates a user (COUSR02C, map COUSR2A, transaction CU02)
 * share: the users on file, the texts the program sends, the two ways to the form, and what an
 * answer of the form looks like as a whole.
 *
 * <p>{@link #assertForm} asserts the header, the user id, first name, last name and type, the
 * whole message and the protection of all twelve fields, because the program builds the header
 * anew and moves no attribute on every send: each answer of a test therefore also checks
 * POPULATE-HEADER-INFO and the map's attributes. The password field is dark: what it holds is
 * never read from the screen; a test learns it from what the next save writes or refuses.
 */
abstract class Cousr02cConversation extends DualLegTest {

    static final String USER_ID_EMPTY = "User ID can NOT be empty...";
    static final String FIRST_NAME_EMPTY = "First Name can NOT be empty...";
    static final String LAST_NAME_EMPTY = "Last Name can NOT be empty...";
    static final String PASSWORD_EMPTY = "Password can NOT be empty...";
    static final String USER_TYPE_EMPTY = "User Type can NOT be empty...";
    static final String NOTHING_MODIFIED = "Please modify to update ...";
    static final String NOT_FOUND = "User ID NOT found...";
    static final String UNABLE_TO_LOOKUP = "Unable to lookup User...";
    static final String UNABLE_TO_UPDATE = "Unable to Update User...";
    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String PRESS_F5 = "Press PF5 key to save your updates ...";
    static final String USER0002_UPDATED = "User USER0002 has been updated ...";
    static final String USER0003_UPDATED = "User USER0003 has been updated ...";
    static final String NO_MESSAGE = "";

    /** What the sign-on program says when Enter is pressed with no user id. */
    static final String ENTER_USER_ID = "Please enter User ID ...";

    /** What the sign-on program says to a password that is not the one on file. */
    static final String WRONG_PASSWORD = "Wrong Password. Try again ...";

    /** The text the sign-on program leaves on an otherwise empty screen when it is left with F3. */
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    /** What the list of users says on a page behind which the file holds no further user. */
    static final String LIST_ENDS_HERE = "You have reached the bottom of the page...";

    /** What the list of users says to F7 on its first page. */
    static final String LIST_STARTS_HERE = "You are already at the top of the page...";

    /** The five fields of map COUSR2A that are UNPROT, in the order of the map. */
    static final List<String> TYPED_FIELDS = List.of("USRIDIN", "FNAME", "LNAME", "PASSWD", "USRTYPE");

    /** The seven fields of map COUSR2A that are ASKIP: the header and the message line. */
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
    record Person(String id, String firstName, String lastName, String password, String type) {

        Person withFirstName(String name) {
            return new Person(id, name, lastName, password, type);
        }

        Person withLastName(String name) {
            return new Person(id, firstName, name, password, type);
        }

        Person withPassword(String secret) {
            return new Person(id, firstName, lastName, secret, type);
        }

        Person withType(String userType) {
            return new Person(id, firstName, lastName, password, userType);
        }
    }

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

    /** One of {@link #SAMPLE_USERS}. */
    static Person sampleUser(String userId) {
        return SAMPLE_USERS.stream().filter(p -> p.id().equals(userId)).findFirst().orElseThrow();
    }

    /** USER0002 of the sample data as the fixture writes that user: AJITH KUMAR, PASSWORD, a regular user. */
    static final Person USER0002 = sampleUser("USER0002");

    /** USER0003 of the sample data as the fixture writes that user: LAURITZ ALME, PASSWORD, a regular user. */
    static final Person USER0003 = sampleUser("USER0003");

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

    /**
     * One record of the user file whose 23 bytes behind the type (SEC-USR-FILLER) hold a text of
     * their own instead of spaces.
     */
    static byte[] user(Person person, String filler) {
        byte[] bytes = user(person);
        byte[] behind = padded(filler, 23).getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(behind, 0, bytes, 57, 23);
        return UserRecord.decode(bytes).encode();
    }

    private static byte[] account() {
        AccountRecord record = new AccountRecord();
        record.setId("00000000042");
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal("-2310.08"));
        record.setCreditLimit(new BigDecimal("7500.00"));
        record.setCashCreditLimit(new BigDecimal("1500.00"));
        record.setOpenDate(StoredDate.of(LocalDate.of(2018, 11, 5)));
        record.setExpirationDate(StoredDate.of(LocalDate.of(2026, 11, 30)));
        record.setReissueDate(StoredDate.of(LocalDate.of(2022, 11, 30)));
        record.setCurrentCycleCredit(new BigDecimal("0.00"));
        record.setCurrentCycleDebit(new BigDecimal("0.00"));
        record.setAddressZip("60614");
        record.setGroupId("A000000000");
        return record.encode();
    }

    private static byte[] customer() {
        CustomerRecord record = new CustomerRecord();
        record.setId("000000042");
        record.setFirstName("Ingrid");
        record.setMiddleName("M");
        record.setLastName("Solberg");
        record.setAddressLine1("1840 Lakeview Ave");
        record.setAddressLine2("Unit 3");
        record.setAddressLine3("Chicago");
        record.setAddressStateCode("IL");
        record.setAddressCountryCode("USA");
        record.setAddressZip("60614");
        record.setPhoneNumber1("(312)555-0142");
        record.setPhoneNumber2("(312)555-0143");
        record.setSsn("456789123");
        record.setGovernmentIssuedId("IL-0000000421");
        record.setDateOfBirth(StoredDate.of(LocalDate.of(1979, 9, 23)));
        record.setEftAccountId("0045678912");
        record.setPrimaryCardHolderIndicator("Y");
        record.setFicoCreditScore("702");
        return record.encode();
    }

    private static byte[] card() {
        CardRecord record = new CardRecord();
        record.setNumber("4111000000000042");
        record.setAccountId("00000000042");
        record.setCvvCode("842");
        record.setEmbossedName("INGRID M SOLBERG");
        record.setExpirationDate(StoredDate.of(LocalDate.of(2026, 11, 30)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference() {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber("4111000000000042");
        record.setCustomerId("000000042");
        record.setAccountId("00000000042");
        return record.encode();
    }

    private static byte[] transaction() {
        TransactionRecord record = new TransactionRecord();
        record.setId("0000000000000042");
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription("Train tickets");
        record.setAmount(new BigDecimal("-73.20"));
        record.setMerchantId("800000042");
        record.setMerchantName("Lakeshore Rail");
        record.setMerchantCity("Chicago");
        record.setMerchantZip("60614");
        record.setCardNumber("4111000000000042");
        record.setOriginTimestamp("2024-01-10 17:42:10.000000");
        record.setProcessingTimestamp("2024-01-11 02:00:00.000000");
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
        otherFiles(data);
    }

    /** Adds the one record of each file that is not the user file to a fixture. */
    static void otherFiles(ScreenData data) {
        data.add(ScreenData.File.ACCTDAT, account());
        data.add(ScreenData.File.CUSTDAT, customer());
        data.add(ScreenData.File.CARDDAT, card());
        data.add(ScreenData.File.CCXREF, crossReference());
        data.add(ScreenData.File.TRANSACT, transaction());
    }

    /** The ten sample users and these users besides them, with the one record of each other file. */
    static void sampleUsersAnd(ScreenData data, Person... others) {
        List<Person> users = new ArrayList<>(SAMPLE_USERS);
        users.addAll(List.of(others));
        records(data, users);
    }

    // ------------------------------------------------------------------ the user file as it is now

    static String padded(String text, int length) {
        return String.format("%-" + length + "s", text);
    }

    private static String keyOf(String userId) {
        return HexFormat.of().formatHex(padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1));
    }

    /** The ids of the users on file now, each at its full eight characters, in the order of their bytes. */
    static List<String> keysOnFileNow(Path dir) {
        return DataDump.of(dir).get("USRSEC").keySet().stream()
                .map(key -> new String(HexFormat.of().parseHex(key), StandardCharsets.ISO_8859_1))
                .toList();
    }

    /** The ids of the users on file now, each at its full eight characters, in the order of their bytes. */
    static List<String> keysOnFileNow() {
        return keysOnFileNow(dataDir());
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

    /** Asserts that the user file holds no record under that id. */
    static void assertNoRecord(String userId) {
        assertNull(recordOnFile(userId), "the user file holds a record of '" + userId + "'");
    }

    /** Asserts that a record is on file byte for byte as given, all eighty bytes. */
    static void assertRecordIs(byte[] expected) {
        String userId = new String(expected, 0, 8, StandardCharsets.ISO_8859_1);
        byte[] record = recordOnFile(userId);
        assertNotNull(record, "no record of '" + userId + "' in the user file");
        assertEquals(
                new String(expected, StandardCharsets.ISO_8859_1),
                new String(record, StandardCharsets.ISO_8859_1),
                "the record of " + userId);
    }

    /**
     * Asserts that the record of a user holds exactly this: the id, first name, last name,
     * password and type each at its full length, padded on the right with spaces, and 23 spaces
     * behind the type.
     */
    static void assertRecordIs(Person person) {
        assertRecordIs(user(person));
    }

    /** Asserts that one of the ten users every test starts with is on file as the fixture wrote it, every byte. */
    static void assertUnchanged(String userId) {
        assertRecordIs(user(sampleUser(userId)));
    }

    /**
     * Asserts that the user file holds the ten users every test starts with and nobody else,
     * each as the fixture wrote it, every byte, except those given, whose records are byte for
     * byte as given.
     */
    static void assertSampleUsersExcept(Person... changed) {
        assertEquals(SAMPLE_IDS, keysOnFileNow(), "users on file");
        List<String> changedIds = new ArrayList<>();
        for (Person person : changed) {
            changedIds.add(person.id());
            assertRecordIs(person);
        }
        for (String id : SAMPLE_IDS) {
            if (!changedIds.contains(id)) {
                assertUnchanged(id);
            }
        }
    }

    /** Asserts that the user file is what the fixture wrote: the ten users, nothing changed, nobody added or gone. */
    static void assertNothingWritten() {
        assertSampleUsersExcept();
    }

    /** Every record of every data file as it is now. */
    static Map<String, Map<String, String>> everyRecord() {
        return DataDump.of(dataDir());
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

    /** Deletes a record of the user file from under the running application, as another administrator would. */
    static void deleteUser(String userId) {
        deleteUser(dataDir(), userId);
    }

    /** Deletes a record of the user file of a directory of data files. */
    static void deleteUser(Path dir, String userId) {
        changeUserFile(dir, "delete " + userId, users -> {
            byte[] key = padded(userId, 8).getBytes(StandardCharsets.ISO_8859_1);
            users.readAt(key);
            users.delete(key);
        });
    }

    /** Deletes every record of the user file from under the running application: the file is there and empty. */
    static void deleteEveryUser() {
        for (String id : keysOnFileNow()) {
            deleteUser(id);
        }
    }

    /** Adds a record to the user file from under the running application. */
    static void addUser(Person person) {
        addUser(dataDir(), person);
    }

    /** Adds a record to the user file of a directory of data files. */
    static void addUser(Path dir, Person person) {
        changeUserFile(dir, "add " + person.id(), users -> users.write(user(person)));
    }

    /** Rewrites the record of a user from under the running application, as another administrator would. */
    static void rewriteUser(Person person) {
        rewriteUser(dataDir(), person);
    }

    /** Rewrites the record of a user in the user file of a directory of data files. */
    static void rewriteUser(Path dir, Person person) {
        changeUserFile(dir, "rewrite " + person.id(), users -> {
            users.readAt(padded(person.id(), 8).getBytes(StandardCharsets.ISO_8859_1));
            users.rewrite(user(person));
        });
    }

    /**
     * Takes the user file away from under the running application, as a file that is closed or
     * not there: a READ then answers with a condition that is neither normal nor "not found".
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

    /**
     * Makes the user file read-only from under the running application: a record can still be
     * read, and a REWRITE is refused by the file. {@link #allowWritingToTheUserFile} undoes it.
     */
    static void refuseWritingToTheUserFile() {
        refuseWritingToTheUserFile(dataDir());
    }

    /** Makes the user file of a directory of data files read-only. */
    static void refuseWritingToTheUserFile(Path dir) {
        assertTrue(ScreenData.File.USRSEC.in(dir).toFile().setReadOnly(), "the user file could not be made read-only");
        assertTrue(dir.toFile().setReadOnly(), "the directory of the data files could not be made read-only");
    }

    /** Makes the user file writable again after {@link #refuseWritingToTheUserFile}. */
    static void allowWritingToTheUserFile() {
        allowWritingToTheUserFile(dataDir());
    }

    /** Makes the user file of a directory of data files writable again. */
    static void allowWritingToTheUserFile(Path dir) {
        assertTrue(dir.toFile().setWritable(true), "the directory of the data files could not be made writable");
        assertTrue(ScreenData.File.USRSEC.in(dir).toFile().setWritable(true), "the user file could not be made writable");
    }

    // ------------------------------------------------------------------ the ways to the form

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

    /** Signs an administrator on and takes option 3 of the menu for administrators: the form as it arrives. */
    static void openFormAs(ScreenTestContext screen, String administrator) {
        signOn(screen, administrator);
        assertFreshMenu(screen);
        choose(screen, "03");
        assertFreshForm(screen);
    }

    /** Signs ADMIN001 on and takes option 3 of the menu for administrators: the form as it arrives. */
    static void openForm(ScreenTestContext screen) {
        openFormAs(screen, "ADMIN001");
    }

    /** Types a user id over whatever USRIDIN holds and presses Enter. */
    static void fetch(ScreenTestContext screen, String userId) {
        screen.fillIn("USRIDIN", userId);
        screen.pressEnter();
    }

    /** {@link #openForm}, then USER0002 typed and Enter: the form showing AJITH KUMAR with the fetch message. */
    static void openFormWithUser0002(ScreenTestContext screen) {
        openForm(screen);
        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
    }

    /**
     * Types into the five fields of the form in the order of the map; a field given as null is
     * not touched.
     */
    static void type(ScreenTestContext screen, String userId, String firstName, String lastName, String password,
            String userType) {
        Map<String, String> typed = new LinkedHashMap<>();
        typed.put("USRIDIN", userId);
        typed.put("FNAME", firstName);
        typed.put("LNAME", lastName);
        typed.put("PASSWD", password);
        typed.put("USRTYPE", userType);
        typed.forEach((field, value) -> {
            if (value != null) {
                screen.fillIn(field, value);
            }
        });
    }

    /** Signs ADMIN001 on and takes option 1 of the menu for administrators: the first page of the list of users. */
    static void openList(ScreenTestContext screen) {
        signOn(screen, "ADMIN001");
        assertFreshMenu(screen);
        choose(screen, "01");
        assertFirstListPage(screen, SAMPLE_USERS);
    }

    /** The selection field of a row of the list of users, counted from 1. */
    static String sel(int row) {
        return String.format("SEL%04d", row);
    }

    /** Types a character into the selection field of a row of the list and presses Enter. */
    static void select(ScreenTestContext screen, int row, String character) {
        screen.fillIn(sel(row), character);
        screen.pressEnter();
    }

    /**
     * {@link #openList}, then U in the selection field of row 7 and Enter: the form as it
     * arrives from the list with USER0002 selected, AJITH KUMAR shown with the fetch message.
     */
    static void openFormFromTheListWithUser0002(ScreenTestContext screen) {
        openList(screen);
        select(screen, 7, "U");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);
    }

    // ------------------------------------------------------------------ what a screen shows

    /** What a field shows, without the blanks around it. */
    static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').strip(), "field " + field);
    }

    /**
     * What a field that can be typed into shows from its first position. A blank in front of
     * the expected text is not asserted here, only that the text behind it is there: tests of
     * such a blank assert the record a save writes and what the next save makes of the field.
     */
    static void holds(ScreenTestContext screen, String field, String expected) {
        String read = screen.readField(field).replace('\0', ' ').stripTrailing();
        if (expected.startsWith(" ")) {
            assertEquals(expected.strip(), read.strip(), "field " + field);
        } else {
            assertEquals(expected, read, "field " + field);
        }
    }

    /**
     * What the four fields of the form that show their content hold.
     *
     * @param userId USRIDIN from its first position, empty for nothing
     * @param firstName FNAME
     * @param lastName LNAME
     * @param userType USRTYPE
     */
    record Shown(String userId, String firstName, String lastName, String userType) {

        /** The same names and type beside another user id. */
        Shown withId(String id) {
            return new Shown(id, firstName, lastName, userType);
        }

        Shown withFirstName(String name) {
            return new Shown(userId, name, lastName, userType);
        }

        Shown withLastName(String name) {
            return new Shown(userId, firstName, name, userType);
        }

        Shown withType(String type) {
            return new Shown(userId, firstName, lastName, type);
        }
    }

    /** The form with nothing in its fields. */
    static final Shown BLANK = new Shown("", "", "", "");

    /** USER0002 of the sample data as a fetch shows that user. */
    static final Shown AJITH_KUMAR = new Shown("USER0002", "AJITH", "KUMAR", "U");

    /** USER0003 of the sample data as a fetch shows that user. */
    static final Shown LAURITZ_ALME = new Shown("USER0003", "LAURITZ", "ALME", "U");

    /** A user id with no names and no type beside it. */
    static Shown idOnly(String userId) {
        return new Shown(userId, "", "", "");
    }

    /** A user of the fixture as a fetch shows that user. */
    static Shown shownOf(Person person) {
        return new Shown(person.id(), person.firstName(), person.lastName(), person.type());
    }

    /**
     * An answer of the form as every send of it looks: CU02 and COUSR02C in the header, the two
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
        screen.assertScreenId("COUSR02C");
        shows(screen, "TRNNAME", "CU02");
        shows(screen, "PGMNAME", "COUSR02C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        holds(screen, "USRIDIN", shown.userId());
        holds(screen, "FNAME", shown.firstName());
        holds(screen, "LNAME", shown.lastName());
        holds(screen, "USRTYPE", shown.userType());
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        } else {
            screen.assertMessage(message);
        }
        for (String field : TYPED_FIELDS) {
            screen.assertEditable(field);
        }
        for (String field : PROTECTED_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The form as an arrival from the menu shows it: nothing in the fields and no message. */
    static void assertFreshForm(ScreenTestContext screen) {
        assertForm(screen, BLANK, NO_MESSAGE);
    }

    /** The lines of the screen as a person reads them, without the blanks around them and without empty lines. */
    static List<String> linesOf(ScreenTestContext screen) {
        return screen.getEngine().readScreenLines().stream()
                .map(line -> line.replace('\0', ' ').strip())
                .filter(line -> !line.isEmpty())
                .toList();
    }

    /** Asserts that a text is shown nowhere on the screen. */
    static void assertNotOnScreen(ScreenTestContext screen, String text) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.stream().noneMatch(line -> line.contains(text)), "'" + text + "' is on the screen: " + lines);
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

    /**
     * The text the sign-on program leaves when it answers F3: a line of its own on a screen that
     * shows no map, so nothing of the sign-on screen, of the menu for administrators or of the
     * form is there.
     */
    static void assertOnlyTheSignOffText(ScreenTestContext screen) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        for (String text : List.of("COSGN00C", "User ID", "COADM01C", "Admin Menu", "COUSR02C", "Update User",
                "First Name")) {
            assertNotOnScreen(screen, text);
        }
    }

    /**
     * The first page of the list of users (COUSR00C, CU00) as it is entered anew: page number
     * 1, nothing in the search id, no selection, and these users from the first row, each with
     * the names and the type given; the rows behind them show no user. The list reads one user
     * more than it shows; with no more than ten users on file it meets the end of the file and
     * says so in its own message.
     */
    static void assertFirstListPage(ScreenTestContext screen, List<Person> users) {
        screen.assertScreenId("COUSR00C");
        shows(screen, "TRNNAME", "CU00");
        shows(screen, "PGMNAME", "COUSR00C");
        shows(screen, "PAGENUM", "00000001");
        shows(screen, "USRIDIN", "");
        for (int row = 1; row <= 10; row++) {
            Person p = row <= users.size() ? users.get(row - 1) : new Person("", "", "", "", "");
            String nn = String.format("%02d", row);
            shows(screen, "USRID" + nn, p.id());
            shows(screen, "FNAME" + nn, p.firstName());
            shows(screen, "LNAME" + nn, p.lastName());
            shows(screen, "UTYPE" + nn, p.type());
            shows(screen, sel(row), "");
        }
        shows(screen, "ERRMSG", LIST_ENDS_HERE);
    }

    /** {@link #SAMPLE_USERS} with the record of one of them replaced. */
    static List<Person> sampleUsersWith(Person changed) {
        return SAMPLE_USERS.stream().map(p -> p.id().equals(changed.id()) ? changed : p).toList();
    }
}
