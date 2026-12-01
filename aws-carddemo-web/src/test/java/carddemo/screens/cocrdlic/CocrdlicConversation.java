package carddemo.screens.cocrdlic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DualLegTest;
import carddemo.harness.ScreenData;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What the tests of the credit card list (COCRDLIC, map CCRDLIA, transaction CCLI) share: the
 * cards on file, the texts the program sends, and what one send of the list looks like as a
 * whole.
 *
 * <p>The program builds the whole map anew on every send (1100-SCREEN-INIT starts from
 * LOW-VALUES), so {@link Shown#on} asserts every one of the 45 fields each time: the header,
 * the page number, both filters, the four fields of each of the seven rows, the six fields
 * that are never filled, the information line and the message line, and which fields can be
 * typed into.
 */
abstract class CocrdlicConversation extends DualLegTest {

    /** WS-INFORM-REC-ACTIONS, the text of INFOMSG. */
    static final String INFO_LINE = "TYPE S FOR DETAIL, U TO UPDATE ANY RECORD";

    static final String ACCOUNT_FILTER_REFUSED = "ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER";
    static final String CARD_FILTER_REFUSED = "CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER";
    static final String INVALID_ACTION_CODE = "INVALID ACTION CODE";
    static final String ONLY_ONE_RECORD = "PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE";
    static final String NO_RECORDS_FOUND = "NO RECORDS FOUND FOR THIS SEARCH CONDITION.";
    static final String NO_MORE_RECORDS = "NO MORE RECORDS TO SHOW";
    static final String NO_MORE_PAGES = "NO MORE PAGES TO DISPLAY";
    static final String NO_PREVIOUS_PAGES = "NO PREVIOUS PAGES TO DISPLAY";

    /** One card of the card file (CARD-RECORD of CVACT02Y). */
    record Card(String number, String account, String cvv, String name, LocalDate expiry, String status) {

        /** The same card with another active status. */
        Card withStatus(String other) {
            return new Card(number, account, cvv, name, expiry, other);
        }

        /** The record as the card file holds it. */
        byte[] record() {
            CardRecord record = new CardRecord();
            record.setNumber(number);
            record.setAccountId(account);
            record.setCvvCode(cvv);
            record.setEmbossedName(name);
            record.setExpirationDate(StoredDate.of(expiry));
            record.setActiveStatus(status);
            return record.encode();
        }
    }

    /** A card with the given number on the given account, active, for fixtures of another size. */
    static Card card(String number, String account) {
        return new Card(number, account, "123", "HOLDER OF " + number, LocalDate.of(2027, 3, 31), "Y");
    }

    /**
     * Fifty cards of fifty accounts in the order of their numbers, which is the order of the
     * card file: eight pages, seven of seven rows and the last with one card.
     */
    static final List<Card> CARDS = List.of(
            new Card("0500024453765740", "00000000050", "747", "Aniya Von", LocalDate.of(2023, 3, 9), "Y"),
            new Card("0683586198171516", "00000000027", "567", "Ward Jones", LocalDate.of(2025, 7, 13), "Y"),
            new Card("0923877193247330", "00000000002", "028", "Enrico Rosenbaum", LocalDate.of(2024, 8, 11), "Y"),
            new Card("0927987108636232", "00000000020", "003", "Carter Veum", LocalDate.of(2024, 3, 13), "Y"),
            new Card("0982496213629795", "00000000012", "075", "Maci Robel", LocalDate.of(2023, 7, 7), "Y"),
            new Card("1014086565224350", "00000000044", "640", "Irving Emard", LocalDate.of(2024, 1, 17), "Y"),
            new Card("1142167692878931", "00000000037", "625", "Shany Walker", LocalDate.of(2023, 10, 24), "Y"),
            new Card("1561409106491600", "00000000035", "031", "Angelica Dach", LocalDate.of(2025, 9, 23), "Y"),
            new Card("2745303720002090", "00000000039", "033", "Aliyah Berge", LocalDate.of(2025, 9, 8), "Y"),
            new Card("2760836797107565", "00000000024", "859", "Stefanie Dickinson", LocalDate.of(2025, 2, 11), "Y"),
            new Card("2871968252812490", "00000000006", "775", "Ignacio Douglas", LocalDate.of(2025, 10, 8), "Y"),
            new Card("2940139362300449", "00000000022", "876", "Allene Brown", LocalDate.of(2025, 12, 28), "Y"),
            new Card("2988091353094312", "00000000004", "795", "Delbert Parisian", LocalDate.of(2023, 12, 16), "Y"),
            new Card("3260763612337560", "00000000010", "342", "Maybell Mann", LocalDate.of(2023, 1, 27), "Y"),
            new Card("3766281984155154", "00000000041", "622", "Lucinda Dach", LocalDate.of(2023, 4, 24), "Y"),
            new Card("3940246016141489", "00000000019", "375", "Hadley Hamill", LocalDate.of(2025, 7, 23), "Y"),
            new Card("3999169246375885", "00000000003", "317", "Larry Homenick", LocalDate.of(2024, 1, 10), "Y"),
            new Card("4011500891777367", "00000000013", "390", "Mariane Fadel", LocalDate.of(2024, 8, 4), "Y"),
            new Card("4385271476627819", "00000000034", "709", "Faustino Schmidt", LocalDate.of(2025, 10, 6), "Y"),
            new Card("4534784102713951", "00000000036", "644", "Toney Gerhold", LocalDate.of(2024, 12, 23), "Y"),
            new Card("4859452612877065", "00000000007", "321", "Cooper Mayert", LocalDate.of(2024, 12, 13), "Y"),
            new Card("5407099850479866", "00000000021", "524", "Jerrold Maggio", LocalDate.of(2023, 1, 6), "Y"),
            new Card("5656830544981216", "00000000046", "196", "Cindy Cremin", LocalDate.of(2025, 6, 20), "Y"),
            new Card("5671184478505844", "00000000018", "137", "Emile White", LocalDate.of(2023, 9, 10), "Y"),
            new Card("5787351228879339", "00000000047", "067", "Rigoberto Hoeger", LocalDate.of(2025, 8, 23), "Y"),
            new Card("5975117516616077", "00000000042", "426", "Heather Nienow", LocalDate.of(2025, 9, 19), "Y"),
            new Card("6009619150674526", "00000000005", "021", "Treva Schowalter", LocalDate.of(2025, 3, 9), "Y"),
            new Card("6349250331648509", "00000000015", "735", "Aubree Hermann", LocalDate.of(2025, 6, 9), "Y"),
            new Card("6503535181795992", "00000000048", "413", "Lyric Pacocha", LocalDate.of(2025, 2, 6), "Y"),
            new Card("6509230362553816", "00000000030", "236", "Layla Ullrich", LocalDate.of(2024, 6, 27), "Y"),
            new Card("6723000463207764", "00000000028", "486", "Hester Hane", LocalDate.of(2024, 5, 9), "Y"),
            new Card("6727055190616014", "00000000016", "641", "Carroll Bergstrom", LocalDate.of(2024, 1, 25), "Y"),
            new Card("6832676047698087", "00000000033", "983", "Bernice Herman", LocalDate.of(2025, 10, 7), "Y"),
            new Card("7026637615032277", "00000000031", "920", "Lucious O'Connell", LocalDate.of(2025, 6, 8), "Y"),
            new Card("7058267261837752", "00000000043", "401", "Britney Waters", LocalDate.of(2025, 8, 29), "Y"),
            new Card("7094142751055551", "00000000032", "659", "Stephany Fisher", LocalDate.of(2025, 5, 19), "Y"),
            new Card("7251508149188883", "00000000029", "717", "Rickie Daugherty", LocalDate.of(2024, 6, 4), "Y"),
            new Card("7379335634661142", "00000000045", "134", "Dixie Beier", LocalDate.of(2025, 7, 9), "Y"),
            new Card("7427684863423209", "00000000011", "892", "Hayden Pfannerstill", LocalDate.of(2025, 3, 12), "Y"),
            new Card("7443870988897530", "00000000038", "708", "Angela Ankunding", LocalDate.of(2023, 7, 23), "Y"),
            new Card("8040580410348680", "00000000026", "971", "Marjory Stracke", LocalDate.of(2024, 12, 19), "Y"),
            new Card("8112545834239735", "00000000023", "440", "Johnson Ruecker", LocalDate.of(2025, 3, 18), "Y"),
            new Card("8262593602473076", "00000000049", "457", "Immanuel Bednar", LocalDate.of(2023, 9, 17), "Y"),
            new Card("8517866958206008", "00000000014", "955", "Chelsea Marks", LocalDate.of(2025, 12, 11), "Y"),
            new Card("8931369351894783", "00000000008", "230", "Kelsie Dicki", LocalDate.of(2024, 5, 20), "Y"),
            new Card("9056297931664011", "00000000025", "931", "Elliott Howell", LocalDate.of(2025, 7, 10), "Y"),
            new Card("9349107475869214", "00000000017", "218", "Sigrid Mann", LocalDate.of(2025, 3, 1), "Y"),
            new Card("9501733721429893", "00000000009", "725", "Melvin Ondricka", LocalDate.of(2024, 12, 27), "Y"),
            new Card("9680294154603697", "00000000001", "045", "Immanuel Kessler", LocalDate.of(2025, 5, 20), "Y"),
            new Card("9805583408996588", "00000000040", "908", "Davon Emmerich", LocalDate.of(2023, 10, 27), "Y"));

    /** The card at a position of the file as the fixture writes it, the first being 1. */
    static Card cardAt(int position) {
        return CARDS.get(position - 1);
    }

    /** The cards from one position of the file to another, both included. */
    static List<Card> cards(int from, int to) {
        return CARDS.subList(from - 1, to);
    }

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("MARGARET-ANNE-LOUISE");
        record.setLastName("VAN DER GOLDSMITH-LE");
        record.setPassword("PASSWORD");
        record.setType(type);
        return record.encode();
    }

    /** A regular user, an administrator, and the fifty cards. */
    @Override
    protected void seed(ScreenData data) {
        users(data);
        cardsOnFile(data, CARDS);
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

    /** Signs on at the sign-on screen. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs USER0001 on and takes option 03 of the main menu: the list as it arrives from COMEN01C. */
    static void openTheList(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        screen.assertScreenId("COMEN01C");
        screen.fillIn("OPTION", "03");
        screen.pressEnter();
    }

    /** Presses F8 a number of times. */
    static void pageForward(ScreenTestContext screen, int times) {
        for (int i = 0; i < times; i++) {
            screen.pressFunctionKey("F8");
        }
    }

    /** Types a selection code into the selection field of a row, 1 to 7. */
    static void select(ScreenTestContext screen, int row, String code) {
        screen.fillIn("CRDSEL" + row, code);
    }

    /** Deletes a card from the card file from under the running application. */
    static void deleteCard(String number) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dataDir()).toString())) {
            file.openIO("CARDDAT");
            byte[] key = number.getBytes(StandardCharsets.ISO_8859_1);
            file.readAt(key);
            file.delete(key);
        }
    }

    /** Adds a card to the card file from under the running application. */
    static void addCard(Card card) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dataDir()).toString())) {
            file.openIO("CARDDAT");
            file.write(card.record());
        }
    }

    /** Rewrites a card of the card file with another active status, from under the running application. */
    static void setStatus(String number, String status) throws Exception {
        try (VsamSqliteFile file = new VsamSqliteFile(ScreenData.File.CARDDAT.in(dataDir()).toString())) {
            file.openIO("CARDDAT");
            CardRecord record = CardRecord.decode(file.readAt(number.getBytes(StandardCharsets.ISO_8859_1)));
            record.setActiveStatus(status);
            file.rewrite(record.encode());
        }
    }

    /**
     * The bytes of a card file with the part of the file that holds one card's record made
     * unreadable: the block of the file around the record is overwritten with zeros, as a
     * damaged disk would leave it. Records stored in other blocks stay readable, so a browse
     * starts normally and a later read of it fails.
     */
    static byte[] unreadableAround(byte[] file, Card card) {
        int blockSize = ((file[16] & 0xFF) << 8) | (file[17] & 0xFF);
        byte[] record = (card.number() + card.account()).getBytes(StandardCharsets.ISO_8859_1);
        int at = -1;
        for (int i = 0; i <= file.length - record.length && at < 0; i++) {
            if (Arrays.equals(file, i, i + record.length, record, 0, record.length)) {
                at = i;
            }
        }
        assertTrue(at >= blockSize, "the record of card " + card.number() + " was not found behind the first block");
        byte[] damaged = file.clone();
        int block = at / blockSize;
        Arrays.fill(damaged, block * blockSize, (block + 1) * blockSize, (byte) 0);
        return damaged;
    }

    /** How many cards can be read from the start of a card file, one after the other, before a read fails or the file ends. */
    static int cardsReadableFromTheStartOf(Path cardFile) {
        int count = 0;
        try (VsamSqliteFile file = new VsamSqliteFile(cardFile.toString())) {
            file.open("CARDDAT");
            file.startBegin();
            while (file.read(ReadDirection.NEXT) != null) {
                count++;
            }
        } catch (Exception unreadable) {
            return count;
        }
        return count;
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
     * The value expected of a field that can be typed into, as it can be read on the run that
     * is showing. On the original the field is read with the blanks in front of its value. On
     * the Java the page is read without them, so there the expected value is taken without
     * them as well. That a filter refused with a blank in front is shown again with that blank
     * is held on both runs by the comparison of what the two show, which keeps blanks in front,
     * and on the page itself by CocrdlicWebTest#aFilterRefusedWithABlankInFrontIsShownWithIt.
     */
    static String asRead(ScreenTestContext screen, String expected) {
        return screen.getTarget() == Target.LEGACY ? expected : expected.stripLeading();
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this list, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("03. Credit Card List", shown(screen, "OPTN003"), "OPTN003");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
    }

    /**
     * The card view (COCRDSLC, CCDL) as it arrives from the list: the account and card number
     * handed over, and the card's details read with them.
     */
    static void assertCardView(ScreenTestContext screen, Card card) {
        screen.assertScreenId("COCRDSLC");
        assertEquals("CCDL", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals(card.account(), typed(screen, "ACCTSID"), "ACCTSID");
        assertEquals(card.number(), typed(screen, "CARDSID"), "CARDSID");
        assertEquals(card.name(), shown(screen, "CRDNAME"), "CRDNAME");
        assertEquals(card.status(), shown(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals(String.format("%02d", card.expiry().getMonthValue()), shown(screen, "EXPMON"), "EXPMON");
        assertEquals(String.format("%04d", card.expiry().getYear()), shown(screen, "EXPYEAR"), "EXPYEAR");
        assertEquals("Displaying requested details", shown(screen, "INFOMSG"), "INFOMSG");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
    }

    /**
     * The card update (COCRDUPC, CCUP) as it arrives from the list: the account and card number
     * handed over, and the card's details fetched for the update, the name in upper case.
     */
    static void assertCardUpdate(ScreenTestContext screen, Card card) {
        screen.assertScreenId("COCRDUPC");
        assertEquals("CCUP", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals(card.account(), shown(screen, "ACCTSID"), "ACCTSID");
        assertEquals(card.number(), shown(screen, "CARDSID"), "CARDSID");
        assertEquals(card.name().toUpperCase(Locale.ROOT), typed(screen, "CRDNAME"), "CRDNAME");
        assertEquals(card.status(), typed(screen, "CRDSTCD"), "CRDSTCD");
        assertEquals(String.format("%02d", card.expiry().getMonthValue()), typed(screen, "EXPMON"), "EXPMON");
        assertEquals(String.format("%04d", card.expiry().getYear()), typed(screen, "EXPYEAR"), "EXPYEAR");
        assertEquals("Details of selected card shown above", shown(screen, "INFOMSG"), "INFOMSG");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
    }

    /** The list as an arrival shows it: the first seven cards of the fixture's fifty, nothing typed, no message. */
    static Shown firstPage() {
        return page("1").rows(cards(1, 7));
    }

    /** A send of the list with the given page number, no row yet, the information line and no message. */
    static Shown page(String number) {
        return new Shown(number);
    }

    /** One send of the list, described field by field; {@link #on} asserts it. */
    static final class Shown {

        private final String pageNumber;
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String account = "";
        private String cardFilter = "";
        private final Card[] rows = new Card[7];
        private final String[] codes = {"", "", "", "", "", "", ""};
        private boolean filterInError;
        private String info = INFO_LINE;
        private String message = "";
        private String fileErrorResponse;
        private String fileErrorSecondResponse;

        private Shown(String pageNumber) {
            this.pageNumber = pageNumber;
        }

        /** The cards shown from row 1 on; the rows behind them are empty. */
        Shown rows(List<Card> cards) {
            for (int i = 0; i < cards.size(); i++) {
                rows[i] = cards.get(i);
            }
            return this;
        }

        /** A card shown in one row, 1 to 7, whatever the rows above it hold. */
        Shown row(int row, Card card) {
            rows[row - 1] = card;
            return this;
        }

        /** What ACCTSID shows. */
        Shown account(String value) {
            account = value;
            return this;
        }

        /** What CARDSID shows. */
        Shown card(String value) {
            cardFilter = value;
            return this;
        }

        /** The code a selection field shows, row 1 to 7. */
        Shown code(int row, String code) {
            codes[row - 1] = code;
            return this;
        }

        /** A filter is in error: no selection field can be typed into, whatever its row shows. */
        Shown filterInError() {
            filterInError = true;
            return this;
        }

        /** The whole of ERRMSG. */
        Shown message(String text) {
            message = text;
            return this;
        }

        /**
         * ERRMSG is the message 9000-READ-FORWARD and 9100-READ-BACKWARDS build of a response
         * they have no arm for: 'File Error: READ     on CARDDAT   returned RESP ', the response
         * as nine digits and a blank, ',RESP2 ' and the second response as nine digits. The
         * whole message is asserted on each side, each with its own second response: the source
         * prints what CICS reports, 90 with the end of the file and 120 with an input error, and
         * so does the Java.
         *
         * @param response the nine digits of RESP
         * @param secondResponse the nine digits of RESP2 as CICS reports it
         */
        Shown fileError(String response, String secondResponse) {
            fileErrorResponse = response;
            fileErrorSecondResponse = secondResponse;
            return this;
        }

        /** INFOMSG is empty. */
        Shown noInfoLine() {
            info = "";
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Shown at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        /** Asserts that the screen showing is the list exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COCRDLIC");
            assertEquals("CCLI", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COCRDLIC", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
            assertEquals(pageNumber, shown(screen, "PAGENO"), "PAGENO");
            String account = asRead(screen, this.account);
            String cardFilter = asRead(screen, this.cardFilter);
            assertEquals(account, typed(screen, "ACCTSID"), "ACCTSID");
            assertEquals(cardFilter, typed(screen, "CARDSID"), "CARDSID");
            List<String> locked = new ArrayList<>(List.of(
                    "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "PAGENO", "INFOMSG", "ERRMSG"));
            for (int row = 1; row <= 7; row++) {
                Card card = rows[row - 1];
                assertEquals(card == null ? "" : card.account(), shown(screen, "ACCTNO" + row), "ACCTNO" + row);
                assertEquals(card == null ? "" : card.number(), shown(screen, "CRDNUM" + row), "CRDNUM" + row);
                assertEquals(card == null ? "" : card.status().strip(), shown(screen, "CRDSTS" + row), "CRDSTS" + row);
                assertEquals(codes[row - 1], shown(screen, "CRDSEL" + row), "CRDSEL" + row);
                if (card != null && !filterInError) {
                    screen.assertEditable("CRDSEL" + row);
                } else {
                    locked.add("CRDSEL" + row);
                }
                locked.addAll(List.of("ACCTNO" + row, "CRDNUM" + row, "CRDSTS" + row));
                if (row > 1) {
                    assertEquals("", shown(screen, "CRDSTP" + row), "CRDSTP" + row);
                    locked.add("CRDSTP" + row);
                }
            }
            assertEquals(info, shown(screen, "INFOMSG"), "INFOMSG");
            if (fileErrorResponse != null) {
                String second = screen.getTarget() == Target.LEGACY ? "000000000" : fileErrorSecondResponse;
                assertEquals("File Error: READ     on CARDDAT   returned RESP " + fileErrorResponse + " ,RESP2 " + second,
                        shown(screen, "ERRMSG"), "ERRMSG");
            } else {
                assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
                if (message.isEmpty()) {
                    screen.assertNoMessage();
                }
            }
            screen.assertEditable("ACCTSID");
            screen.assertEditable("CARDSID");
            for (String field : locked) {
                screen.assertNotEditable(field);
            }
        }
    }
}
