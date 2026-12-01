package carddemo.screens.cocrdupc;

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
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What the tests of Credit Card Update (COCRDUPC, map CCRDUPA, transaction CCUP) share: the
 * cards on file, the texts the program sends, the ways to the screen, and what one send of the
 * screen looks like as a whole.
 *
 * <p>The program builds the whole map anew on every send (3100-SCREEN-INIT starts from
 * LOW-VALUES and the map is sent with ERASE) and sets the protection of its six typed fields
 * each time from the state of the conversation (3300-SETUP-SCREEN-ATTRS). {@link Page#on}
 * therefore asserts every field each time: the header, the two numbers, the four fields of the
 * card, the information line, the message line, both key lines, and which fields can be typed
 * into in that state.
 *
 * <p>Two fields of the map are dark: the day of the expiry date (EXPDAY) in every state, and the
 * second key line (FKEYSC) except while a validated change waits for F5. A terminal shows a dark
 * field as blanks, and that is what {@link Page#on} asserts of the original. That the page of
 * the Java hides the same fields at the same moments is held by the comparison of what the two
 * runs show after every key, and for the page itself by CocrdupcWebTest.
 *
 * <p>A field that can be typed into is read with the blanks in front of its value on the
 * original and without them on the Java's page, so a value expected with a blank in front is
 * expected so on the terminal only; the comparison of the two runs keeps such blanks.
 */
abstract class CocrdupcConversation extends DualLegTest {

    // ------------------------------------------------------------------ the texts of the program

    /** INFOMSG while no card is fetched (PROMPT-FOR-SEARCH-KEYS). */
    static final String INFO_PROMPT = "Please enter Account and Card Number";

    /** INFOMSG while the fetched card is shown for editing (FOUND-CARDS-FOR-ACCOUNT). */
    static final String INFO_SHOWN = "Details of selected card shown above";

    /** INFOMSG after an edit refused a change (PROMPT-FOR-CHANGES). */
    static final String INFO_REFUSED = "Update card details presented above.";

    /** INFOMSG when every edit passed (PROMPT-FOR-CONFIRMATION); no blank behind the period. */
    static final String INFO_VALIDATED = "Changes validated.Press F5 to save";

    /** INFOMSG after the record was rewritten (CONFIRM-UPDATE-SUCCESS). */
    static final String INFO_SAVED = "Changes committed to database";

    /** INFOMSG after a save that failed (INFORM-FAILURE). */
    static final String INFO_FAILED = "Changes unsuccessful. Please try again";

    static final String NO_MESSAGE = "";
    static final String NO_INPUT = "No input received";
    static final String NO_ACCOUNT = "Account number not provided";
    static final String NO_CARD = "Card number not provided";
    static final String ACCOUNT_REFUSED = "ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER";
    static final String CARD_REFUSED = "CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER";
    static final String NOT_FOUND = "Did not find cards for this search condition";
    static final String NO_CHANGE = "No change detected with respect to values fetched.";
    static final String NO_NAME = "Card name not provided";
    static final String NAME_REFUSED = "Card name can only contain alphabets and spaces";
    static final String STATUS_REFUSED = "Card Active Status must be Y or N";
    static final String MONTH_REFUSED = "Card expiry month must be between 1 and 12";
    static final String YEAR_REFUSED = "Invalid card expiry year";
    static final String NOT_LOCKED = "Could not lock record for update";
    static final String CHANGED_BY_SOMEONE = "Record changed by some one else. Please review";
    static final String UPDATE_FAILED = "Update of record failed";

    /** The key line of the map that every send shows. */
    static final String KEY_LINE = "ENTER=Process F3=Exit";

    /** The second key line of the map, dark except while a validated change waits for F5. */
    static final String SAVE_KEY_LINE = "F5=Save F12=Cancel";

    /** What the program puts into a field of which it received nothing. */
    static final String STAR = "*";

    static final List<String> NUMBER_FIELDS = List.of("ACCTSID", "CARDSID");

    static final List<String> DETAIL_FIELDS = List.of("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR");

    /**
     * The fields no state of the conversation opens: the header, the dark day, the message line
     * and the first key line. The information line is not among them: the program sends it with
     * the attribute DFHBMBRY on every send (3300-SETUP-SCREEN-ATTRS), which is bright and carries
     * no protection, and the second key line likewise on the one page that shows it.
     */
    static final List<String> NEVER_TYPED = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "EXPDAY", "ERRMSG", "FKEYS");

    // ------------------------------------------------------------------ the records on file

    /**
     * One card of the card file (CARD-RECORD of CVACT02Y).
     *
     * @param expiry the ten characters of CARD-EXPIRAION-DATE as stored
     */
    record Card(String number, String account, String cvv, String name, String expiry, String status) {

        /** The record as the card file holds it; the 59 bytes behind the status are spaces. */
        byte[] record() {
            CardRecord record = new CardRecord();
            record.setNumber(number);
            record.setAccountId(account);
            record.setCvvCode(cvv);
            record.setEmbossedName(name);
            record.setExpirationDate(new StoredDate(expiry));
            record.setActiveStatus(status);
            return record.encode();
        }

        /** The record with a text of its own in the 59 bytes behind the status. */
        byte[] recordWithUnusedBytes(String text) {
            byte[] bytes = record();
            byte[] behind = String.format("%-59s", text).getBytes(StandardCharsets.ISO_8859_1);
            System.arraycopy(behind, 0, bytes, 91, 59);
            return CardRecord.decode(bytes).encode();
        }

        /** What CRDNAME shows of the card: the name with a to z in upper case (9000-READ-DATA). */
        String shownName() {
            return name.toUpperCase(Locale.ROOT);
        }

        /** What EXPYEAR shows of the card: characters 1 to 4 of the stored date. */
        String year() {
            return expiry.length() < 4 ? "" : expiry.substring(0, 4).strip();
        }

        /** What EXPMON shows of the card: characters 6 and 7 of the stored date. */
        String month() {
            return expiry.length() < 7 ? "" : expiry.substring(5, 7).strip();
        }

        Card withAccount(String other) {
            return new Card(number, other, cvv, name, expiry, status);
        }

        Card withCvv(String other) {
            return new Card(number, account, other, name, expiry, status);
        }

        Card withName(String other) {
            return new Card(number, account, cvv, other, expiry, status);
        }

        Card withExpiry(String other) {
            return new Card(number, account, cvv, name, other, status);
        }

        Card withStatus(String other) {
            return new Card(number, account, cvv, name, expiry, other);
        }
    }

    private static Card card(String number, String account, String cvv, String name, String expiry) {
        return new Card(number, account, cvv, name, expiry, "Y");
    }

    /**
     * Fifty cards of fifty accounts in the order of their numbers, which is the order of the
     * card file and of the card list: seven to a page.
     */
    static final List<Card> CARDS = List.of(
            card("0500024453765740", "00000000050", "747", "Aniya Von", "2023-03-09"),
            card("0683586198171516", "00000000027", "567", "Ward Jones", "2025-07-13"),
            card("0923877193247330", "00000000002", "028", "Enrico Rosenbaum", "2024-08-11"),
            card("0927987108636232", "00000000020", "003", "Carter Veum", "2024-03-13"),
            card("0982496213629795", "00000000012", "075", "Maci Robel", "2023-07-07"),
            card("1014086565224350", "00000000044", "640", "Irving Emard", "2024-01-17"),
            card("1142167692878931", "00000000037", "625", "Shany Walker", "2023-10-24"),
            card("1561409106491600", "00000000035", "031", "Angelica Dach", "2025-09-23"),
            card("2745303720002090", "00000000039", "033", "Aliyah Berge", "2025-09-08"),
            card("2760836797107565", "00000000024", "859", "Stefanie Dickinson", "2025-02-11"),
            card("2871968252812490", "00000000006", "775", "Ignacio Douglas", "2025-10-08"),
            card("2940139362300449", "00000000022", "876", "Allene Brown", "2025-12-28"),
            card("2988091353094312", "00000000004", "795", "Delbert Parisian", "2023-12-16"),
            card("3260763612337560", "00000000010", "342", "Maybell Mann", "2023-01-27"),
            card("3766281984155154", "00000000041", "622", "Lucinda Dach", "2023-04-24"),
            card("3940246016141489", "00000000019", "375", "Hadley Hamill", "2025-07-23"),
            card("3999169246375885", "00000000003", "317", "Larry Homenick", "2024-01-10"),
            card("4011500891777367", "00000000013", "390", "Mariane Fadel", "2024-08-04"),
            card("4385271476627819", "00000000034", "709", "Faustino Schmidt", "2025-10-06"),
            card("4534784102713951", "00000000036", "644", "Toney Gerhold", "2024-12-23"),
            card("4859452612877065", "00000000007", "321", "Cooper Mayert", "2024-12-13"),
            card("5407099850479866", "00000000021", "524", "Jerrold Maggio", "2023-01-06"),
            card("5656830544981216", "00000000046", "196", "Cindy Cremin", "2025-06-20"),
            card("5671184478505844", "00000000018", "137", "Emile White", "2023-09-10"),
            card("5787351228879339", "00000000047", "067", "Rigoberto Hoeger", "2025-08-23"),
            card("5975117516616077", "00000000042", "426", "Heather Nienow", "2025-09-19"),
            card("6009619150674526", "00000000005", "021", "Treva Schowalter", "2025-03-09"),
            card("6349250331648509", "00000000015", "735", "Aubree Hermann", "2025-06-09"),
            card("6503535181795992", "00000000048", "413", "Lyric Pacocha", "2025-02-06"),
            card("6509230362553816", "00000000030", "236", "Layla Ullrich", "2024-06-27"),
            card("6723000463207764", "00000000028", "486", "Hester Hane", "2024-05-09"),
            card("6727055190616014", "00000000016", "641", "Carroll Bergstrom", "2024-01-25"),
            card("6832676047698087", "00000000033", "983", "Bernice Herman", "2025-10-07"),
            card("7026637615032277", "00000000031", "920", "Lucious O'Connell", "2025-06-08"),
            card("7058267261837752", "00000000043", "401", "Britney Waters", "2025-08-29"),
            card("7094142751055551", "00000000032", "659", "Stephany Fisher", "2025-05-19"),
            card("7251508149188883", "00000000029", "717", "Rickie Daugherty", "2024-06-04"),
            card("7379335634661142", "00000000045", "134", "Dixie Beier", "2025-07-09"),
            card("7427684863423209", "00000000011", "892", "Hayden Pfannerstill", "2025-03-12"),
            card("7443870988897530", "00000000038", "708", "Angela Ankunding", "2023-07-23"),
            card("8040580410348680", "00000000026", "971", "Marjory Stracke", "2024-12-19"),
            card("8112545834239735", "00000000023", "440", "Johnson Ruecker", "2025-03-18"),
            card("8262593602473076", "00000000049", "457", "Immanuel Bednar", "2023-09-17"),
            card("8517866958206008", "00000000014", "955", "Chelsea Marks", "2025-12-11"),
            card("8931369351894783", "00000000008", "230", "Kelsie Dicki", "2024-05-20"),
            card("9056297931664011", "00000000025", "931", "Elliott Howell", "2025-07-10"),
            card("9349107475869214", "00000000017", "218", "Sigrid Mann", "2025-03-01"),
            card("9501733721429893", "00000000009", "725", "Melvin Ondricka", "2024-12-27"),
            card("9680294154603697", "00000000001", "045", "Immanuel Kessler", "2025-05-20"),
            card("9805583408996588", "00000000040", "908", "Davon Emmerich", "2023-10-27"));

    /** The card of account 1: 9680294154603697, CVV 045, 'Immanuel Kessler', expiring 2025-05-20. */
    static final Card CARD_A = CARDS.get(48);

    /** The card of account 2, whose number begins with a zero: 0923877193247330, CVV 028, 'Enrico Rosenbaum', 2024-08-11. */
    static final Card CARD_B = CARDS.get(2);

    /** The one card whose name holds a character that is no letter: 7026637615032277, 'Lucious O'Connell'. */
    static final Card CARD_O = CARDS.get(33);

    /** A card that expires on the 29th of a month: 7058267261837752, 'Britney Waters', 2025-08-29. */
    static final Card CARD_29TH = CARDS.get(34);

    /** The first card of the file and row 1 of the first page of the card list: account 50, 'Aniya Von', 2023-03-09. */
    static final Card ROW_1 = CARDS.get(0);

    /** Row 2 of the first page of the card list: 0683586198171516 of account 27, 'Ward Jones', 2025-07-13. */
    static final Card ROW_2 = CARDS.get(1);

    /** A card whose name on file is fifty spaces. */
    static final Card CARD_NO_NAME = new Card("4000000000000070", "00000000070", "123", "", "2026-04-15", "Y");

    /** A card whose active status on file is a space. */
    static final Card CARD_NO_STATUS =
            new Card("4000000000000071", "00000000071", "456", "NO STATUS", "2026-04-15", " ");

    /** A card that is not active, with a name in lower case that holds marks and a digit, and a date written with slashes. */
    static final Card CARD_ODD =
            new Card("4000000000000072", "00000000072", "001", "mary o'neil jr 2", "2031/12/05", "N");

    /** A card whose expiry date on file is ten spaces. */
    static final Card CARD_NO_DATE = new Card("4000000000000073", "00000000073", "789", "NO DATE", "", "Y");

    /** A card that is not active: 4000000000000074 of account 74, 'Inactive Holder', 2030-12-31. */
    static final Card CARD_INACTIVE =
            new Card("4000000000000074", "00000000074", "007", "Inactive Holder", "2030-12-31", "N");

    static final List<Card> ODD_CARDS = List.of(CARD_NO_NAME, CARD_NO_STATUS, CARD_ODD, CARD_NO_DATE, CARD_INACTIVE);

    /** A card number of sixteen digits that no card has. */
    static final String NO_SUCH_CARD = "1111111111111111";

    /** An account number of eleven digits that no card belongs to. */
    static final String NO_SUCH_ACCOUNT = "00000000099";

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("TEST");
        record.setLastName("USER");
        record.setPassword("PASSWORD");
        record.setType(type);
        return record.encode();
    }

    /**
     * A regular user and an administrator; account 1 with its customer and its cross-reference;
     * the fifty cards and five cards with odd content.
     */
    @Override
    protected void seed(ScreenData data) {
        users(data);
        accountOne(data);
        cardsOnFile(data, CARDS);
        cardsOnFile(data, ODD_CARDS);
    }

    static void users(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("USER0001", "U"));
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "A"));
    }

    static void cardsOnFile(ScreenData data, List<Card> cards) {
        for (Card card : cards) {
            data.add(ScreenData.File.CARDDAT, card.record());
        }
    }

    /**
     * Account 1 with its customer and its cross-reference to card A: what Account View needs to
     * show the account, and records of three other files that no save of a card may touch.
     */
    static void accountOne(ScreenData data) {
        AccountRecord account = new AccountRecord();
        account.setId("00000000001");
        account.setActiveStatus("Y");
        account.setCurrentBalance(new BigDecimal("-194.00"));
        account.setCreditLimit(new BigDecimal("2020.00"));
        account.setCashCreditLimit(new BigDecimal("1020.00"));
        account.setOpenDate(new StoredDate("2014-11-20"));
        account.setExpirationDate(new StoredDate("2025-05-20"));
        account.setReissueDate(new StoredDate("2025-05-20"));
        account.setCurrentCycleCredit(new BigDecimal("0.00"));
        account.setCurrentCycleDebit(new BigDecimal("0.00"));
        account.setAddressZip("A000000000");
        data.add(ScreenData.File.ACCTDAT, account.encode());

        CustomerRecord customer = new CustomerRecord();
        customer.setId("000000001");
        customer.setFirstName("Immanuel");
        customer.setMiddleName("Madeline");
        customer.setLastName("Kessler");
        customer.setAddressLine1("618 Deshaun Route");
        customer.setAddressLine2("Apt. 802");
        customer.setAddressLine3("Altenwerthshire");
        customer.setAddressStateCode("NC");
        customer.setAddressCountryCode("USA");
        customer.setAddressZip("12546");
        customer.setPhoneNumber1("(908)119-8310");
        customer.setPhoneNumber2("(373)693-8684");
        customer.setSsn("020973888");
        customer.setGovernmentIssuedId("00000000000049368437");
        customer.setDateOfBirth(new StoredDate("1961-06-08"));
        customer.setEftAccountId("0053581756");
        customer.setPrimaryCardHolderIndicator("Y");
        customer.setFicoCreditScore("274");
        data.add(ScreenData.File.CUSTDAT, customer.encode());

        CardCrossReferenceRecord crossReference = new CardCrossReferenceRecord();
        crossReference.setCardNumber(CARD_A.number());
        crossReference.setCustomerId("000000001");
        crossReference.setAccountId("00000000001");
        data.add(ScreenData.File.CCXREF, crossReference.encode());
    }

    // ------------------------------------------------------------------ the card file as it is now

    private static Path cardFile() {
        return ScreenData.File.CARDDAT.in(dataDir());
    }

    private static byte[] key(String number) {
        return number.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Every record of every data file as it is now. */
    static Map<String, Map<String, String>> everyRecord() {
        return DataDump.of(dataDir());
    }

    /** The record of a card as the card file holds it now, or null when the file has none under that number. */
    static byte[] recordOnFile(String number) {
        String record = everyRecord().get("CARDDAT").get(HexFormat.of().formatHex(key(number)));
        return record == null ? null : HexFormat.of().parseHex(record);
    }

    /** Asserts that a card is on file exactly as given, all 150 bytes, the 59 unused ones being spaces. */
    static void assertOnFile(Card card) {
        byte[] record = recordOnFile(card.number());
        assertNotNull(record, "no record of card " + card.number() + " in the card file");
        assertEquals(HexFormat.of().formatHex(card.record()), HexFormat.of().formatHex(record),
                "the record of card " + card.number());
    }

    /** Asserts that the card file holds no record under that number. */
    static void assertNotOnFile(String number) {
        assertNull(recordOnFile(number), "the card file holds a record of card " + number);
    }

    /**
     * Asserts the 91 bytes of a card's record that 9200-WRITE-PROCESSING fills, each field as
     * the characters stored: the card number (16), the account number (11), the CVV (3), the name
     * (50, with the spaces behind it), the expiry date (10) and the status (1).
     *
     * <p>The CVV is not a parameter: every save moves three spaces through a numeric field into
     * it (1464-1465), which CICS on a mainframe stores as two spaces and a zero, and so does the
     * Java. See docs/programs/COCRDUPC/README.md.
     *
     * <p>The 59 bytes behind the status are a FILLER the program never moves anything to; what a
     * save leaves there is not defined by the source and is not asserted.
     */
    static void assertSaved(ScreenTestContext screen, String number, String account, String name, String expiry,
            String status) {
        byte[] record = recordOnFile(number);
        assertNotNull(record, "no record of card " + number + " in the card file");
        assertEquals(150, record.length, "length of the record of card " + number);
        String text = new String(record, StandardCharsets.ISO_8859_1);
        assertEquals(number, text.substring(0, 16), "card number on file");
        assertEquals(account, text.substring(16, 27), "account number on file");
        assertEquals(onATerminal(screen) ? "   " : "  0", text.substring(27, 30), "CVV on file");
        assertEquals(String.format("%-50s", name), text.substring(30, 80), "name on file");
        assertEquals(expiry, text.substring(80, 90), "expiry date on file");
        assertEquals(status, text.substring(90, 91), "status on file");
    }

    /** Asserts that every card of the fixture but those named is on file as the fixture wrote it, and no other card. */
    static void assertOtherCardsUnchanged(Card... saved) {
        List<String> savedNumbers = Arrays.stream(saved).map(Card::number).toList();
        int expected = 0;
        for (List<Card> cards : List.of(CARDS, ODD_CARDS)) {
            for (Card card : cards) {
                expected++;
                if (!savedNumbers.contains(card.number())) {
                    assertOnFile(card);
                }
            }
        }
        assertEquals(expected, everyRecord().get("CARDDAT").size(), "cards on file");
    }

    /**
     * Asserts that a card of the fixture is gone from the card file and that every other card
     * is on file as the fixture wrote it, and no other card.
     */
    static void assertOnlyThisCardIsGone(Card gone) {
        assertNotOnFile(gone.number());
        int expected = 0;
        for (List<Card> cards : List.of(CARDS, ODD_CARDS)) {
            for (Card card : cards) {
                if (!card.number().equals(gone.number())) {
                    expected++;
                    assertOnFile(card);
                }
            }
        }
        assertEquals(expected, everyRecord().get("CARDDAT").size(), "cards on file");
    }

    /** Asserts that no record of any data file differs from what the fixture of the class wrote. */
    static void assertNothingWritten(Map<String, Map<String, String>> asSeeded) {
        assertEquals(asSeeded, everyRecord(), "records on file");
    }

    /** Rewrites a card of the card file from under the running application, as another user's save would. */
    static void rewriteCard(Card card) throws Exception {
        rewriteRecord(card.number(), card.record());
    }

    /** Rewrites the record of a card with these 150 bytes from under the running application. */
    static void rewriteRecord(String number, byte[] record) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(key(number));
            cards.rewrite(record);
        }
    }

    /** Deletes a card from the card file from under the running application. */
    static void deleteCard(String number) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(key(number));
            cards.delete(key(number));
        }
    }

    /** Adds a card to the card file from under the running application. */
    static void addCard(Card card) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            cards.write(card.record());
        }
    }

    /**
     * Takes the card file away from under the running application: its records and the table
     * that holds them are removed, so that a read finds nothing to open.
     */
    static void takeAwayTheCardFile() throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(cardFile().toString())) {
            if (admin.clusterExists("CARDDAT")) {
                admin.deleteCluster("CARDDAT");
            }
        }
    }

    /** Puts the card file back where {@link #takeAwayTheCardFile} took it, holding the given cards. */
    static void putBackTheCardFile(List<Card> cards) throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(cardFile().toString())) {
            if (!admin.clusterExists("CARDDAT")) {
                admin.defineCluster(VsamClusterDefinition.builder("CARDDAT").primaryKey("pk", 0, 16).build());
            }
        }
        try (VsamSqliteFile file = new VsamSqliteFile(cardFile().toString())) {
            file.openIO("CARDDAT");
            for (Card card : cards) {
                file.write(card.record());
            }
        }
    }

    /**
     * Lets nobody write to the card file from now on: the file and its directory become
     * read-only, so a record can still be read, for update too, and a rewrite is refused.
     * {@link #letTheCardFileBeWrittenAgain} must follow before the test ends.
     */
    static void letNobodyWriteTheCardFile() {
        assertTrue(cardFile().toFile().setReadOnly(), "the card file could not be made read-only");
        assertTrue(dataDir().toFile().setReadOnly(), "the directory of the data files could not be made read-only");
    }

    /** Undoes {@link #letNobodyWriteTheCardFile}. */
    static void letTheCardFileBeWrittenAgain() {
        assertTrue(dataDir().toFile().setWritable(true), "the directory of the data files stayed read-only");
        assertTrue(cardFile().toFile().setWritable(true), "the card file stayed read-only");
    }

    // ------------------------------------------------------------------ the ways to the screen

    /** Signs on at the sign-on screen; every user of the fixture has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Takes an option of the main menu. */
    static void choose(ScreenTestContext screen, String option) {
        screen.fillIn("OPTION", option);
        screen.pressEnter();
    }

    /** Signs on as the regular user and takes option 05 of the main menu: the screen as COMEN01C enters it. */
    static void openCardUpdate(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        choose(screen, "05");
    }

    /** Signs on as the regular user and takes option 03 of the main menu: the first page of the card list. */
    static void openCardList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        choose(screen, "03");
        assertFirstPageOfTheCardList(screen);
    }

    /** Types U into the selection field of a row of the card list, 1 to 7. */
    static void markForUpdate(ScreenTestContext screen, int row) {
        screen.fillIn("CRDSEL" + row, "U");
    }

    /** Types U into the selection field of a row of the card list and presses Enter. */
    static void selectForUpdate(ScreenTestContext screen, int row) {
        markForUpdate(screen, row);
        screen.pressEnter();
    }

    /** {@link #openCardList}, then U on a row and Enter: the screen as COCRDLIC enters it. */
    static void openFromTheList(ScreenTestContext screen, int row) {
        openCardList(screen);
        selectForUpdate(screen, row);
    }

    /** Types an account number and a card number over whatever the two fields hold. */
    static void typeNumbers(ScreenTestContext screen, String account, String card) {
        screen.fillIn("ACCTSID", account);
        screen.fillIn("CARDSID", card);
    }

    /** Types an account number and a card number and presses Enter. */
    static void lookUp(ScreenTestContext screen, String account, String card) {
        typeNumbers(screen, account, card);
        screen.pressEnter();
    }

    /** Types the account and card number of a card and presses Enter. */
    static void lookUp(ScreenTestContext screen, Card card) {
        lookUp(screen, card.account(), card.number());
    }

    /** {@link #openCardUpdate}, then the numbers of a card and Enter: the card shown for editing. */
    static void openCard(ScreenTestContext screen, Card card) {
        openCardUpdate(screen);
        prompt().on(screen);
        lookUp(screen, card);
        showing(card).on(screen);
    }

    // ------------------------------------------------------------------ what a screen shows

    /** What a field that cannot be typed into shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /** What a field that can be typed into shows: blanks in front count, blanks behind do not. */
    static String typed(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').stripTrailing();
    }

    /** Whether the screen under test is the original's terminal and not the Java's page. */
    static boolean onATerminal(ScreenTestContext screen) {
        return screen.getTarget() == Target.LEGACY;
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("05. Credit Card Update", shown(screen, "OPTN005"), "OPTN005");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /**
     * The card list (COCRDLIC, CCLI) as it starts afresh: page 1, the first seven cards of the
     * file, both filters empty, no selection and no message.
     */
    static void assertFirstPageOfTheCardList(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen, CARDS.subList(0, 7), NO_MESSAGE);
    }

    /** The card list on page 1 with the given cards in its rows, both filters empty, no selection, and that message. */
    static void assertFirstPageOfTheCardList(ScreenTestContext screen, List<Card> rows, String message) {
        screen.assertScreenId("COCRDLIC");
        assertEquals("CCLI", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COCRDLIC", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("1", shown(screen, "PAGENO"), "PAGENO");
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals("", typed(screen, "CARDSID"), "CARDSID");
        for (int row = 1; row <= 7; row++) {
            Card card = row <= rows.size() ? rows.get(row - 1) : null;
            assertEquals(card == null ? "" : card.account(), shown(screen, "ACCTNO" + row), "ACCTNO" + row);
            assertEquals(card == null ? "" : card.number(), shown(screen, "CRDNUM" + row), "CRDNUM" + row);
            assertEquals(card == null ? "" : card.status().strip(), shown(screen, "CRDSTS" + row), "CRDSTS" + row);
            assertEquals("", shown(screen, "CRDSEL" + row), "CRDSEL" + row);
        }
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        if (message.isEmpty()) {
            screen.assertNoMessage();
        }
    }

    /** The states of the conversation (CCUP-CHANGE-ACTION), each with its own protection and information line. */
    enum State {
        /** No card fetched: only the two numbers can be typed into. */
        ASKING(INFO_PROMPT, true, false),
        /** The card is shown for editing: only the four fields of the card can be typed into. */
        SHOWN(INFO_SHOWN, false, true),
        /** A change was refused: protection as while the card is shown. */
        REFUSED(INFO_REFUSED, false, true),
        /** Every edit passed and F5 is awaited: nothing can be typed into. */
        VALIDATED(INFO_VALIDATED, false, false),
        /** The record was rewritten: nothing can be typed into. */
        SAVED(INFO_SAVED, false, false),
        /** The save failed: the two numbers can be typed into, the four fields of the card cannot. */
        FAILED(INFO_FAILED, true, false);

        final String info;
        final boolean numbersOpen;
        final boolean detailsOpen;

        State(String info, boolean numbersOpen, boolean detailsOpen) {
            this.info = info;
            this.numbersOpen = numbersOpen;
            this.detailsOpen = detailsOpen;
        }
    }

    /** The screen as a first display shows it: nothing in any field, the prompt and no message. */
    static Page prompt() {
        return new Page(State.ASKING);
    }

    /** The screen still asking for the two numbers, showing these in ACCTSID and CARDSID. */
    static Page asking(String account, String number) {
        return new Page(State.ASKING).account(account).number(number);
    }

    /** The card shown for editing as it was fetched: its numbers, its name in upper case, status, month and year. */
    static Page showing(Card card) {
        return new Page(State.SHOWN).card(card);
    }

    /** A change to this card refused; the four fields start from the fetched values and the test names what differs. */
    static Page refused(Card card) {
        return new Page(State.REFUSED).card(card);
    }

    /** A change to this card validated and waiting for F5. */
    static Page validated(Card card) {
        return new Page(State.VALIDATED).card(card);
    }

    /** A change to this card saved. */
    static Page saved(Card card) {
        return new Page(State.SAVED).card(card);
    }

    /** A save of this card failed. */
    static Page failed(Card card) {
        return new Page(State.FAILED).card(card);
    }

    /** One send of the screen: what each of its fields shows and which can be typed into. */
    static final class Page {
        private final State state;
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String account = "";
        private String number = "";
        private String name = "";
        private String status = "";
        private String month = "";
        private String year = "";
        private String message = NO_MESSAGE;
        private boolean fileNotOpen;
        private boolean expiryNotDefined;

        private Page(State state) {
            this.state = state;
        }

        private Page card(Card card) {
            account = card.account();
            number = card.number();
            name = card.shownName();
            status = card.status().strip();
            month = card.month();
            year = card.year();
            return this;
        }

        /** What ACCTSID shows. */
        Page account(String value) {
            account = value;
            return this;
        }

        /** What CARDSID shows. */
        Page number(String value) {
            number = value;
            return this;
        }

        /** What CRDNAME shows. */
        Page name(String value) {
            name = value;
            return this;
        }

        /** What CRDSTCD shows. */
        Page status(String value) {
            status = value;
            return this;
        }

        /** What EXPMON shows. */
        Page month(String value) {
            month = value;
            return this;
        }

        /** What EXPYEAR shows. */
        Page year(String value) {
            year = value;
            return this;
        }

        /** The four fields of the card show nothing. */
        Page noDetails() {
            return name("").status("").month("").year("");
        }

        /** The whole of ERRMSG. */
        Page message(String text) {
            message = text;
            return this;
        }

        /**
         * ERRMSG is the message 9100-GETCARD-BYACCTCARD builds of a response it has no arm for,
         * here of a card file that is not there to be opened: 'File Error: READ     on CARDDAT
         * returned RESP ', the response as nine digits and a blank, ',RESP2 ' and the second
         * response as nine digits. The whole message is asserted on each side, each with its
         * own two responses: CICS answers a file that is not open with 19 and 60, and so does the
         * Java.
         */
        Page fileNotOpen() {
            fileNotOpen = true;
            return this;
        }

        /**
         * EXPMON and EXPYEAR are not asserted: the page shows a date taken from a record area
         * that no statement of the task filled (a re-read that found no record, 9000-READ-DATA
         * 1352-1367 behind 2000-DECIDE-ACTION 958-966), which the source does not define.
         */
        Page expiryNotDefined() {
            expiryNotDefined = true;
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Page at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        private static void assertShows(ScreenTestContext screen, String field, boolean open, String expected) {
            if (open) {
                assertEquals(onATerminal(screen) ? expected.stripTrailing() : expected.strip(), typed(screen, field),
                        field);
            } else {
                assertEquals(expected.strip(), shown(screen, field), field);
            }
        }

        /** Asserts that the screen showing is Credit Card Update exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COCRDUPC");
            assertEquals("CCUP", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COCRDUPC", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");

            assertShows(screen, "ACCTSID", state.numbersOpen, account);
            assertShows(screen, "CARDSID", state.numbersOpen, number);
            assertShows(screen, "CRDNAME", state.detailsOpen, name);
            assertShows(screen, "CRDSTCD", state.detailsOpen, status);
            if (!expiryNotDefined) {
                assertShows(screen, "EXPMON", state.detailsOpen, month);
                assertShows(screen, "EXPYEAR", state.detailsOpen, year);
            }
            if (onATerminal(screen)) {
                assertEquals("", shown(screen, "EXPDAY"), "EXPDAY");
            }

            assertEquals(state.info, shown(screen, "INFOMSG"), "INFOMSG");
            if (fileNotOpen) {
                String responses = onATerminal(screen)
                        ? "RESP 000000017 ,RESP2 000000000" : "RESP 000000019 ,RESP2 000000060";
                assertEquals("File Error: READ     on CARDDAT   returned " + responses, shown(screen, "ERRMSG"), "ERRMSG");
            } else {
                assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
                if (message.isEmpty()) {
                    screen.assertNoMessage();
                } else {
                    screen.assertMessage(message);
                }
            }
            assertEquals(KEY_LINE, shown(screen, "FKEYS"), "FKEYS");
            if (state == State.VALIDATED) {
                assertEquals(SAVE_KEY_LINE, shown(screen, "FKEYSC"), "FKEYSC");
                screen.assertEditable("FKEYSC");
            } else {
                if (onATerminal(screen)) {
                    assertEquals("", shown(screen, "FKEYSC"), "FKEYSC");
                }
                screen.assertNotEditable("FKEYSC");
            }
            screen.assertEditable("INFOMSG");

            for (String field : NUMBER_FIELDS) {
                assertTypedInto(screen, field, state.numbersOpen);
            }
            for (String field : DETAIL_FIELDS) {
                assertTypedInto(screen, field, state.detailsOpen);
            }
            for (String field : NEVER_TYPED) {
                screen.assertNotEditable(field);
            }
        }

        private static void assertTypedInto(ScreenTestContext screen, String field, boolean open) {
            if (open) {
                screen.assertEditable(field);
            } else {
                screen.assertNotEditable(field);
            }
        }
    }
}
