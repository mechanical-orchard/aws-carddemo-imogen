package carddemo.screens.cocrdslc;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import java.util.List;

/**
 * What the tests of Credit Card View (COCRDSLC, map CCRDSLA, transaction CCDL) share: the cards
 * on file, the texts the program sends, and what one send of the screen looks like as a whole.
 *
 * <p>The program builds the whole map anew on every send (1100-SCREEN-INIT starts from
 * LOW-VALUES and the map is sent with ERASE), so {@link Shown#on} asserts every one of the 15
 * fields each time: the header, the account and card number, the four fields of the card, the
 * information line, the message line and the key line, and which fields can be typed into.
 *
 * <p>The screen is in one of two states for a whole conversation. Entered from the main menu, or
 * started with nothing carried over, the account and card number can be typed into. Entered from
 * the card list with a row selected, both are protected and hold the numbers of that row.
 */
abstract class CocrdslcConversation extends DualLegTest {

    /** INFOMSG whenever no card was read for the answer (WS-PROMPT-FOR-INPUT). */
    static final String PROMPT = "Please enter Account and Card Number";

    /** INFOMSG when the card was read (FOUND-CARDS-FOR-ACCOUNT); the map shows it behind three blanks. */
    static final String DISPLAYING = "Displaying requested details";

    /** ERRMSG when neither number was supplied (NO-SEARCH-CRITERIA-RECEIVED). */
    static final String NO_INPUT = "No input received";

    /** ERRMSG when the account number was not supplied (WS-PROMPT-FOR-ACCT). */
    static final String NO_ACCOUNT = "Account number not provided";

    /** ERRMSG when the card number was not supplied (WS-PROMPT-FOR-CARD). */
    static final String NO_CARD = "Card number not provided";

    /** ERRMSG of 2210-EDIT-ACCOUNT for an account number that is not eleven digits. */
    static final String ACCOUNT_REFUSED = "ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER";

    /** ERRMSG of 2220-EDIT-CARD for a card number that is not sixteen digits. */
    static final String CARD_REFUSED = "CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER";

    /** ERRMSG when no card has the number (DID-NOT-FIND-ACCTCARD-COMBO). */
    static final String NOT_FOUND = "Did not find cards for this search condition";

    /** The key line of the map, never set by the program; two blanks before F3. */
    static final String KEY_LINE = "ENTER=Search Cards  F3=Exit";

    static final List<String> DETAIL_FIELDS = List.of("CRDNAME", "CRDSTCD", "EXPMON", "EXPYEAR");

