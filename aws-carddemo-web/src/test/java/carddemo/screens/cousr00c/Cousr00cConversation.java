package carddemo.screens.cousr00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What the tests of the list of users (COUSR00C, map COUSR0A, transaction CU00) share: the
 * people on file, the texts the program sends, the way to the list, and what a page of the list
 * looks like as a whole.
 *
 * <p>{@link #assertList} asserts the header, the page number, the search id, the ten selection
 * fields, the four fields of each of the ten rows, the whole message and the protection of all
 * 59 fields, because the program builds the header anew and moves no attribute on every send:
 * each answer of a test therefore also checks POPULATE-HEADER-INFO and the map's attributes.
 */
abstract class Cousr00cConversation extends DualLegTest {

    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String INVALID_SELECTION = "Invalid selection. Valid values are U and D";
    static final String ALREADY_AT_TOP = "You are already at the top of the page...";
    static final String ALREADY_AT_BOTTOM = "You are already at the bottom of the page...";
    static final String NOTHING_FROM_HERE = "You are at the top of the page...";
    static final String REACHED_BOTTOM = "You have reached the bottom of the page...";
    static final String REACHED_TOP = "You have reached the top of the page...";
    static final String LOOKUP_FAILED = "Unable to lookup User...";
    static final String NO_MESSAGE = "";

    /** The text the sign-on program leaves on an otherwise empty screen when it is left with F3. */
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    /** What the update screen says when it has fetched the user it was handed. */
    static final String PRESS_F5_TO_SAVE = "Press PF5 key to save your updates ...";

    /** What the delete screen says when it has fetched the user it was handed. */
    static final String PRESS_F5_TO_DELETE = "Press PF5 key to delete this user ...";

    static final String USER_NOT_FOUND = "User ID NOT found...";

    private static final List<String> PROTECTED_HEADER = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENUM", "ERRMSG");

    /**
     * A user as a row of the list shows one.
     *
     * @param id SEC-USR-ID, shown in USRIDnn
     * @param firstName SEC-USR-FNAME, shown in FNAMEnn
     * @param lastName SEC-USR-LNAME, shown in LNAMEnn
     * @param type SEC-USR-TYPE, shown in UTYPEnn
     */
    record Person(String id, String firstName, String lastName, String type) {}

    /** Everybody a fixture of these tests may put on file, by user id. */
    private static final Map<String, Person> PEOPLE = people();

    private static Map<String, Person> people() {
        Map<String, Person> people = new LinkedHashMap<>();
        for (Person p : List.of(
                new Person("ADMIN001", "MARGARET", "GOLD", "A"),
                new Person("ADMIN002", "RUSSELL", "RUSSELL", "A"),
                new Person("ADMIN003", "RAYMOND", "WHITMORE", "A"),
                new Person("ADMIN004", "EMMANUEL", "CASGRAIN", "A"),
                new Person("ADMIN005", "GRANVILLE", "LACHAPELLE", "A"),
                new Person("USER0001", "LAWRENCE", "THOMAS", "U"),
                new Person("USER0002", "AJITH", "KUMAR", "U"),
                new Person("USER0003", "LAURITZ", "ALME", "U"),
                new Person("USER0004", "AVERARDO", "MAZZI", "U"),
                new Person("USER0005", "LEE", "TING", "U"),
                new Person("AAAA0001", "Aaron", "Aldous", "U"),
                new Person("AAAA0002", "Abigail", "Abbot", "A"),
                new Person("user0001", "Lower", "Case", "U"),
                new Person("usera", "lower", "case", "U"),
                new Person("userb", "Lower", "Case", "U"),
                new Person("userc", "LOWER", "CASE", "A"),
                new Person("12345678", "Digits", "Only", "U"),
                new Person("23456789", "More", "Digits", "U"),
                new Person("34567890", "Most", "Digits", "A"),
                new Person("LOWTYPE1", "Lowell", "Small", "a"),
                new Person("MAXLEN01", "ABCDEFGHIJKLMNOPQRST", "abcdefghijklmnopqrst", "X"),
                new Person("SPACE001", "Mary Ann", "O'Neil-Smith", " "))) {
            people.put(p.id(), p);
        }
        for (int n = 6; n <= 130; n++) {
            String id = String.format("USER%04d", n);
            people.put(id, new Person(id, "Given" + n, "Family" + n, "U"));
        }
        return people;
    }

    /** One of the people these tests know, as a row of the list shows that user. */
    static Person personOf(String id) {
        Person p = PEOPLE.get(id);
        assertTrue(p != null, "no such person in the fixtures: " + id);
        return p;
    }

    /** The ten users of the sample data in the order of the user file: one full page and nothing behind it. */
    static final List<String> SAMPLE_USERS = List.of(
            "ADMIN001", "ADMIN002", "ADMIN003", "ADMIN004", "ADMIN005",
            "USER0001", "USER0002", "USER0003", "USER0004", "USER0005");

    /** USER00nn for each number from the first to the last, in the order of the file. */
    static List<String> users(int first, int last) {
        List<String> ids = new ArrayList<>();
        for (int n = first; n <= last; n++) {
            ids.add(String.format("USER%04d", n));
        }
        return ids;
    }

    /**
     * The ids of a file of that many users: ADMIN001 and then USER0001 upward. These ids sort
     * alike whatever the collating sequence, so the pages are the same on both sides: of 23
     * users the first page is ADMIN001 and USER0001 to USER0009, the second USER0010 to
     * USER0019, the third USER0020 to USER0022.
     */
    static List<String> listOf(int count) {
        List<String> ids = new ArrayList<>(List.of("ADMIN001"));
        ids.addAll(users(1, count - 1));
        return ids;
    }

    /** The first page of every file of ten users or more made by {@link #listOf}. */
    static final List<String> FIRST_PAGE = listOf(10);

    /** The second page of every file of twenty users or more made by {@link #listOf}. */
    static final List<String> SECOND_PAGE = users(10, 19);

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y) with the password every fixture user has. */
    static byte[] user(String id, String firstName, String lastName, String type) {
        return user(id, firstName, lastName, "PASSWORD", type);
    }

    static byte[] user(String id, String firstName, String lastName, String password, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName(firstName);
        record.setLastName(lastName);
        record.setPassword(password);
        record.setType(type);
        return record.encode();
    }

    /** The record of one of the people these tests know. */
    static byte[] user(String id) {
        Person p = PEOPLE.get(id);
        assertTrue(p != null, "no such person in the fixtures: " + id);
        return user(p.id(), p.firstName(), p.lastName(), p.type());
    }

    private static byte[] account() {
        AccountRecord record = new AccountRecord();
        record.setId("00000000021");
        record.setActiveStatus("Y");
        record.setCurrentBalance(new BigDecimal("-310.45"));
        record.setCreditLimit(new BigDecimal("7500.00"));
        record.setCashCreditLimit(new BigDecimal("1500.00"));
        record.setOpenDate(StoredDate.of(LocalDate.of(2018, 6, 12)));
        record.setExpirationDate(StoredDate.of(LocalDate.of(2026, 6, 30)));
        record.setReissueDate(StoredDate.of(LocalDate.of(2022, 6, 30)));
        record.setCurrentCycleCredit(new BigDecimal("0.00"));
        record.setCurrentCycleDebit(new BigDecimal("310.45"));
        record.setAddressZip("73301");
        record.setGroupId("B000000000");
        return record.encode();
    }

    private static byte[] customer() {
        CustomerRecord record = new CustomerRecord();
        record.setId("000000021");
        record.setFirstName("Tobias");
        record.setMiddleName("R");
        record.setLastName("Okonkwo");
        record.setAddressLine1("48 Mill Lane");
        record.setAddressLine2("Unit 9");
        record.setAddressLine3("Austin");
        record.setAddressStateCode("TX");
        record.setAddressCountryCode("USA");
        record.setAddressZip("73301");
        record.setPhoneNumber1("(512)555-0141");
        record.setPhoneNumber2("(512)555-0142");
        record.setSsn("987654321");
        record.setGovernmentIssuedId("TX-0000000456");
        record.setDateOfBirth(StoredDate.of(LocalDate.of(1975, 11, 3)));
        record.setEftAccountId("0098765432");
        record.setPrimaryCardHolderIndicator("Y");
        record.setFicoCreditScore("688");
        return record.encode();
    }

    private static byte[] card() {
        CardRecord record = new CardRecord();
        record.setNumber("4222000000000021");
        record.setAccountId("00000000021");
        record.setCvvCode("456");
        record.setEmbossedName("TOBIAS R OKONKWO");
        record.setExpirationDate(StoredDate.of(LocalDate.of(2026, 6, 30)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference() {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber("4222000000000021");
        record.setCustomerId("000000021");
        record.setAccountId("00000000021");
        return record.encode();
    }

    private static byte[] transaction() {
        TransactionRecord record = new TransactionRecord();
        record.setId("0000000000000007");
        record.setTypeCode("01");
        record.setCategoryCode("0001");
        record.setSource("POS TERM");
        record.setDescription("Garden tools");
        record.setAmount(new BigDecimal("-310.45"));
        record.setMerchantId("800000021");
        record.setMerchantName("Mill Lane Hardware");
        record.setMerchantCity("Austin");
        record.setMerchantZip("73301");
        record.setCardNumber("4222000000000021");
        record.setOriginTimestamp("2024-01-09 16:42:10.000000");
        record.setProcessingTimestamp("2024-01-10 02:00:00.000000");
        return record.encode();
    }

    /**
     * The ten users of the sample data, and one record in each of the other files, so that a
     * record changed by mistake would show.
     */
    @Override
    protected void seed(ScreenData data) {
        people(SAMPLE_USERS).accept(data);
    }

    /** A fixture holding these people in the user file and one record in each of the other files. */
    static Consumer<ScreenData> people(List<String> ids) {
        return data -> {
            for (String id : ids) {
                data.add(ScreenData.File.USRSEC, user(id));
            }
            otherFiles(data);
        };
    }

    /** A fixture of that many users: ADMIN001 and then USER0001 upward ({@link #listOf}). */
    static Consumer<ScreenData> usersOnFile(int count) {
        return people(listOf(count));
    }

    /** One record in each file the list never reads. */
    static void otherFiles(ScreenData data) {
        data.add(ScreenData.File.ACCTDAT, account());
        data.add(ScreenData.File.CUSTDAT, customer());
        data.add(ScreenData.File.CARDDAT, card());
        data.add(ScreenData.File.CCXREF, crossReference());
        data.add(ScreenData.File.TRANSACT, transaction());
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

    /** Deletes records of the user file from under the running application. */
    static void deleteUsers(List<String> ids) {
        deleteUsers(dataDir(), ids);
    }

    /** Deletes records of the user file in a directory of data files. */
    static void deleteUsers(Path dir, List<String> ids) {
        changeUserFile(dir, "delete " + ids, users -> {
            for (String id : ids) {
                byte[] key = id.getBytes(StandardCharsets.ISO_8859_1);
                users.readAt(key);
                users.delete(key);
            }
        });
    }

    static void deleteUser(String id) {
        deleteUsers(List.of(id));
    }

    /** Adds one of the people these tests know to the user file, from under the running application. */
    static void addUser(String id) {
        addUser(dataDir(), id);
    }

    /** Adds one of the people these tests know to the user file in a directory of data files. */
    static void addUser(Path dir, String id) {
        changeUserFile(dir, "add " + id, users -> users.write(user(id)));
    }

    /** Rewrites the last name of a user on file, from under the running application. */
    static void renameUser(String id, String lastName) {
        changeUserFile(dataDir(), "rename " + id, users -> {
            UserRecord record = UserRecord.decode(users.readAt(id.getBytes(StandardCharsets.ISO_8859_1)));
            record.setLastName(lastName);
            users.rewrite(record.encode());
        });
    }

    /**
     * Takes the user file away from under the running application, as a file that is closed or
     * not there: the start of a browse then answers with a condition that is neither normal nor
     * "not found". The fixture of the next test puts the file back.
     */
    static void removeUserFile() {
        removeUserFile(dataDir());
    }

    /** Takes the user file of a directory of data files away. */
    static void removeUserFile(Path dir) {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(ScreenData.File.USRSEC.in(dir).toString())) {
            admin.deleteCluster("USRSEC");
        } catch (Exception e) {
            throw new IllegalStateException("could not remove the user file", e);
        }
    }

    /**
     * Damages the user file so that a run of consecutive users can no longer be read while the
     * users before and behind them can: the block of the file that holds their records is
     * overwritten with zeros, as a block of a data set that has become unreadable. A browse
     * then starts and reads normally up to the damaged users and fails at the first of them
     * with a response that is neither normal nor the end of the file; a browse cannot start on
     * one of them.
     *
     * <p>Which users share a block follows from the size of the records and the order they were
     * written in; the caller names the first and the last user of the block, and the damage is
     * refused when the file is laid out otherwise. The file as it was is returned, to be put
     * back with {@link #restoreUserFile} before the test ends: a damaged file cannot be
     * replaced by the fixture of the next test.
     */
    static byte[] damageUsers(Path dir, String first, String last) {
        Path file = ScreenData.File.USRSEC.in(dir);
        try {
            byte[] intact = Files.readAllBytes(file);
            int block = blockOf(intact, first);
            assertEquals(block, blockOf(intact, last), last + " is not in the block of " + first);
            assertTrue(block != blockOf(intact, before(first)), "the block of " + first + " begins earlier");
            assertTrue(block != blockOf(intact, after(last)), "the block of " + last + " ends later");
            byte[] damaged = intact.clone();
            Arrays.fill(damaged, block * BLOCK_SIZE, (block + 1) * BLOCK_SIZE, (byte) 0);
            Files.write(file, damaged);
            return intact;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Damages the user file from under the running application ({@link #damageUsers(Path, String, String)}). */
    static byte[] damageUsers(String first, String last) {
        return damageUsers(dataDir(), first, last);
    }

    /** Puts the user file back as it was before {@link #damageUsers}. */
    static void restoreUserFile(Path dir, byte[] intact) {
        try {
            Files.write(ScreenData.File.USRSEC.in(dir), intact);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void restoreUserFile(byte[] intact) {
        restoreUserFile(dataDir(), intact);
    }

    /**
     * Every byte of the six data files as they are now. A user file with an unreadable block
     * has no records that can be listed, so what must not change while it is damaged is held
     * byte for byte and compared with {@link #assertDataFilesAre}.
     */
    static Map<ScreenData.File, byte[]> dataFilesNow() {
        Map<ScreenData.File, byte[]> files = new LinkedHashMap<>();
        for (ScreenData.File file : ScreenData.File.values()) {
            try {
                files.put(file, Files.readAllBytes(file.in(dataDir())));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return files;
    }

    /**
     * Asserts that no byte of the six data files differs from what {@link #dataFilesNow} held:
     * the list writes nothing (COUSR00C has no WRITE, REWRITE or DELETE), and neither does the
     * answer to a read that fails.
     */
    static void assertDataFilesAre(Map<ScreenData.File, byte[]> expected, String when) {
        Map<ScreenData.File, byte[]> now = dataFilesNow();
        for (ScreenData.File file : ScreenData.File.values()) {
            int differs = Arrays.mismatch(expected.get(file), now.get(file));
            assertEquals(-1, differs, "file " + file + " changed " + when + ": first byte that differs");
        }
    }

    private static final int BLOCK_SIZE = 4096;

    /** The block of the file that holds the record of a user: where the key is followed by the record, which begins with the key. */
    private static int blockOf(byte[] file, String userId) {
        byte[] record = (userId + userId).getBytes(StandardCharsets.ISO_8859_1);
        outer:
        for (int at = 0; at <= file.length - record.length; at++) {
            for (int i = 0; i < record.length; i++) {
                if (file[at + i] != record[i]) {
                    continue outer;
                }
            }
            return at / BLOCK_SIZE;
        }
        throw new IllegalStateException("no record of " + userId + " in the user file");
    }

    private static String before(String userId) {
        return String.format("USER%04d", Integer.parseInt(userId.substring(4)) - 1);
    }

    private static String after(String userId) {
        return String.format("USER%04d", Integer.parseInt(userId.substring(4)) + 1);
    }

    /** The ids of the users on file now, in the order of their bytes. */
    static List<String> usersOnFileNow() {
        return DataDump.of(dataDir()).get("USRSEC").keySet().stream()
                .map(key -> new String(HexFormat.of().parseHex(key), StandardCharsets.ISO_8859_1))
                .toList();
    }

    // ------------------------------------------------------------------ the way to the list

    /** Signs on at the sign-on screen with the password every user of the fixtures has. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs an administrator on and stops on the menu for administrators. */
    static void arriveOnTheMenu(ScreenTestContext screen, String userId) {
        signOn(screen, userId);
        assertFreshMenu(screen);
    }

    /** Takes option 1 of the menu for administrators: the transfer to the list. */
    static void takeOptionOne(ScreenTestContext screen) {
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
    }

    /** Signs ADMIN001 on and takes option 1 of the menu for administrators: the list as it arrives. */
    static void openList(ScreenTestContext screen) {
        arriveOnTheMenu(screen, "ADMIN001");
        takeOptionOne(screen);
    }

    /** Types a search id and presses Enter. */
    static void search(ScreenTestContext screen, String userId) {
        screen.fillIn("USRIDIN", userId);
        screen.pressEnter();
    }

    /** Types a character into the selection field of a row, counted from 1. */
    static void mark(ScreenTestContext screen, int row, String character) {
        screen.fillIn(sel(row), character);
    }

    static String sel(int row) {
        return String.format("SEL%04d", row);
    }

    // ------------------------------------------------------------------ what a screen shows

    /** What a field shows, without the blanks around it. */
    static void shows(ScreenTestContext screen, String field, String expected) {
        assertEquals(expected, screen.readField(field).replace('\0', ' ').strip(), "field " + field);
    }

    /**
     * What a page of the list is expected to show besides header and message.
     *
     * @param pageNumber the whole of PAGENUM, empty for nothing
     * @param rows the user id of each row from the first, an empty text for a row that shows no
     *     user; rows behind the last one named show no user
     * @param searchId what USRIDIN shows, empty for nothing
     * @param selections what the selection field of a row shows, by row counted from 1; rows not
     *     named show nothing
     */
    record Shown(String pageNumber, List<String> rows, String searchId, Map<Integer, String> selections) {

        /** The same page with a search id still in USRIDIN. */
        Shown search(String id) {
            return new Shown(pageNumber, rows, id, selections);
        }

        /** The same page with a character in the selection field of a row. */
        Shown selected(int row, String character) {
            Map<Integer, String> all = new LinkedHashMap<>(selections);
            all.put(row, character);
            return new Shown(pageNumber, rows, searchId, all);
        }
    }

    /** A page with that number showing these users from the first row, nothing typed. */
    static Shown page(String pageNumber, List<String> rows) {
        return new Shown(pageNumber, rows, "", Map.of());
    }

    /** A page with that number showing no user at all. */
    static Shown emptyPage(String pageNumber) {
        return page(pageNumber, List.of());
    }

    /**
     * A page of the list as every send of it looks: the header of POPULATE-HEADER-INFO, the
     * page number, the search id, the ten rows with the id, names and type of the user each
     * shows or nothing, the ten selection fields, the whole message line, the eleven fields
     * that can be typed into and the 48 that cannot.
     *
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertList(ScreenTestContext screen, Shown shown, String message) {
        assertListAt(screen, "01/15/24", "08:30:00", shown, message);
    }

    /**
     * A page of the list sent at another moment than the usual one: as {@link #assertList},
     * with the date and the time of day the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    static void assertListAt(ScreenTestContext screen, String date, String time, Shown shown, String message) {
        assertListAt(screen, date, time, shown, message, List.of());
    }

    /**
     * A page of the list on which some users show other names or another type than the fixtures
     * gave them, because their records were rewritten since: as {@link #assertList}, with each
     * of these people shown as given here.
     */
    static void assertListWith(ScreenTestContext screen, Shown shown, String message, Person... changed) {
        assertListAt(screen, "01/15/24", "08:30:00", shown, message, List.of(changed));
    }

    private static void assertListAt(ScreenTestContext screen, String date, String time, Shown shown, String message,
            List<Person> changed) {
        screen.assertScreenId("COUSR00C");
        shows(screen, "TRNNAME", "CU00");
        shows(screen, "PGMNAME", "COUSR00C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        shows(screen, "PAGENUM", shown.pageNumber());
        shows(screen, "USRIDIN", shown.searchId());
        for (int row = 1; row <= 10; row++) {
            String id = row <= shown.rows().size() ? shown.rows().get(row - 1) : "";
            Person p = id.isEmpty() ? new Person("", "", "", "") : changed.stream()
                    .filter(c -> c.id().equals(id)).findFirst().orElse(PEOPLE.get(id));
            assertTrue(p != null, "no such person in the fixtures: " + id);
            String nn = String.format("%02d", row);
            shows(screen, "USRID" + nn, p.id());
            shows(screen, "FNAME" + nn, p.firstName());
            shows(screen, "LNAME" + nn, p.lastName());
            shows(screen, "UTYPE" + nn, p.type().strip());
            shows(screen, sel(row), shown.selections().getOrDefault(row, ""));
        }
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
        assertProtection(screen);
    }

    /**
     * The protection of map COUSR0A, which no send changes: the search id and the ten selection
     * fields can be typed into, also beside a row that shows no user; the header, the page
     * number, the forty fields of the rows and the message line cannot.
     */
    static void assertProtection(ScreenTestContext screen) {
        screen.assertEditable("USRIDIN");
        for (String field : PROTECTED_HEADER) {
            screen.assertNotEditable(field);
        }
        for (int row = 1; row <= 10; row++) {
            String nn = String.format("%02d", row);
            screen.assertEditable(sel(row));
            screen.assertNotEditable("USRID" + nn);
            screen.assertNotEditable("FNAME" + nn);
            screen.assertNotEditable("LNAME" + nn);
            screen.assertNotEditable("UTYPE" + nn);
        }
    }

    /** The menu for administrators (COADM01C, CA00) as an arrival shows it: nothing in OPTION and no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        screen.assertScreenId("COADM01C");
        shows(screen, "TRNNAME", "CA00");
        shows(screen, "OPTN001", "01. User List (Security)");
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
     * The update screen (COUSR02C, CU02) as it arrives with a user selected on the list: the
     * id in USRIDIN and that user's names and type fetched, with the message of a fetch.
     */
    static void assertUpdateScreenFor(ScreenTestContext screen, String userId) {
        Person p = PEOPLE.get(userId);
        screen.assertScreenId("COUSR02C");
        shows(screen, "TRNNAME", "CU02");
        shows(screen, "PGMNAME", "COUSR02C");
        shows(screen, "USRIDIN", p.id());
        shows(screen, "FNAME", p.firstName());
        shows(screen, "LNAME", p.lastName());
        shows(screen, "USRTYPE", p.type());
        shows(screen, "ERRMSG", PRESS_F5_TO_SAVE);
    }

    /**
     * The update screen as it arrives with the id of a user the file no longer has: the id in
     * USRIDIN, no names, no type, and the update screen's own message for a user it cannot find.
     */
    static void assertUpdateScreenFindsNobody(ScreenTestContext screen, String userId) {
        screen.assertScreenId("COUSR02C");
        shows(screen, "TRNNAME", "CU02");
        shows(screen, "USRIDIN", userId);
        shows(screen, "FNAME", "");
        shows(screen, "LNAME", "");
        shows(screen, "USRTYPE", "");
        shows(screen, "ERRMSG", USER_NOT_FOUND);
    }

    /**
     * The delete screen (COUSR03C, CU03) as it arrives with a user selected on the list: the
     * id in USRIDIN and that user's names and type shown, with the message of a fetch.
     */
    static void assertDeleteScreenFor(ScreenTestContext screen, String userId) {
        Person p = PEOPLE.get(userId);
        screen.assertScreenId("COUSR03C");
        shows(screen, "TRNNAME", "CU03");
        shows(screen, "PGMNAME", "COUSR03C");
        shows(screen, "USRIDIN", p.id());
        shows(screen, "FNAME", p.firstName());
        shows(screen, "LNAME", p.lastName());
        shows(screen, "USRTYPE", p.type());
        shows(screen, "ERRMSG", PRESS_F5_TO_DELETE);
    }
}
