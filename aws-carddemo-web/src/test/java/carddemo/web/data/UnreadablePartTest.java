package carddemo.web.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.ScreenData;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Message;
import com.mechanicalorchard.data.representations.vsam.ReadDirection;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A record file of which a part cannot be read, as a damaged disk leaves it: a browse starts on
 * the records that can be read, reads them in sequence, and fails at the read that reaches the
 * unreadable part, as a {@code READNEXT} or {@code READPREV} of the original does after a {@code
 * STARTBR} that only positioned.
 */
class UnreadablePartTest {

    private static final int CARDS = 120;

    @TempDir
    Path dir;

    private DataFiles files;
    private CardRepository cards;
    private UserRepository users;
    private TransactionRepository transactions;

    @BeforeEach
    void open() {
        files = new DataFiles(dir.toString());
        cards = new CardRepository(files);
        users = new UserRepository(files);
        transactions = new TransactionRepository(files);
    }

    private static String number(int n) {
        return String.format("4000%012d", n);
    }

    private static List<String> numbers(int from, int to) {
        List<String> numbers = new ArrayList<>();
        for (int n = from; n <= to; n++) {
            numbers.add(number(n));
        }
        return numbers;
    }

    private static List<String> numbers(Page<CardRecord> page) {
        return page.rows().stream().map(CardRecord::getNumber).toList();
    }

    private static FileResult ioError(String request, Dataset file) {
        return new FileResult(request, file, FileStatus.IO_ERROR, 17, 120);
    }

    /** Seeds cards 1 to 120 and makes the block of the file that holds card 60 unreadable. */
    private void seedCardsWithAnUnreadablePart() throws Exception {
        seedCards();
        overwriteTheBlockHolding(ScreenData.File.CARDDAT.in(dir), number(60) + "00000000007");
    }

    private void seedCards() {
        ScreenData data = new ScreenData(dir);
        for (int n = 1; n <= CARDS; n++) {
            CardRecord c = new CardRecord();
            c.setNumber(number(n));
            c.setAccountId("00000000007");
            c.setCvvCode("123");
            c.setEmbossedName("Name " + n);
            c.setExpirationDate(new StoredDate("2026-12-31"));
            c.setActiveStatus("Y");
            data.add(ScreenData.File.CARDDAT, c.encode());
        }
        data.write();
    }

    /** Overwrites with zeros the block of a record file in which a record beginning with {@code start} is stored. */
    private static void overwriteTheBlockHolding(Path file, String start) throws Exception {
        byte[] bytes = Files.readAllBytes(file);
        byte[] wanted = start.getBytes(StandardCharsets.ISO_8859_1);
        int blockSize = ((bytes[16] & 0xFF) << 8) | (bytes[17] & 0xFF);
        int at = -1;
        for (int i = blockSize; i <= bytes.length - wanted.length && at < 0; i++) {
            if (Arrays.equals(bytes, i, i + wanted.length, wanted, 0, wanted.length)) {
                at = i;
            }
        }
        assertTrue(at >= 0, "the record beginning with " + start + " is stored behind the first block");
        int block = at / blockSize;
        Arrays.fill(bytes, block * blockSize, (block + 1) * blockSize, (byte) 0);
        Files.write(file, bytes);
    }

    /** How many records the record store itself reads from one end of a file before a read fails or the file ends. */
    private int readableFrom(ReadDirection direction, ScreenData.File which) {
        int count = 0;
        try (VsamSqliteFile file = new VsamSqliteFile(which.in(dir).toString())) {
            file.open(which.name());
            if (direction == ReadDirection.NEXT) {
                file.startBegin();
            } else {
                file.startEnd();
            }
            while (file.read(direction) != null) {
                count++;
            }
        } catch (Exception unreadable) {
            return count;
        }
        return count;
    }

    /** The cards that can be read from the beginning of the damaged card file: at least eight, with an unreadable part behind them. */
    private int cardsBefore() {
        int before = readableFrom(ReadDirection.NEXT, ScreenData.File.CARDDAT);
        assertTrue(before >= 8 && before < 60, before + " cards can be read from the beginning");
        return before;
    }

    /** The cards that can be read from the end of the damaged card file. */
    private int cardsBehind() {
        int behind = readableFrom(ReadDirection.PREVIOUS, ScreenData.File.CARDDAT);
        assertTrue(behind >= 8 && behind <= CARDS - 60, behind + " cards can be read from the end");
        return behind;
    }