    private static final List<String> PROTECTED_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "CRDNAME", "CRDSTCD", "EXPMON",
            "EXPYEAR", "INFOMSG", "ERRMSG", "FKEYS");

    // ------------------------------------------------------------------ the records on file

    /**
     * One card of the card file (CARD-RECORD of CVACT02Y), with what the screen makes of it.
     *
     * @param expiry the ten characters of CARD-EXPIRAION-DATE as stored
     * @param month what EXPMON shows of them: the sixth and seventh character
     * @param year what EXPYEAR shows of them: the first four characters
     */
    record Card(String number, String account, String cvv, String name, String expiry, String month, String year,
            String status) {

        /** The record as the card file holds it. */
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

        /** The same card with another name, expiry date and status. */
        Card changedTo(String otherName, String otherExpiry, String otherMonth, String otherYear, String otherStatus) {
            return new Card(number, account, cvv, otherName, otherExpiry, otherMonth, otherYear, otherStatus);
        }
    }

    private static Card card(String number, String account, String cvv, String name, String expiry) {
        return new Card(number, account, cvv, name, expiry, expiry.substring(5, 7), expiry.substring(0, 4), "Y");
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

    /** The card of account 1: 9680294154603697, 'Immanuel Kessler', expiring 2025-05-20. */
    static final Card CARD_A = CARDS.get(48);

    /** The card of account 2, whose number begins with a zero: 0923877193247330, 'Enrico Rosenbaum', 2024-08-11. */
    static final Card CARD_B = CARDS.get(2);

    /** The first card of the file and row 1 of the first page of the card list: account 50, 'Aniya Von'. */
    static final Card ROW_1 = CARDS.get(0);

    /** Row 2 of the first page of the card list: 0683586198171516 of account 27, 'Ward Jones', 2025-07-13. */
    static final Card ROW_2 = CARDS.get(1);

    /** Row 3 of the second page of the card list: 2760836797107565 of account 24, 'Stefanie Dickinson'. */
    static final Card PAGE_2_ROW_3 = CARDS.get(9);

    /** A card that is not active, with a name in mixed case and marks, expiring on the last day of a year. */
    static final Card CARD_MARKS = new Card("4000000000000060", "00000000060", "001", "mary-Ann O'Neil jr.",
            "2023-12-31", "12", "2023", "N");

    /** A card whose name fills all fifty positions, whose status is neither Y nor N and whose date is all zeros. */
    static final Card CARD_FULL_NAME = new Card("4000000000000061", "00000000061", "999",
            "Maximiliana-Alexandrina Featherstonehaugh-Cholmond", "0000-00-00", "00", "0000", "Q");

    /** A card whose expiry is no date of the form YYYY-MM-DD and whose status is a blank. */
    static final Card CARD_SLASH_DATE = new Card("4000000000000062", "00000000062", "000", "SLASH DATE",
            "2024/1/5  ", "1/", "2024", " ");

    /** A card with no name and no expiry date at all. */
    static final Card CARD_NO_DATE = new Card("4000000000000063", "00000000063", "123", "", "", "", "", "Y");

    /** A card whose account number is zero; it is not on file until a test puts it there. */
    static final Card CARD_OF_ACCOUNT_ZERO = new Card("0100000000000001", "00000000000", "111", "NO ACCOUNT",
            "2030-01-31", "01", "2030", "Y");

    /** A card whose number is sixteen zeros; it is not on file until a test puts it there. */
    static final Card CARD_NUMBER_ZERO = new Card("0000000000000000", "00000000001", "222", "ZERO CARD",
            "2030-01-31", "01", "2030", "Y");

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

    @Override
    protected void seed(ScreenData data) {
        users(data);
        accountOne(data);
        cardsOnFile(data, CARDS);
        cardsOnFile(data, List.of(CARD_MARKS, CARD_FULL_NAME, CARD_SLASH_DATE, CARD_NO_DATE));
    }

    /** A regular user and an administrator. */
    static void users(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("USER0001", "U"));
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "A"));
    }

    static void cardsOnFile(ScreenData data, List<Card> cards) {
        for (Card card : cards) {
            data.add(ScreenData.File.CARDDAT, card.record());
        }
    }

    /** Account 1 with its customer and its cross-reference to card A, as Account View needs them to show the account. */
    static void accountOne(ScreenData data) {
        AccountRecord account = new AccountRecord();
        account.setId("00000000001");
        account.setActiveStatus("Y");
        account.setCurrentBalance(new BigDecimal("194.00"));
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

    // ------------------------------------------------------------------ records changed under the running application

    private static Path cardFile() {
        return ScreenData.File.CARDDAT.in(dataDir());
    }

    private static byte[] key(String number) {
        return number.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Rewrites a card of the card file from under the running application. */
    static void rewriteCard(Card card) throws Exception {
        try (VsamSqliteFile cards = new VsamSqliteFile(cardFile().toString())) {
            cards.openIO("CARDDAT");
            cards.readAt(key(card.number()));
            cards.rewrite(card.record());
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

    // ------------------------------------------------------------------ the conversation

    /** Signs on at the sign-on screen; every user of the fixture has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs on as the regular user and takes option 04 of the main menu: Credit Card View as COMEN01C enters it. */
    static void openCardView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseCardView(screen);
    }

    /** Takes option 04 of the main menu. */
    static void chooseCardView(ScreenTestContext screen) {
        screen.fillIn("OPTION", "04");
        screen.pressEnter();
    }

    /** Signs on as the regular user and takes option 03 of the main menu: the first page of the card list. */
    static void openCardList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseCardList(screen);
    }

    /** Takes option 03 of the main menu. */
    static void chooseCardList(ScreenTestContext screen) {
        screen.fillIn("OPTION", "03");
        screen.pressEnter();
    }

    /** Types S into the selection field of a row of the card list, 1 to 7, and presses Enter. */
    static void selectRow(ScreenTestContext screen, int row) {
        screen.fillIn("CRDSEL" + row, "S");
        screen.pressEnter();
    }

    /** Types an account number and a card number and presses Enter. */
    static void lookUp(ScreenTestContext screen, String account, String card) {
        screen.fillIn("ACCTSID", account);
        screen.fillIn("CARDSID", card);
        screen.pressEnter();
    }

    /** Types the account and card number of a card and presses Enter. */
    static void lookUp(ScreenTestContext screen, Card card) {
        lookUp(screen, card.account(), card.number());
    }

    /** What a field that cannot be typed into shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /** What a field that can be typed into shows: blanks in front count, blanks behind do not. */
    static String typed(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').stripTrailing();
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("04. Credit Card View", shown(screen, "OPTN004"), "OPTN004");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /**
     * The card list (COCRDLIC, CCLI) as it starts afresh: page 1, the first seven cards of the
     * file, both filters empty and no message.
     */
    static void assertFirstPageOfTheCardList(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen, CARDS.subList(0, 7));
    }

    /** The card list on page 1 with the given cards in its rows, both filters empty and no message. */
    static void assertFirstPageOfTheCardList(ScreenTestContext screen, List<Card> rows) {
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
            assertEquals("", shown(screen, "CRDSEL" + row), "CRDSEL" + row);
        }
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
    }

    /** The screen as a first display from the menu shows it: nothing in any field, the prompt and no message. */
    static Shown prompt() {
        return new Shown();
    }

    /** The screen with a card shown and no message; the two numbers are the card's own. */
    static Shown showing(Card card) {
        return new Shown().account(card.account()).card(card.number()).details(card);
    }

    /** One send of the screen: what each of its 15 fields shows. */
    static final class Shown {
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String account = "";
        private String number = "";
        private Card details;
        private String message = "";
        private boolean fileNotOpen;
        private boolean fromTheList;

        /** What ACCTSID shows. */
        Shown account(String value) {
            account = value;
            return this;
        }

        /** What CARDSID shows. */
        Shown card(String value) {
            number = value;
            return this;
        }

        /**
         * The four fields of the card show this card, and INFOMSG says 'Displaying requested
         * details'; without it they are empty and INFOMSG asks for the two numbers.
         */
        Shown details(Card card) {
            details = card;
            return this;
        }

        /** The whole of ERRMSG. */
        Shown message(String text) {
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
        Shown fileNotOpen() {
            fileNotOpen = true;
            return this;
        }

        /** The conversation came from the card list: ACCTSID and CARDSID cannot be typed into. */
        Shown fromTheList() {
            fromTheList = true;
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Shown at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        /** Asserts that the screen showing is Credit Card View exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COCRDSLC");
            assertEquals("CCDL", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COCRDSLC", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
            assertEquals(account, typed(screen, "ACCTSID"), "ACCTSID");
            assertEquals(number, typed(screen, "CARDSID"), "CARDSID");

            Card c = details;
            assertEquals(c == null ? "" : c.name(), shown(screen, "CRDNAME"), "CRDNAME");
            assertEquals(c == null ? "" : c.status().strip(), shown(screen, "CRDSTCD"), "CRDSTCD");
            assertEquals(c == null ? "" : c.month(), shown(screen, "EXPMON"), "EXPMON");
            assertEquals(c == null ? "" : c.year(), shown(screen, "EXPYEAR"), "EXPYEAR");

            assertEquals(c == null ? PROMPT : DISPLAYING, shown(screen, "INFOMSG"), "INFOMSG");
            if (fileNotOpen) {
                String responses = screen.getTarget() == Target.LEGACY
                        ? "RESP 000000017 ,RESP2 000000000" : "RESP 000000019 ,RESP2 000000060";
                assertEquals("File Error: READ     on CARDDAT   returned " + responses, shown(screen, "ERRMSG"), "ERRMSG");
            } else {
                assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
                if (message.isEmpty()) {
                    screen.assertNoMessage();
                }
            }
            assertEquals(KEY_LINE, shown(screen, "FKEYS"), "FKEYS");

            if (fromTheList) {
                screen.assertNotEditable("ACCTSID");
                screen.assertNotEditable("CARDSID");
            } else {
                screen.assertEditable("ACCTSID");
                screen.assertEditable("CARDSID");
            }
            for (String field : PROTECTED_FIELDS) {
                screen.assertNotEditable(field);
            }
        }
    }
}
