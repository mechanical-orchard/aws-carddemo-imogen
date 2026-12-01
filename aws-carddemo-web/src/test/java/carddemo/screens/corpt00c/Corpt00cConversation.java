package carddemo.screens.corpt00c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the tests of the screen that asks for a transaction report (CORPT00C, map CORPT0A,
 * transaction CR00) share: the records on file, the texts the program sends, the way to the
 * form, what an answer of the form looks like as a whole, and what the queue JOBS holds.
 *
 * <p>{@link #assertForm} asserts the header, the ten fields that can be typed into, the whole
 * message and the protection of all seventeen fields, because the program builds the header
 * anew and moves no attribute on every send: each answer of a test therefore also checks
 * POPULATE-HEADER-INFO and the map's attributes.
 *
 * <p>The program's one output is the deck of seventeen records it writes to the queue JOBS
 * (JOB-DATA-1, one WRITEQ TD each). The queue is a file beside the data files; each record is in
 * it without the spaces behind its text, followed by a line feed. {@link #assertQueueHolds}
 * asserts that file byte for byte.
 */
abstract class Corpt00cConversation extends DualLegTest {

    static final String INVALID_KEY = "Invalid key pressed. Please see below...";
    static final String SELECT_A_TYPE = "Select a report type to print report...";
    static final String START_MONTH_EMPTY = "Start Date - Month can NOT be empty...";
    static final String START_DAY_EMPTY = "Start Date - Day can NOT be empty...";
    static final String START_YEAR_EMPTY = "Start Date - Year can NOT be empty...";
    static final String END_MONTH_EMPTY = "End Date - Month can NOT be empty...";
    static final String END_DAY_EMPTY = "End Date - Day can NOT be empty...";
    static final String END_YEAR_EMPTY = "End Date - Year can NOT be empty...";
    static final String START_MONTH_INVALID = "Start Date - Not a valid Month...";
    static final String START_DAY_INVALID = "Start Date - Not a valid Day...";
    static final String END_MONTH_INVALID = "End Date - Not a valid Month...";
    static final String END_DAY_INVALID = "End Date - Not a valid Day...";
    static final String START_DATE_INVALID = "Start Date - Not a valid date...";
    static final String END_DATE_INVALID = "End Date - Not a valid date...";
    static final String CONFIRM_MONTHLY = "Please confirm to print the Monthly report...";
    static final String CONFIRM_YEARLY = "Please confirm to print the Yearly report...";
    static final String CONFIRM_CUSTOM = "Please confirm to print the Custom report...";
    static final String MONTHLY_SUBMITTED = "Monthly report submitted for printing ...";
    static final String YEARLY_SUBMITTED = "Yearly report submitted for printing ...";
    static final String CUSTOM_SUBMITTED = "Custom report submitted for printing ...";
    static final String UNABLE_TO_WRITE = "Unable to Write TDQ (JOBS)...";
    static final String NO_MESSAGE = "";

    /** What the sign-on program says when Enter is pressed with no user id. */
    static final String ENTER_USER_ID = "Please enter User ID ...";

    /** The text the sign-on program leaves on an otherwise empty screen when it is left with F3. */
    static final String SIGN_OFF_TEXT = "Thank you for using CardDemo application...";

    /** The answer to a confirmation that is neither blank nor one of Y, y, N, n: the character between double quotes. */
    static String notAValidConfirmation(String character) {
        return "\"" + character + "\" is not a valid value to confirm...";
    }

    /** The ten fields of map CORPT0A that are UNPROT, in the order of the map. */
    static final List<String> INPUT_FIELDS = List.of(
            "MONTHLY", "YEARLY", "CUSTOM", "SDTMM", "SDTDD", "SDTYYYY", "EDTMM", "EDTDD", "EDTYYYY", "CONFIRM");

    /** The seven fields of map CORPT0A that are ASKIP: the header and the message line. */
    static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "ERRMSG");

    /** The texts of map CORPT0A, as a person reads them on the screen; the two slashes of each date apart. */
    static final List<String> LITERALS = List.of(
            "Tran:", "Date:", "Prog:", "Time:", "Transaction Reports",
            "Monthly (Current Month)", "Yearly (Current Year)", "Custom (Date Range)",
            "Start Date :", "End Date :", "(MM/DD/YYYY)",
            "The Report will be submitted for printing. Please confirm:", "(Y/N)",
            "ENTER=Continue  F3=Back");

    static final String ACCOUNT = "00000000011";
    static final String CARD = "4111000000000011";
    static final String FIRST_TRANSACTION = "0000000000000001";
    static final String SECOND_TRANSACTION = "0000000000000002";

    // ------------------------------------------------------------------ the records on file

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
        record.setId(ACCOUNT);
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
        record.setNumber(CARD);
        record.setAccountId(ACCOUNT);
        record.setCvvCode("123");
        record.setEmbossedName("AMELIA Q HARTWELL");
        record.setExpirationDate(StoredDate.of(LocalDate.of(2027, 3, 31)));
        record.setActiveStatus("Y");
        return record.encode();
    }

    private static byte[] crossReference() {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber(CARD);
        record.setCustomerId("000000011");
        record.setAccountId(ACCOUNT);
        return record.encode();
    }

    /** One record of the transaction file (TRAN-RECORD of CVTRA05Y), the file the report would be made from. */
    static byte[] transaction(String id, String description, String amount, String processed) {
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
        record.setCardNumber(CARD);
        record.setOriginTimestamp(processed + " 10:15:30.000000");
        record.setProcessingTimestamp(processed + " 22:00:00.000000");
        return record.encode();
    }

    /**
     * A regular user, an administrator and a user of another type, and one account with its
     * customer, card and cross-reference and two transactions, one of them a credit: records
     * the program names (TRANSACT) or sits beside, and must leave as they are.
     */
    @Override
    protected void seed(ScreenData data) {
        records(data);
    }

    /** Adds the records every test of the form starts with. */
    static void records(ScreenData data) {
        usersAndAccount(data);
        data.add(ScreenData.File.TRANSACT, transaction(FIRST_TRANSACTION, "Books and stationery", "45.10", "2024-01-10"));
        data.add(ScreenData.File.TRANSACT, transaction(SECOND_TRANSACTION, "Refund of a ferry ticket", "-99999999.99", "2023-12-31"));
    }

    /** Adds the records every test of the form starts with except the transactions: an empty transaction file. */
    static void usersAndAccount(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "MARGARET", "GOLD", "A"));
        data.add(ScreenData.File.USRSEC, user("USER0001", "LAWRENCE", "THOMAS", "U"));
        data.add(ScreenData.File.USRSEC, user("USER0002", "AJITH", "KUMAR", "U"));
        data.add(ScreenData.File.USRSEC, user("TYPEX001", "XAVIER", "OTHER", "X"));
        data.add(ScreenData.File.ACCTDAT, account());
        data.add(ScreenData.File.CUSTDAT, customer());
        data.add(ScreenData.File.CARDDAT, card());
        data.add(ScreenData.File.CCXREF, crossReference());
    }

    /** Every record of the six record files as they are now, by file and key. */
    static Map<String, Map<String, String>> recordFiles() {
        Map<String, Map<String, String>> files = new LinkedHashMap<>();
        DataDump.of(dataDir()).forEach((name, records) -> {
            for (ScreenData.File file : ScreenData.File.values()) {
                if (file.name().equals(name)) {
                    files.put(name, records);
                }
            }
        });
        return files;
    }

    // ------------------------------------------------------------------ the queue JOBS

    /** The file that stands for the queue JOBS. */
    static Path queueFile() {
        return dataDir().resolve("JOBS.queue");
    }

    /** The word with which records 6, 8 and 14 of the deck name the parts of the job. */
    private static final String JOB_PART = "STEP";

    /**
     * The deck of one report as the queue file holds it: the seventeen records of JOB-DATA-1 in
     * order, records 11, 12 and 15 carrying the two dates, each record without the spaces that
     * fill it to 80 characters and followed by a line feed.
     *
     * @param start the start date as YYYY-MM-DD
     * @param end the end date as YYYY-MM-DD
     */
    static String deck(String start, String end) {
        return "//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,\n"
                + "// NOTIFY=&SYSUID\n"
                + "//*\n"
                + "//JOBLIB JCLLIB ORDER=('AWS.M2.CARDDEMO.PROC')\n"
                + "//*\n"
                + "//" + JOB_PART + "10 EXEC PROC=TRANREPT\n"
                + "//*\n"
                + "//" + JOB_PART + "05R.SYMNAMES DD *\n"
                + "TRAN-CARD-NUM,263,16,ZD\n"
                + "TRAN-PROC-DT,305,10,CH\n"
                + "PARM-START-DATE,C'" + start + "'\n"
                + "PARM-END-DATE,C'" + end + "'\n"
                + "/*\n"
                + "//" + JOB_PART + "10R.DATEPARM DD *\n"
                + start + " " + end + "\n"
                + "/*\n"
                + "/*EOF\n";
    }

    /** The deck a monthly report writes at the moment the tests usually run at, 15 January 2024. */
    static final String MONTHLY_DECK = deck("2024-01-01", "2024-01-31");

    /** The deck a yearly report writes at the moment the tests usually run at. */
    static final String YEARLY_DECK = deck("2024-01-01", "2024-12-31");

    /** What the queue file holds now; nothing when there is no file. */
    static String queue() {
        try {
            return Files.isRegularFile(queueFile())
                    ? new String(Files.readAllBytes(queueFile()), StandardCharsets.ISO_8859_1) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Asserts that the queue holds exactly these decks, one behind the other, and nothing else. */
    static void assertQueueHolds(String... decks) {
        assertEquals(String.join("", decks), queue(), "the queue JOBS");
    }

    /** Asserts that nothing was written to the queue. */
    static void assertQueueHoldsNothing() {
        assertEquals("", queue(), "the queue JOBS");
    }

    /**
     * Puts something that is no file where the queue file should be, so that no record can be
     * written to the queue: a WRITEQ TD then answers with a condition other than NORMAL.
     */
    static void makeQueueUnwritable() {
        try {
            Files.deleteIfExists(queueFile());
            Files.createDirectory(queueFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Takes away what {@link #makeQueueUnwritable} put there: the queue can be written again and holds nothing. */
    static void makeQueueWritable() {
        try {
            Files.deleteIfExists(queueFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Puts content into the queue before the form writes to it, as an earlier submission left it. */
    static void queueAlreadyHolds(String content) {
        try {
            Files.write(queueFile(), content.getBytes(StandardCharsets.ISO_8859_1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ------------------------------------------------------------------ a queue that fills up

    /** The first records of a deck as the queue file holds them. */
    static String firstRecords(String deck, int records) {
        return String.join("", deck.lines().limit(records).map(record -> record + "\n").toList());
    }

    /**
     * The largest size a file can have in a directory: a file of that size takes nothing more,
     * so a record written behind it is refused.
     */
    static long largestFileSizeIn(Path directory) {
        Path scratch = directory.resolve(".largest-file");
        try (RandomAccessFile file = new RandomAccessFile(scratch.toFile(), "rw")) {
            if (canHaveSize(file, Long.MAX_VALUE)) {
                return Long.MAX_VALUE;
            }
            long fits = 0;
            long tooLarge = Long.MAX_VALUE;
            while (tooLarge - fits > 1) {
                long middle = fits + (tooLarge - fits) / 2;
                if (canHaveSize(file, middle)) {
                    fits = middle;
                } else {
                    tooLarge = middle;
                }
            }
            return fits;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            try {
                Files.deleteIfExists(scratch);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private static boolean canHaveSize(RandomAccessFile file, long size) {
        try {
            file.setLength(size);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Makes a queue file one that takes exactly these records and then is full: a file with
     * nothing stored in it, so many bytes short of the largest size a file can have there.
     * Records written to the queue are appended; the one that follows these finds no room.
     */
    static void leaveRoomFor(Path queueFile, String records) {
        try {
            Files.deleteIfExists(queueFile);
            long largest = largestFileSizeIn(queueFile.getParent());
            try (RandomAccessFile file = new RandomAccessFile(queueFile.toFile(), "rw")) {
                file.setLength(largest - records.getBytes(StandardCharsets.ISO_8859_1).length);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** True when a queue file has reached the largest size a file can have where it is. */
    static boolean isFull(Path queueFile) {
        try {
            return Files.size(queueFile) == largestFileSizeIn(queueFile.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Takes away a queue file that {@link #leaveRoomFor} made, whatever was written to it since:
     * a file of that size must not stay behind a test. Any other queue file is left as it is.
     */
    static void removeIfFull(Path queueFile) {
        try {
            if (Files.isRegularFile(queueFile) && Files.size(queueFile) > LARGER_THAN_ANY_QUEUE_OF_A_TEST) {
                Files.delete(queueFile);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final long LARGER_THAN_ANY_QUEUE_OF_A_TEST = 1L << 30;

    /** The last characters of a queue file, where the records written to it stand. */
    static String endOf(Path queueFile, int characters) {
        try (RandomAccessFile file = new RandomAccessFile(queueFile.toFile(), "r")) {
            byte[] end = new byte[characters];
            file.seek(file.length() - characters);
            file.readFully(end);
            return new String(end, StandardCharsets.ISO_8859_1);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Asserts that a queue file that had room for some records now holds exactly them and is
     * full: every one of them was written, in order, and nothing of the record after them.
     */
    static void assertFilledWith(Path queueFile, String records) {
        assertTrue(isFull(queueFile), "the queue is not full: a record that had room was not written");
        assertEquals(records, endOf(queueFile, records.length()), "the records the queue took before it was full");
    }

    // ------------------------------------------------------------------ the way to the form

    /** Signs on at the sign-on screen with the password every user of the fixture has. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Types an option number on the menu and presses Enter. */
    static void choose(ScreenTestContext screen, String option) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
    }

    /** Signs USER0001 on and takes option 9 of the main menu: the form as it arrives. */
    static void openForm(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertFreshMenu(screen);
        choose(screen, "09");
        assertFreshForm(screen);
    }

    // ------------------------------------------------------------------ what is typed

    /**
     * What the ten fields of the form hold, each from its first position.
     *
     * @param monthly MONTHLY
     * @param yearly YEARLY
     * @param custom CUSTOM
     * @param startMonth SDTMM
     * @param startDay SDTDD
     * @param startYear SDTYYYY
     * @param endMonth EDTMM
     * @param endDay EDTDD
     * @param endYear EDTYYYY
     * @param confirm CONFIRM
     */
    record Form(String monthly, String yearly, String custom, String startMonth, String startDay, String startYear,
            String endMonth, String endDay, String endYear, String confirm) {

        Form monthly(String character) {
            return new Form(character, yearly, custom, startMonth, startDay, startYear, endMonth, endDay, endYear, confirm);
        }

        Form yearly(String character) {
            return new Form(monthly, character, custom, startMonth, startDay, startYear, endMonth, endDay, endYear, confirm);
        }

        Form custom(String character) {
            return new Form(monthly, yearly, character, startMonth, startDay, startYear, endMonth, endDay, endYear, confirm);
        }

        Form start(String month, String day, String year) {
            return new Form(monthly, yearly, custom, month, day, year, endMonth, endDay, endYear, confirm);
        }

        Form end(String month, String day, String year) {
            return new Form(monthly, yearly, custom, startMonth, startDay, startYear, month, day, year, confirm);
        }

        Form confirm(String character) {
            return new Form(monthly, yearly, custom, startMonth, startDay, startYear, endMonth, endDay, endYear, character);
        }

        /** The value of a field by its name in the map. */
        String of(String field) {
            return switch (field) {
                case "MONTHLY" -> monthly;
                case "YEARLY" -> yearly;
                case "CUSTOM" -> custom;
                case "SDTMM" -> startMonth;
                case "SDTDD" -> startDay;
                case "SDTYYYY" -> startYear;
                case "EDTMM" -> endMonth;
                case "EDTDD" -> endDay;
                case "EDTYYYY" -> endYear;
                case "CONFIRM" -> confirm;
                default -> throw new IllegalArgumentException(field + " is no field that can be typed into");
            };
        }

        /** The same form with one field changed, by its name in the map. */
        Form with(String field, String value) {
            return switch (field) {
                case "MONTHLY" -> monthly(value);
                case "YEARLY" -> yearly(value);
                case "CUSTOM" -> custom(value);
                case "SDTMM" -> start(value, startDay, startYear);
                case "SDTDD" -> start(startMonth, value, startYear);
                case "SDTYYYY" -> start(startMonth, startDay, value);
                case "EDTMM" -> end(value, endDay, endYear);
                case "EDTDD" -> end(endMonth, value, endYear);
                case "EDTYYYY" -> end(endMonth, endDay, value);
                case "CONFIRM" -> confirm(value);
                default -> throw new IllegalArgumentException(field + " is no field that can be typed into");
            };
        }
    }

    /** The form with nothing in its ten fields. */
    static final Form BLANK = new Form("", "", "", "", "", "", "", "", "", "");

    /** A custom report from 1 January 2024 to 31 January 2024, not yet confirmed. */
    static final Form CUSTOM_JANUARY = BLANK.custom("X").start("01", "01", "2024").end("01", "31", "2024");

    /** Types every field of a form that is not empty; the fields that are empty are left as the screen has them. */
    static void type(ScreenTestContext screen, Form form) {
        for (String field : INPUT_FIELDS) {
            if (!form.of(field).isEmpty()) {
                screen.fillIn(field, form.of(field));
            }
        }
    }

    /**
     * Makes the ten fields of the screen hold a form, whatever they held: a field of the form
     * that is not empty is typed over, a field that is empty is blanked.
     */
    static void set(ScreenTestContext screen, Form form) {
        for (String field : INPUT_FIELDS) {
            if (form.of(field).isEmpty()) {
                screen.clearField(field);
            } else {
                screen.fillIn(field, form.of(field));
            }
        }
    }

    /** Makes the ten fields hold a form, whatever they held, and presses Enter. */
    static void enterAnew(ScreenTestContext screen, Form form) {
        set(screen, form);
        screen.pressEnter();
    }

    /** Types the fields of a form that are not empty and presses Enter. */
    static void enter(ScreenTestContext screen, Form form) {
        type(screen, form);
        screen.pressEnter();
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
     * An answer of the form as every send of it looks: CR00 and CORPT00C in the header, the two
     * titles, date and time, what the ten fields hold, the whole message line, the ten fields
     * that can be typed into and the seven that cannot.
     *
     * @param message the whole text of ERRMSG, empty for none
     */
    static void assertForm(ScreenTestContext screen, Form form, String message) {
        assertFormAt(screen, "01/15/24", "08:30:00", form, message);
    }

    /**
     * The form sent at another moment than the usual one: as {@link #assertForm}, with the date
     * and the time of day the header shows.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     */
    static void assertFormAt(ScreenTestContext screen, String date, String time, Form form, String message) {
        screen.assertScreenId("CORPT00C");
        shows(screen, "TRNNAME", "CR00");
        shows(screen, "PGMNAME", "CORPT00C");
        shows(screen, "TITLE01", "AWS Mainframe Modernization");
        shows(screen, "TITLE02", "CardDemo");
        shows(screen, "CURDATE", date);
        shows(screen, "CURTIME", time);
        for (String field : INPUT_FIELDS) {
            holds(screen, field, form.of(field));
        }
        shows(screen, "ERRMSG", message);
        if (message.isEmpty()) {
            screen.assertNoMessage();
        } else {
            screen.assertMessage(message);
        }
        for (String field : INPUT_FIELDS) {
            screen.assertEditable(field);
        }
        for (String field : PROTECTED_FIELDS) {
            screen.assertNotEditable(field);
        }
    }

    /** The form as an arrival from the menu shows it: nothing in the ten fields and no message. */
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

    /** The main menu (COMEN01C, CM00) as an arrival shows it: its option lines, nothing in OPTION and no message. */
    static void assertFreshMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        shows(screen, "TRNNAME", "CM00");
        shows(screen, "PGMNAME", "COMEN01C");
        shows(screen, "OPTN001", "01. Account View");
        shows(screen, "OPTN009", "09. Transaction Reports");
        shows(screen, "OPTN011", "11. Pending Authorization View");
        shows(screen, "OPTION", "");
        shows(screen, "ERRMSG", "");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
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
     * shows no map, so nothing of the sign-on screen, of the main menu or of the form is there.
     */
    static void assertOnlyTheSignOffText(ScreenTestContext screen) {
        List<String> lines = linesOf(screen);
        assertTrue(lines.contains(SIGN_OFF_TEXT), "the sign-off text is not shown as a line of its own: " + lines);
        for (String text : List.of("COSGN00C", "User ID", "COMEN01C", "Main Menu", "CORPT00C", "Transaction Reports",
                "Monthly")) {
            assertNotOnScreen(screen, text);
        }
    }

    /**
     * Asserts that the texts of the map are on the screen, the date pattern behind each of the
     * two dates.
     */
    static void assertLiterals(ScreenTestContext screen) {
        String all = String.join(" ", linesOf(screen)).replaceAll("\\s+", " ");
        for (String text : LITERALS) {
            assertTrue(all.contains(text.replaceAll("\\s+", " ")), "'" + text + "' is not on the screen: " + all);
        }
        assertFalse(all.indexOf("(MM/DD/YYYY)") == all.lastIndexOf("(MM/DD/YYYY)"),
                "'(MM/DD/YYYY)' is on the screen once only: " + all);
    }

    /** Asserts that no record of the six record files differs from what they held at that earlier moment. */
    static void assertRecordFilesAre(Map<String, Map<String, String>> before) {
        assertEquals(before, recordFiles(), "the record files");
    }
}