    /**
     * The browse starts normally at the first card, reads every card before the unreadable part
     * in sequence, and answers IOERR with RESP 17 and RESP2 120 at the read that reaches the
     * part, each time it is asked. A READPREV then returns the card read last once more.
     */
    @Test
    void theReadThatReachesTheUnreadablePartFails() throws Exception {
        seedCardsWithAnUnreadablePart();
        int before = cardsBefore();
        try (Browse<CardRecord> browse = cards.browse(number(1))) {
            assertEquals(new FileResult("STARTBR", Dataset.CARDDAT, FileStatus.NORMAL, 0, 0), browse.start());
            for (int n = 1; n <= before; n++) {
                ReadResult<CardRecord> read = browse.next();
                assertEquals(new FileResult("READNEXT", Dataset.CARDDAT, FileStatus.NORMAL, 0, 0), read.result());
                assertEquals(number(n), read.record().getNumber());
            }
            ReadResult<CardRecord> failed = browse.next();
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), failed.result());
            assertNull(failed.record());
            assertEquals("File Error: READ     on CARDDAT   returned RESP 000000017 ,RESP2 000000120",
                    Message.fileError("READ", "CARDDAT", failed.result()).text());
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), browse.next().result());
            assertEquals(number(before), browse.previous().record().getNumber());
        }
    }

    /**
     * A page whose reads reach the unreadable part before it is full holds the cards read until
     * then and ends with the failed read. A full page whose look-ahead fails holds its seven
     * cards, has nothing beyond and ends with the failed read. A page that ends one card earlier
     * is an ordinary full page with the last readable card beyond it.
     */
    @Test
    void aPageKeepsTheRowsReadBeforeTheUnreadablePart() throws Exception {
        seedCardsWithAnUnreadablePart();
        int before = cardsBefore();
        try (Browse<CardRecord> browse = cards.browse(number(before - 2))) {
            Page<CardRecord> page = browse.pageForward(7, card -> true);
            assertEquals(numbers(before - 2, before), numbers(page));
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), page.end());
            assertFalse(page.hasMore());
        }
        try (Browse<CardRecord> browse = cards.browse(number(before - 6))) {
            Page<CardRecord> page = browse.pageForward(7, card -> true);
            assertEquals(numbers(before - 6, before), numbers(page));
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), page.end());
            assertNull(page.beyond());
        }
        try (Browse<CardRecord> browse = cards.browse(number(before - 7))) {
            Page<CardRecord> page = browse.pageForward(7, card -> true);
            assertEquals(numbers(before - 7, before - 1), numbers(page));
            assertEquals(FileStatus.NORMAL, page.status());
            assertEquals(number(before), page.beyond().getNumber());
        }
    }

    /**
     * The cards behind the unreadable part are read as ever: a browse started on one of them
     * reads forward to the end of the file, and a browse from HIGH-VALUES reads backward down to
     * the part, where its READPREV fails; a page read backward holds the cards read until then.
     */
    @Test
    void theRecordsBehindTheUnreadablePartAreReadInBothDirections() throws Exception {
        seedCardsWithAnUnreadablePart();
        int firstBehind = CARDS - cardsBehind() + 1;
        try (Browse<CardRecord> browse = cards.browse(number(firstBehind))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            for (int n = firstBehind; n <= CARDS; n++) {
                assertEquals(number(n), browse.next().record().getNumber());
            }
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
        }
        try (Browse<CardRecord> browse = cards.browse(RecordCodec.highestKey(16))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            for (int n = CARDS; n >= firstBehind; n--) {
                assertEquals(number(n), browse.previous().record().getNumber());
            }
            assertEquals(ioError("READPREV", Dataset.CARDDAT), browse.previous().result());
            assertEquals(ioError("READPREV", Dataset.CARDDAT), browse.previous().result());
            assertEquals(number(firstBehind), browse.next().record().getNumber());
        }
        try (Browse<CardRecord> browse = cards.browse(RecordCodec.highestKey(16))) {
            Page<CardRecord> page = browse.pageBackward(CARDS, card -> true);
            assertEquals(numbers(firstBehind, CARDS), numbers(page));
            assertEquals(ioError("READPREV", Dataset.CARDDAT), page.end());
            assertFalse(page.hasMore());
        }
    }

    /**
     * A start whose first card would lie in the unreadable part cannot position: it answers IOERR
     * itself, and every read and page of that browse repeats the response.
     */
    @Test
    void aStartInsideTheUnreadablePartFails() throws Exception {
        seedCardsWithAnUnreadablePart();
        int before = cardsBefore();
        try (Browse<CardRecord> browse = cards.browse(number(before + 1))) {
            assertEquals(ioError("STARTBR", Dataset.CARDDAT), browse.start());
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), browse.next().result());
            assertEquals(ioError("READPREV", Dataset.CARDDAT), browse.previous().result());
            Page<CardRecord> page = browse.pageForward(7, card -> true);
            assertEquals(List.of(), page.rows());
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), page.end());
        }
    }

    /** Once the file can be read again, the next browse reads every card to the end of the file. */
    @Test
    void aFileThatCanBeReadAgainIsReadToItsEnd() throws Exception {
        seedCards();
        Path file = ScreenData.File.CARDDAT.in(dir);
        byte[] intact = Files.readAllBytes(file);
        overwriteTheBlockHolding(file, number(60) + "00000000007");
        try (Browse<CardRecord> browse = cards.browse(number(1))) {
            assertEquals(ioError("READNEXT", Dataset.CARDDAT), browse.pageForward(CARDS + 1, card -> true).end());
        }
        Files.write(file, intact);
        try (Browse<CardRecord> browse = cards.browse(number(1))) {
            Page<CardRecord> page = browse.pageForward(CARDS + 1, card -> true);
            assertEquals(numbers(1, CARDS), numbers(page));
            assertEquals(FileStatus.END_OF_FILE, page.status());
        }
    }

    /**
     * The highest transaction id is read from the end of the file, so a part that cannot be read
     * further down does not keep the next transaction from being added.
     */
    @Test
    void theNextTransactionIsAddedBehindAnUnreadablePartFurtherDown() throws Exception {
        ScreenData data = new ScreenData(dir);
        for (int n = 1; n <= CARDS; n++) {
            TransactionRecord t = new TransactionRecord();
            t.setId(String.format("%016d", n));
            t.setTypeCode("02");
            t.setDescription("BILL PAYMENT - ONLINE");
            t.setAmount(new BigDecimal("1.00"));
            data.add(ScreenData.File.TRANSACT, t.encode());
        }
        data.write();
        overwriteTheBlockHolding(ScreenData.File.TRANSACT.in(dir), "000000000000006002");
        int behind = readableFrom(ReadDirection.PREVIOUS, ScreenData.File.TRANSACT);
        assertTrue(behind >= 1 && behind <= CARDS - 60, behind + " transactions can be read from the end");

        AddNextResult added = transactions.addNext(id -> {
            TransactionRecord t = new TransactionRecord();
            t.setId(id);
            t.setAmount(new BigDecimal("2.00"));
            return t;
        });

        assertEquals("0000000000000121", added.id());
        assertEquals(new FileResult("WRITE", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.write());
    }

    /**
     * Ids of digits, of upper-case and of lower-case letters, with the block unreadable that
     * holds the first upper-case ids. The record store keeps digits before upper case before
     * lower case; the original's file reads lower case, upper case, digits. So the browse reads
     * every lower-case id and fails where the upper-case ids begin; started on the first
     * upper-case id that can be read, it reads the rest of them and then the digit ids up to the
     * last one that can be read, and fails there; read backward from HIGH-VALUES it fails at once.
     */
    @Test
    void theUnreadablePartLiesWhereTheRecordStoreKeepsItInTheKeySequenceOfTheOriginalsFile() throws Exception {
        ScreenData data = new ScreenData(dir);
        for (String form : List.of("100000%02d", "USER00%02d", "user00%02d")) {
            for (int n = 1; n <= 60; n++) {
                UserRecord u = new UserRecord();
                u.setId(String.format(form, n));
                u.setFirstName("First");
                u.setLastName("Last");
                u.setPassword("PASSWORD");
                u.setType("U");
                data.add(ScreenData.File.USRSEC, u.encode());
            }
        }
        data.write();
        overwriteTheBlockHolding(ScreenData.File.USRSEC.in(dir), "USER0001First");
        int digitIds = readableFrom(ReadDirection.NEXT, ScreenData.File.USRSEC);
        int firstUpper = 180 - readableFrom(ReadDirection.PREVIOUS, ScreenData.File.USRSEC) - 60 + 1;
        assertTrue(digitIds >= 1 && digitIds < 60, digitIds + " ids of digits can be read from the beginning");
        assertTrue(firstUpper > 1 && firstUpper <= 60, "the first upper-case id that can be read is number " + firstUpper);

        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            for (int n = 1; n <= 60; n++) {
                assertEquals(String.format("user00%02d", n), browse.next().record().getId());
            }
            assertEquals(ioError("READNEXT", Dataset.USRSEC), browse.next().result());
        }
        try (Browse<UserRecord> browse = users.browse(String.format("USER00%02d", firstUpper))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            for (int n = firstUpper; n <= 60; n++) {
                assertEquals(String.format("USER00%02d", n), browse.next().record().getId());
            }
            for (int n = 1; n <= digitIds; n++) {
                assertEquals(String.format("100000%02d", n), browse.next().record().getId());
            }
            assertEquals(ioError("READNEXT", Dataset.USRSEC), browse.next().result());
        }
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals(ioError("READPREV", Dataset.USRSEC), browse.previous().result());
        }
    }
}
