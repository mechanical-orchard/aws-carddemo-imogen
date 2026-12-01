package carddemo.web.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.ScreenData;
import carddemo.web.records.TransactionRecord;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Adding a transaction under the next free id, as the bill payment and the transaction add
 * programs do: the highest id plus one, with every outcome of the browse and of the write.
 */
class TransactionRepositoryTest {

    @TempDir
    Path dir;

    private DataFiles files;
    private TransactionRepository transactions;

    @BeforeEach
    void open() {
        files = new DataFiles(dir.toString());
        transactions = new TransactionRepository(files);
    }

    private static TransactionRecord transaction(String id, String amount) {
        TransactionRecord t = new TransactionRecord();
        t.setId(id);
        t.setTypeCode("02");
        t.setDescription("BILL PAYMENT - ONLINE");
        t.setAmount(new BigDecimal(amount));
        return t;
    }

    private void seed(String... ids) {
        ScreenData data = new ScreenData(dir);
        for (String id : ids) {
            data.add(ScreenData.File.TRANSACT, transaction(id, "1.00").encode());
        }
        data.write();
    }

    /** Every transaction on file, by id, as the characters stored. */
    private Map<String, String> onFile() {
        Map<String, String> records = new TreeMap<>();
        DataDump.of(dir).get("TRANSACT").forEach((key, record) -> records.put(
                new String(HexFormat.of().parseHex(key), StandardCharsets.ISO_8859_1),
                new String(HexFormat.of().parseHex(record), StandardCharsets.ISO_8859_1)));
        return records;
    }

    /** The new transaction gets the highest id plus one and is written. */
    @Test
    void theNextIdIsTheHighestPlusOne() {
        seed("0000000000000007", "0000000000000042", "0000000000000019");
        AddNextResult added = transactions.addNext(id -> transaction(id, "-12.34"));
        assertEquals("0000000000000043", added.id());
        assertTrue(added.isAdded());
        assertEquals(new FileResult("STARTBR", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.start());
        assertEquals(new FileResult("READPREV", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.read());
        assertEquals(new FileResult("WRITE", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.write());
        TransactionRecord written = transactions.read("0000000000000043").record();
        assertEquals(new BigDecimal("-12.34"), written.getAmount());
        assertEquals("02", written.getTypeCode());
        assertEquals("0000000000000044", transactions.addNext(id -> transaction(id, "1.00")).id());
    }

    /** On an empty file the read backward ends with ENDFILE and the first id is one. */
    @Test
    void onAnEmptyFileTheFirstIdIsOne() {
        seed();
        AddNextResult added = transactions.addNext(id -> transaction(id, "5.00"));
        assertEquals(new FileResult("STARTBR", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.start());
        assertEquals(new FileResult("READPREV", Dataset.TRANSACT, FileStatus.END_OF_FILE, 20, 90), added.read());
        assertEquals("0000000000000001", added.id());
        assertTrue(added.isAdded());
        assertEquals(FileStatus.NORMAL, transactions.read("0000000000000001").status());
    }

    /**
     * After the highest sixteen-digit id the addition drops the seventeenth digit: the id is all
     * zeros, and the write tells whether that record exists already.
     */
    @Test
    void theIdWrapsAfterSixteenNines() {
        seed("9999999999999998");
        assertEquals("9999999999999999", transactions.addNext(id -> transaction(id, "1.00")).id());
        AddNextResult wrapped = transactions.addNext(id -> transaction(id, "2.00"));
        assertEquals("0000000000000000", wrapped.id());
        assertTrue(wrapped.isAdded());
        AddNextResult again = transactions.addNext(id -> transaction(id, "3.00"));
        assertEquals("0000000000000000", again.id());
        assertFalse(again.isAdded());
        assertEquals(new FileResult("WRITE", Dataset.TRANSACT, FileStatus.DUPLICATE_RECORD, 14, 150), again.write());
        assertEquals(new BigDecimal("2.00"), transactions.read("0000000000000000").record().getAmount());
    }

    /**
     * The id read is moved to a numeric field as characters: its last character is completed to
     * the digit its code in the original's character set ends in, and one is added to that. A
     * (X'C1') and J (X'D1') count as 1, X (X'E7') as 7, I (X'C9') as 9, a space (X'40') as 0.
     */
    @Test
    void aLastCharacterThatIsNoDigitCountsAsTheDigitOfItsCode() {
        Map<String, String> next = new LinkedHashMap<>();
        next.put("999999999999999A", "9999999999999992");
        next.put("999999999999999J", "9999999999999992");
        next.put("999999999999999X", "9999999999999998");
        next.put("999999999999999I", "0000000000000000");
        next.put("999999999999999 ", "9999999999999991");
        next.put("000000000000004-", "0000000000000041");
        for (Map.Entry<String, String> ids : next.entrySet()) {
            seed("0000000000000001", ids.getKey());
            AddNextResult added = transactions.addNext(id -> transaction(id, "1.00"));
            assertEquals(ids.getValue(), added.id(), "after '" + ids.getKey() + "'");
            assertTrue(added.isAdded(), "after '" + ids.getKey() + "'");
            assertEquals(Set.of("0000000000000001", ids.getKey(), ids.getValue()), onFile().keySet());
        }
    }

    /**
     * The id made from a last character that was no digit is a digit id like any other: in the key
     * sequence of the original's file it stands behind the id with the letter, so the add after
     * it gets the id behind it.
     */
    @Test
    void theAddAfterAnIdCompletedFromALetterGetsTheIdBehindIt() {
        seed("999999999999999A");
        assertEquals("9999999999999992", transactions.addNext(id -> transaction(id, "1.00")).id());
        assertEquals("9999999999999993", transactions.addNext(id -> transaction(id, "1.00")).id());
    }

    /**
     * A highest id that is not sixteen digits once its last character is completed is no number:
     * spaces, letters or a mark before the last position, or a last character whose code ends in
     * no digit (a period is X'4B'). The browse and the read are normal, no id is worked out,
     * the record is not asked for and the file stays as it is.
     */
    @Test
    void aHighestIdThatIsNoNumberGivesNoIdAndNothingIsWritten() {
        for (String highest : List.of("9999999999      ", "99999999AB000000", "99999999JS000000", "9999999999999.99",
                "999999999999999.", "1BC             ", "99999999999999 9")) {
            seed("0000000000000001", highest);
            Map<String, String> before = onFile();
            List<String> asked = new ArrayList<>();
            AddNextResult added = transactions.addNext(id -> {
                asked.add(id);
                return transaction(id, "1.00");
            });
            String when = "after '" + highest + "'";
            assertEquals(new FileResult("STARTBR", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.start(), when);
            assertEquals(new FileResult("READPREV", Dataset.TRANSACT, FileStatus.NORMAL, 0, 0), added.read(), when);
            assertNull(added.id(), when);
            assertNull(added.write(), when);
            assertFalse(added.isAdded(), when);
            assertEquals(List.of(), asked, when);
            assertEquals(before, onFile(), when);
            assertEquals(Set.of("0000000000000001", highest), before.keySet(), when);
        }
    }

    /**
     * The record written ends in the twenty unused bytes of the record read backward, whatever
     * the record made for the id holds there, and the add after it hands them on. The record
     * read is left as it was.
     */
    @Test
    void theNewRecordKeepsTheUnusedEndOfTheRecordRead() {
        byte[] highest = transaction("0000000000000042", "1.00").encode();
        System.arraycopy("KEPT-FROM-THE-LAST-1".getBytes(StandardCharsets.ISO_8859_1), 0, highest, 330, 20);
        byte[] lower = transaction("0000000000000007", "1.00").encode();
        System.arraycopy("NOT-THE-HIGHEST-ONE-".getBytes(StandardCharsets.ISO_8859_1), 0, lower, 330, 20);
        new ScreenData(dir).add(ScreenData.File.TRANSACT, highest).add(ScreenData.File.TRANSACT, lower).write();

        assertEquals("0000000000000043", transactions.addNext(id -> transaction(id, "-12.34")).id());
        assertEquals("0000000000000044", transactions.addNext(id -> transaction(id, "2.00")).id());

        Map<String, String> stored = onFile();
        String bodyOfAPayment = "02" + "0000" + " ".repeat(10) + "BILL PAYMENT - ONLINE" + " ".repeat(79);
        String restOfARecord = "000000000" + " ".repeat(178);
        assertEquals("0000000000000043" + bodyOfAPayment + "0000000123M" + restOfARecord + "KEPT-FROM-THE-LAST-1",
                stored.get("0000000000000043"));
        assertEquals("0000000000000044" + bodyOfAPayment + "0000000020{" + restOfARecord + "KEPT-FROM-THE-LAST-1",
                stored.get("0000000000000044"));
        assertEquals(new String(highest, StandardCharsets.ISO_8859_1), stored.get("0000000000000042"));
        assertEquals(new String(lower, StandardCharsets.ISO_8859_1), stored.get("0000000000000007"));
    }

    /** On an empty file no record is read, and the first record ends in spaces, as it was made. */
    @Test
    void theFirstRecordOfAnEmptyFileEndsAsItWasMade() {
        seed();
        assertEquals("0000000000000001", transactions.addNext(id -> transaction(id, "5.00")).id());
        assertEquals("0000000000000001" + "02" + "0000" + " ".repeat(10) + "BILL PAYMENT - ONLINE" + " ".repeat(79)
                + "0000000050{" + "000000000" + " ".repeat(178) + " ".repeat(20),
                onFile().get("0000000000000001"));
    }

    /**
     * The highest id is the last one in the key sequence of the original's file, where letters
     * come before digits: an id of letters does not count as higher than an id of digits.
     */
    @Test
    void theHighestIdIsTheLastInTheKeySequenceOfTheOriginalsFile() {
        seed("0000000000000001", "ABC             ", "abc             ");
        assertEquals("0000000000000002", transactions.addNext(id -> transaction(id, "1.00")).id());
    }

    /** A file that is not there: the browse does not start, no id is worked out, nothing is written. */
    @Test
    void whenTheBrowseDoesNotStartNothingIsWritten() {
        List<String> asked = new ArrayList<>();
        AddNextResult added = transactions.addNext(id -> {
            asked.add(id);
            return transaction(id, "1.00");
        });
        assertEquals(new FileResult("STARTBR", Dataset.TRANSACT, FileStatus.NOT_OPEN, 19, 60), added.start());
        assertNull(added.read());
        assertNull(added.id());
        assertNull(added.write());
        assertFalse(added.isAdded());
        assertEquals(List.of(), asked);
    }

    /** A write that fails is told with its response values; the id is the one that was tried. */
    @Test
    void aFailedWriteIsReported() {
        seed("0000000000000005");
        AddNextResult added = transactions.addNext(id -> {
            try {
                Files.writeString(dir.resolve("transact.sqlite"), "this is not a database");
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return transaction(id, "1.00");
        });
        assertEquals("0000000000000006", added.id());
        assertEquals(new FileResult("WRITE", Dataset.TRANSACT, FileStatus.IO_ERROR, 17, 120), added.write());
        assertFalse(added.isAdded());
    }

    /** Many requests adding at the same time each get their own id: none is given twice, none is skipped. */
    @Test
    void concurrentAddsGetDistinctIds() throws Exception {
        seed("0000000000000100");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<AddNextResult>> adds = new ArrayList<>();
            for (int i = 0; i < 24; i++) {
                adds.add(pool.submit(() -> transactions.addNext(id -> transaction(id, "1.00"))));
            }
            TreeSet<String> ids = new TreeSet<>();
            for (Future<AddNextResult> add : adds) {
                AddNextResult added = add.get(60, TimeUnit.SECONDS);
                assertTrue(added.isAdded(), "added " + added);
                ids.add(added.id());
            }
            assertEquals(24, ids.size());
            assertEquals("0000000000000101", ids.first());
            assertEquals("0000000000000124", ids.last());
            assertEquals(25, DataDump.of(dir).get("TRANSACT").size());
        } finally {
            pool.shutdownNow();
        }
    }

    /** Inside a unit of work the add is part of it: a rollback takes the transaction away again. */
    @Test
    void anAddInsideAUnitOfWorkIsRolledBackWithIt() {
        seed("0000000000000005");
        String id = files.unitOfWork(unit -> {
            AddNextResult added = transactions.addNext(next -> transaction(next, "1.00"));
            assertTrue(added.isAdded());
            unit.rollback();
            return added.id();
        });
        assertEquals("0000000000000006", id);
        assertEquals(FileStatus.NOT_FOUND, transactions.read("0000000000000006").status());
        assertEquals("0000000000000006", transactions.addNext(next -> transaction(next, "1.00")).id());
    }
}
