package carddemo.web.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.ScreenData;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.records.UserRecord;
import carddemo.web.screen.Message;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The record files: every request answers with the condition the original programs test, on
 * files written the way the screen tests write their fixtures.
 */
class RecordFileTest {

    @TempDir
    Path dir;

    private DataFiles files;
    private UserRepository users;
    private CardRepository cards;
    private CardCrossReferenceRepository xrefs;

    @BeforeEach
    void open() {
        files = new DataFiles(dir.toString());
        users = new UserRepository(files);
        cards = new CardRepository(files);
        xrefs = new CardCrossReferenceRepository(files);
    }

    private static UserRecord user(String id, String type) {
        UserRecord u = new UserRecord();
        u.setId(id);
        u.setFirstName("First " + id);
        u.setLastName("Last");
        u.setPassword("PASSWORD");
        u.setType(type);
        return u;
    }

    private static CardRecord card(String number, String account) {
        CardRecord c = new CardRecord();
        c.setNumber(number);
        c.setAccountId(account);
        c.setCvvCode("123");
        c.setEmbossedName("Name " + number);
        c.setExpirationDate(new StoredDate("2026-12-31"));
        c.setActiveStatus("Y");
        return c;
    }

    private void seedUsers(String... ids) {
        ScreenData data = new ScreenData(dir);
        for (String id : ids) {
            data.add(ScreenData.File.USRSEC, user(id, "U").encode());
        }
        data.write();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(20, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static boolean awaitBriefly(CountDownLatch latch) {
        try {
            return latch.await(400, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static List<String> ids(Page<UserRecord> page) {
        return page.rows().stream().map(u -> u.getId().strip()).toList();
    }

    /** The ids of the users on file now, in key sequence. */
    private List<String> userIds() {
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            return ids(browse.pageForward(100, u -> true));
        }
    }

    /** A record written as a fixture is read with every field in place; a missing key is NOTFND. */
    @Test
    void readFindsAFixtureRecordOrAnswersNotFound() {
        seedUsers("USER0001", "USER0002");
        ReadResult<UserRecord> found = users.read("USER0002");
        assertEquals(FileStatus.NORMAL, found.status());
        assertEquals("USER0002", found.record().getId());
        assertEquals("First USER0002      ", found.record().getFirstName());
        assertEquals("PASSWORD", found.record().getPassword());
        assertEquals("U", found.record().getType());
        ReadResult<UserRecord> missing = users.read("NOBODY");
        assertEquals(FileStatus.NOT_FOUND, missing.status());
        assertFalse(missing.found());
        assertNull(missing.record());
    }

    /** WRITE adds a record and answers DUPREC for a key that exists, leaving the record as it was. */
    @Test
    void writeAddsOrAnswersDuplicate() {
        seedUsers("USER0001");
        assertEquals(FileStatus.NORMAL, users.write(user("USER0002", "A")).status());
        assertEquals("A", users.read("USER0002").record().getType());
        assertEquals(FileStatus.DUPLICATE_RECORD, users.write(user("USER0002", "U")).status());
        assertEquals("A", users.read("USER0002").record().getType());
    }

    /** Inside a unit of work, a record read for update is rewritten; the rewrite is allowed once. */
    @Test
    void rewriteReplacesARecordReadForUpdate() {
        seedUsers("USER0001");
        FileResult rewritten = files.unitOfWork(unit -> {
            UserRecord changed = users.readForUpdate("USER0001").record();
            changed.setLastName("Changed");
            assertEquals(FileStatus.NORMAL, users.rewrite(changed).status());
            return users.rewrite(changed);
        });
        assertEquals("Changed             ", users.read("USER0001").record().getLastName());
        assertEquals(FileStatus.INVALID_REQUEST, rewritten.status(), "a second REWRITE needs a new READ UPDATE");
    }

    /** A REWRITE without READ UPDATE, outside a unit of work, or with another key is INVREQ and changes nothing. */
    @Test
    void rewriteWithoutReadForUpdateIsRefused() {
        seedUsers("USER0001", "USER0002");
        UserRecord read = users.read("USER0001").record();
        read.setLastName("Changed");
        FileResult outside = users.rewrite(read);
        assertEquals(FileStatus.INVALID_REQUEST, outside.status());
        assertEquals(16, outside.answerCode());
        assertEquals(30, outside.reasonCode());
        assertEquals("REWRITE", outside.request());
        assertEquals(Dataset.USRSEC, outside.file());
        UserRecord forUpdateOutside = users.readForUpdate("USER0001").record();
        forUpdateOutside.setLastName("Changed");
        assertEquals(FileStatus.INVALID_REQUEST, users.rewrite(forUpdateOutside).status(), "nothing is held outside a unit of work");
        FileResult plainRead = files.unitOfWork(unit -> users.rewrite(read));
        assertEquals(FileStatus.INVALID_REQUEST, plainRead.status());
        FileResult otherKey = files.unitOfWork(unit -> {
            UserRecord one = users.readForUpdate("USER0001").record();
            one.setId("USER0002");
            one.setLastName("Changed");
            return users.rewrite(one);
        });
        assertEquals(FileStatus.INVALID_REQUEST, otherKey.status());
        assertEquals("Last                ", users.read("USER0001").record().getLastName());
        assertEquals("Last                ", users.read("USER0002").record().getLastName());
    }

    /** A record that vanishes between the read for update and the rewrite: the rewrite is NOTFND. */
    @Test
    void rewriteOfAVanishedRecordIsNotFound() {
        seedUsers("USER0001");
        FileResult rewritten = files.unitOfWork(unit -> {
            UserRecord held = users.readForUpdate("USER0001").record();
            seedUsers();
            return users.rewrite(held);
        });
        assertEquals(FileStatus.NOT_FOUND, rewritten.status());
        assertEquals(80, rewritten.reasonCode());
        assertEquals(FileStatus.NOT_FOUND, files.unitOfWork(unit -> users.readForUpdate("USER0001")).status());
    }

    /** DELETE removes the record and answers NOTFND the second time. */
    @Test
    void deleteRemovesOrAnswersNotFound() {
        seedUsers("USER0001", "USER0002");
        assertEquals(FileStatus.NORMAL, users.delete("USER0001").status());
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0001").status());
        assertEquals(FileStatus.NOT_FOUND, users.delete("USER0001").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0002").status());
    }

    /**
     * A DELETE that names no key deletes the record the unit of work read for update, once: a
     * second one finds nothing held. Of two records read for update it deletes the one read
     * last, and then the other.
     */
    @Test
    void deleteWithoutAKeyRemovesTheRecordReadForUpdate() {
        seedUsers("USER0001", "USER0002", "USER0003");
        List<FileResult> results = files.unitOfWork(unit -> {
            assertEquals(FileStatus.NORMAL, users.readForUpdate("USER0002").status());
            return List.of(users.delete(), users.delete());
        });
        assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), results.get(0));
        assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 31), results.get(1));
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0002").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0001").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0003").status());

        seedUsers("USER0001", "USER0002", "USER0003");
        files.unitOfWork(unit -> {
            users.readForUpdate("USER0003");
            users.readForUpdate("USER0001");
            assertEquals(FileStatus.NORMAL, users.delete().status());
            assertEquals(FileStatus.NOT_FOUND, users.read("USER0001").status(), "the record read last goes first");
            assertEquals(FileStatus.NORMAL, users.read("USER0003").status());
            assertEquals(FileStatus.NORMAL, users.delete().status());
            assertEquals(FileStatus.NOT_FOUND, users.read("USER0003").status());
            assertEquals(FileStatus.INVALID_REQUEST, users.delete().status());
            return null;
        });
        assertEquals(FileStatus.NORMAL, users.read("USER0002").status());
    }

    /**
     * A DELETE that names no key and finds no record read for update is INVREQ with RESP2 31 and
     * deletes nothing: outside a unit of work, after a plain read, after a read for update that
     * did not find its record, after the record was rewritten or deleted by key, and for a
     * record held on another file. It is INVREQ, not NOTOPEN, when the file is not there.
     */
    @Test
    void deleteWithoutAKeyAndWithoutReadForUpdateIsRefused() {
        seedUsers("USER0001", "USER0002");
        FileResult refused = new FileResult("DELETE", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 31);
        assertEquals(refused, users.delete(), "no unit of work");
        users.readForUpdate("USER0001");
        assertEquals(refused, users.delete(), "nothing is held outside a unit of work");
        assertEquals(refused, files.unitOfWork(unit -> users.delete()), "nothing read");
        assertEquals(refused, files.unitOfWork(unit -> {
            users.read("USER0001");
            return users.delete();
        }), "a plain read");
        assertEquals(refused, files.unitOfWork(unit -> {
            assertEquals(FileStatus.NOT_FOUND, users.readForUpdate("NOBODY").status());
            return users.delete();
        }), "a read for update that found nothing");
        assertEquals(refused, files.unitOfWork(unit -> {
            UserRecord held = users.readForUpdate("USER0001").record();
            assertEquals(FileStatus.NORMAL, users.rewrite(held).status());
            return users.delete();
        }), "rewritten since");
        assertEquals(List.of("USER0001", "USER0002"), userIds());
        assertEquals(refused, files.unitOfWork(unit -> {
            users.readForUpdate("USER0002");
            unit.rollback();
            return users.delete();
        }), "a rollback releases what was read for update");
        assertEquals(refused, files.unitOfWork(unit -> {
            users.readForUpdate("USER0002");
            assertEquals(FileStatus.NORMAL, users.delete("USER0002").status());
            return users.delete();
        }), "deleted by key since");
        assertEquals(FileStatus.NORMAL, users.read("USER0001").status());

        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.USRSEC, user("USER0001", "U").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.write();
        FileResult otherFile = files.unitOfWork(unit -> {
            assertEquals(FileStatus.NORMAL, cards.readForUpdate("4000000000000001").status());
            return users.delete();
        });
        assertEquals(refused, otherFile, "a record held on another file");
        assertEquals(FileStatus.NORMAL, cards.read("4000000000000001").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0001").status());
    }

    /**
     * The delete that follows a read whatever the read answered, as the user delete program
     * issues it: with the file not there the read is NOTOPEN and the delete INVREQ, and no file
     * is created by asking. A record held that is gone from the file is NOTFND.
     */
    @Test
    void deleteWithoutAKeyOnAFileThatIsNotThereOrLostTheRecord() {
        List<FileResult> missing = files.unitOfWork(unit -> List.of(users.readForUpdate("USER0001").result(), users.delete()));
        assertEquals(new FileResult("READ", Dataset.USRSEC, FileStatus.NOT_OPEN, 19, 60), missing.get(0));
        assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 31), missing.get(1));
        assertFalse(Files.exists(dir.resolve("usrsec.sqlite")));

        seedUsers("USER0001");
        FileResult gone = files.unitOfWork(unit -> {
            users.readForUpdate("USER0001");
            seedUsers();
            return users.delete();
        });
        assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), gone);
    }

    /** A record deleted without a key comes back when the unit of work is rolled back. */
    @Test
    void rollbackUndoesADeleteWithoutAKey() {
        seedUsers("USER0001", "USER0002");
        files.unitOfWork(unit -> {
            users.readForUpdate("USER0001");
            assertEquals(FileStatus.NORMAL, users.delete().status());
            unit.rollback();
            return null;
        });
        assertEquals("First USER0001      ", users.read("USER0001").record().getFirstName());
        assertEquals(List.of("USER0001", "USER0002"), userIds());
    }

    /** A file that is not there answers NOTOPEN to every request and is not created by asking. */
    @Test
    void aMissingFileAnswersNotOpen() {
        assertEquals(FileStatus.NOT_OPEN, users.read("USER0001").status());
        assertEquals(60, users.read("USER0001").result().reasonCode());
        assertEquals(FileStatus.NOT_OPEN, users.write(user("USER0001", "U")).status());
        assertEquals(FileStatus.NOT_OPEN, users.rewrite(user("USER0001", "U")).status());
        assertEquals(FileStatus.NOT_OPEN, users.delete("USER0001").status());
        try (Browse<UserRecord> browse = users.browse("USER0001")) {
            assertEquals(FileStatus.NOT_OPEN, browse.status());
            assertEquals(FileStatus.NOT_OPEN, browse.next().status());
            assertEquals(FileStatus.NOT_OPEN, browse.previous().status());
            assertEquals(FileStatus.NOT_OPEN, browse.pageForward(10, u -> true).status());
        }
        assertFalse(Files.exists(dir.resolve("usrsec.sqlite")));
    }

    /** A file that is not a record file answers IOERR, never an exception. */
    @Test
    void aDamagedFileAnswersAnErrorCondition() throws Exception {
        Files.writeString(dir.resolve("usrsec.sqlite"), "this is not a database");
        assertEquals(FileStatus.IO_ERROR, users.read("USER0001").status());
        assertEquals(FileStatus.IO_ERROR, users.write(user("USER0001", "U")).status());
        try (Browse<UserRecord> browse = users.browse("USER0001")) {
            assertEquals(FileStatus.IO_ERROR, browse.status());
        }
    }

    /** Every result carries the request, the file, and the RESP and RESP2 values of its condition. */
    @Test
    void resultsCarryTheirResponseValues() {
        seedUsers("USER0001");
        FileResult normal = users.read("USER0001").result();
        assertEquals(new FileResult("READ", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), normal);
        assertTrue(normal.isNormal());
        assertEquals(0, normal.answerCode());
        assertEquals(new FileResult("READ", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), users.read("NOBODY").result());
        assertEquals(13, users.read("NOBODY").result().answerCode());
        assertEquals(new FileResult("WRITE", Dataset.USRSEC, FileStatus.DUPLICATE_RECORD, 14, 150), users.write(user("USER0001", "U")));
        assertEquals(14, users.write(user("USER0001", "U")).answerCode());
        assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), users.delete("NOBODY"));
        try (Browse<UserRecord> browse = users.browse("USER0001")) {
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), browse.start());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), browse.next().result());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.END_OF_FILE, 20, 90), browse.next().result());
        }
        try (Browse<UserRecord> browse = users.browse("USER0000")) {
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.previous().result());
        }
        try (Browse<UserRecord> browse = users.browse("USER0009")) {
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.start());
        }
    }

    /**
     * Each way a file request can fail gives the whole message the account and card programs
     * show for it, with the response values of that request.
     */
    @Test
    void everyFailureHasItsCompleteFileErrorMessage() throws Exception {
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000002", "00000000007").encode());
        data.write();
        assertEquals("File Error: READ     on CARDDAT   returned RESP 000000013 ,RESP2 000000080",
                Message.fileError("READ", "CARDDAT", cards.read("4000000000000009").result()).text());
        assertEquals("File Error: READ     on CARDAIX   returned RESP 000000015 ,RESP2 000000140",
                Message.fileError("READ", "CARDAIX", cards.readByAccount("00000000007").result()).text());
        assertEquals("File Error: WRITE    on CARDDAT   returned RESP 000000014 ,RESP2 000000150",
                Message.fileError("WRITE", "CARDDAT", cards.write(card("4000000000000001", "00000000007"))).text());
        assertEquals("File Error: REWRITE  on CARDDAT   returned RESP 000000016 ,RESP2 000000030",
                Message.fileError("REWRITE", "CARDDAT", cards.rewrite(card("4000000000000001", "00000000007"))).text());
        try (Browse<CardRecord> browse = cards.browse("4000000000000002")) {
            browse.next();
            assertEquals("File Error: READ     on CARDDAT   returned RESP 000000020 ,RESP2 000000090",
                    Message.fileError("READ", "CARDDAT", browse.next().result()).text());
        }
        FileResult damagedAfterLock = files.unitOfWork(unit -> {
            CardRecord held = cards.readForUpdate("4000000000000001").record();
            try {
                Files.writeString(dir.resolve("carddat.sqlite"), "this is not a database");
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return cards.rewrite(held);
        });
        assertEquals("File Error: REWRITE  on CARDDAT   returned RESP 000000017 ,RESP2 000000120",
                Message.fileError("REWRITE", "CARDDAT", damagedAfterLock).text());
        assertEquals("File Error: READ     on CARDDAT   returned RESP 000000017 ,RESP2 000000120",
                Message.fileError("READ", "CARDDAT", cards.readForUpdate("4000000000000001").result()).text());
        Files.delete(dir.resolve("carddat.sqlite"));
        assertEquals("File Error: READ     on CARDDAT   returned RESP 000000019 ,RESP2 000000060",
                Message.fileError("READ", "CARDDAT", cards.readForUpdate("4000000000000001").result()).text());
    }

    /**
     * A file that another program holds locked answers RECORDBUSY, response 101, which is none of
     * the conditions the programs name: it is their WHEN OTHER, with its own numbers in the message.
     */
    @Test
    void aFileInUseElsewhereAnswersRecordBusy() throws Exception {
        seedUsers("USER0001");
        try (Connection other = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("usrsec.sqlite"));
                Statement statement = other.createStatement()) {
            statement.execute("BEGIN EXCLUSIVE");
            FileResult read = users.read("USER0001").result();
            assertEquals(new FileResult("READ", Dataset.USRSEC, FileStatus.OTHER, 101, 0), read);
            assertEquals("File Error: READ     on USRSEC    returned RESP 000000101 ,RESP2 000000000",
                    Message.fileError("READ", "USRSEC", read).text());
            FileResult written = users.write(user("USER0002", "U"));
            assertEquals(101, written.answerCode());
            assertEquals(FileStatus.OTHER, written.status());
            assertEquals("File Error: WRITE    on USRSEC    returned RESP 000000101 ,RESP2 000000000",
                    Message.fileError("WRITE", "USRSEC", written).text());
            SaveResult<UserRecord> save = users.save(users.fetched(user("USER0001", "U")), "USER0001",
                    (then, now) -> true, now -> now);
            assertEquals(SaveResult.Outcome.COULD_NOT_READ, save.outcome());
            assertEquals(101, save.file().answerCode());
            try (Browse<UserRecord> browse = users.browse("USER0001")) {
                assertEquals(101, browse.start().answerCode());
                assertEquals(101, browse.next().result().answerCode());
            }
            statement.execute("ROLLBACK");
        }
        assertEquals(FileStatus.NORMAL, users.read("USER0001").status());
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0002").status());
    }

    /** A file that may not be written answers INVREQ with RESP2 20 to a write and to a delete, and still reads. */
    @Test
    void aFileThatMayNotBeWrittenRefusesChanges() throws Exception {
        seedUsers("USER0001");
        Path file = dir.resolve("usrsec.sqlite");
        assertTrue(file.toFile().setReadOnly());
        assertTrue(dir.toFile().setReadOnly());
        try {
            FileResult written = users.write(user("USER0002", "U"));
            assertEquals(new FileResult("WRITE", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 20), written);
            FileResult deleted = files.unitOfWork(unit -> {
                assertEquals(FileStatus.NORMAL, users.readForUpdate("USER0001").status());
                return users.delete();
            });
            assertEquals(new FileResult("DELETE", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 20), deleted,
                    "the delete of a record that was read for update");
            assertEquals("File Error: WRITE    on USRSEC    returned RESP 000000016 ,RESP2 000000020",
                    Message.fileError("WRITE", "USRSEC", written).text());
        } finally {
            assertTrue(dir.toFile().setWritable(true));
            assertTrue(file.toFile().setWritable(true));
        }
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0002").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0001").status());
    }

    /**
     * What went wrong in the record store decides the response values: a store that is in use,
     * read-only, full, not to be opened, or damaged each has its own.
     */
    @Test
    void everyKindOfFailureHasItsOwnResponseValues() {
        assertEquals(new FileResult("READ", Dataset.CARDDAT, FileStatus.OTHER, 101, 0),
                FileResult.failed("READ", Dataset.CARDDAT, new IllegalStateException(new SQLException("busy", null, 5))));
        assertEquals(new FileResult("READ", Dataset.CARDDAT, FileStatus.OTHER, 101, 0),
                FileResult.failed("READ", Dataset.CARDDAT, new SQLException("locked", null, 6)));
        assertEquals(new FileResult("WRITE", Dataset.TRANSACT, FileStatus.OTHER, 18, 100),
                FileResult.failed("WRITE", Dataset.TRANSACT, new IllegalStateException(new SQLException("full", null, 13))));
        assertEquals("File Error: WRITE    on TRANSACT  returned RESP 000000018 ,RESP2 000000100", Message.fileError("WRITE",
                "TRANSACT", FileResult.failed("WRITE", Dataset.TRANSACT, new SQLException("full", null, 13))).text());
        assertEquals(new FileResult("REWRITE", Dataset.ACCTDAT, FileStatus.INVALID_REQUEST, 16, 20),
                FileResult.failed("REWRITE", Dataset.ACCTDAT, new SQLException("readonly", null, 8)));
        assertEquals(new FileResult("REWRITE", Dataset.ACCTDAT, FileStatus.INVALID_REQUEST, 16, 20),
                FileResult.failed("REWRITE", Dataset.ACCTDAT, new SQLException("readonly rollback", null, 776)));
        assertEquals(new FileResult("READ", Dataset.ACCTDAT, FileStatus.NOT_OPEN, 19, 60),
                FileResult.failed("READ", Dataset.ACCTDAT, new SQLException("cannot open", null, 14)));
        assertEquals(new FileResult("READ", Dataset.ACCTDAT, FileStatus.IO_ERROR, 17, 120),
                FileResult.failed("READ", Dataset.ACCTDAT, new SQLException("not a database", null, 26)));
        assertEquals(new FileResult("READ", Dataset.ACCTDAT, FileStatus.IO_ERROR, 17, 120),
                FileResult.failed("READ", Dataset.ACCTDAT, new IllegalStateException("anything else")));
        FileResult unnamed = FileResult.of("READ", Dataset.CUSTDAT, 84, 50);
        assertEquals(FileStatus.OTHER, unnamed.status());
        assertEquals("File Error: READ     on CUSTDAT   returned RESP 000000084 ,RESP2 000000050",
                Message.fileError("READ", "CUSTDAT", unnamed).text());
    }

    /**
     * A request that reads while another request's unit of work is running waits for its end: it
     * does not see a change that is then rolled back.
     */
    @Test
    void aReaderDoesNotSeeWorkThatIsRolledBack() throws Exception {
        seedUsers("USER0001");
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch readerDone = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<Boolean> writer = pool.submit(() -> files.unitOfWork(unit -> {
                UserRecord held = users.readForUpdate("USER0001").record();
                held.setLastName("Uncommitted");
                assertEquals(FileStatus.NORMAL, users.rewrite(held).status());
                assertEquals("Uncommitted", users.read("USER0001").record().getLastName().strip(), "its own work it sees");
                written.countDown();
                boolean readerGotThrough = awaitBriefly(readerDone);
                unit.rollback();
                return readerGotThrough;
            }));
            Future<String> reader = pool.submit(() -> {
                await(written);
                String seen = users.read("USER0001").record().getLastName().strip();
                readerDone.countDown();
                return seen;
            });
            Future<String> browser = pool.submit(() -> {
                await(written);
                try (Browse<UserRecord> browse = users.browse("USER0001")) {
                    return browse.next().record().getLastName().strip();
                }
            });
            assertFalse(writer.get(20, TimeUnit.SECONDS), "a read went through while the unit of work was running");
            assertEquals("Last", reader.get(20, TimeUnit.SECONDS));
            assertEquals("Last", browser.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    /** Work on two files is seen by another request whole or not at all, never one file changed and the other not. */
    @Test
    void aReaderNeverSeesTwoFileWorkHalfDone() throws Exception {
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.USRSEC, user("USER0001", "U").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.write();
        CountDownLatch firstFileChanged = new CountDownLatch(1);
        CountDownLatch readerDone = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> writer = pool.submit(() -> files.unitOfWork(unit -> {
                UserRecord user = users.readForUpdate("USER0001").record();
                CardRecord card = cards.readForUpdate("4000000000000001").record();
                user.setLastName("Both");
                assertEquals(FileStatus.NORMAL, users.rewrite(user).status());
                firstFileChanged.countDown();
                boolean readerGotThrough = awaitBriefly(readerDone);
                card.setEmbossedName("Both");
                assertEquals(FileStatus.NORMAL, cards.rewrite(card).status());
                return readerGotThrough;
            }));
            Future<List<String>> reader = pool.submit(() -> {
                await(firstFileChanged);
                List<String> seen = List.of(users.read("USER0001").record().getLastName().strip(),
                        cards.read("4000000000000001").record().getEmbossedName().strip());
                readerDone.countDown();
                return seen;
            });
            assertFalse(writer.get(20, TimeUnit.SECONDS), "a read went through between the two files");
            assertEquals(List.of("Both", "Both"), reader.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Two saves of the same record at the same time: the second waits until the first is done,
     * then reads what the first wrote, so it cannot write over it unknowingly.
     */
    @Test
    void competingSavesDoNotOverwriteEachOther() throws Exception {
        seedUsers("USER0001");
        CountDownLatch firstHasRead = new CountDownLatch(1);
        CountDownLatch secondIsWaiting = new CountDownLatch(1);
        CountDownLatch secondHasRead = new CountDownLatch(1);
        List<String> seenBySecond = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<FileResult> first = pool.submit(() -> files.unitOfWork(unit -> {
                UserRecord held = users.readForUpdate("USER0001").record();
                firstHasRead.countDown();
                await(secondIsWaiting);
                assertFalse(awaitBriefly(secondHasRead), "the second save read the record while the first held it");
                held.setLastName("First");
                return users.rewrite(held);
            }));
            Future<SaveResult<UserRecord>> second = pool.submit(() -> {
                await(firstHasRead);
                FetchedRecord shown = users.fetched(user("USER0001", "U"));
                secondIsWaiting.countDown();
                return users.save(shown, "USER0001", (then, now) -> {
                    secondHasRead.countDown();
                    seenBySecond.add(now.getLastName().strip());
                    return then.getLastName().equals(now.getLastName());
                }, now -> {
                    now.setLastName("Second");
                    return now;
                });
            });
            assertEquals(FileStatus.NORMAL, first.get(20, TimeUnit.SECONDS).status());
            SaveResult<UserRecord> refused = second.get(20, TimeUnit.SECONDS);
            assertEquals(SaveResult.Outcome.CHANGED, refused.outcome());
            assertEquals("First", refused.record().getLastName().strip());
            assertEquals(List.of("First"), seenBySecond);
            assertEquals("First", users.read("USER0001").record().getLastName().strip());
        } finally {
            pool.shutdownNow();
        }
    }

    /** While a unit of work runs, a single write from another request waits for its end. */
    @Test
    void aWriteWaitsForARunningUnitOfWork() throws Exception {
        seedUsers("USER0001");
        CountDownLatch unitRunning = new CountDownLatch(1);
        CountDownLatch writeDone = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> unit = pool.submit(() -> files.unitOfWork(work -> {
                unitRunning.countDown();
                return awaitBriefly(writeDone);
            }));
            Future<FileResult> write = pool.submit(() -> {
                await(unitRunning);
                FileResult written = users.write(user("USER0002", "U"));
                writeDone.countDown();
                return written;
            });
            assertFalse(unit.get(20, TimeUnit.SECONDS), "the write went through inside another unit of work");
            assertEquals(FileStatus.NORMAL, write.get(20, TimeUnit.SECONDS).status());
        } finally {
            pool.shutdownNow();
        }
    }

    /** SYNCPOINT ROLLBACK undoes the writes, rewrites and deletes of the unit of work, in every file. */
    @Test
    void rollbackUndoesEveryChangeOfTheUnitOfWork() {
        seedUsers("USER0001", "USER0002");
        ScreenData more = new ScreenData(dir);
        more.add(ScreenData.File.USRSEC, user("USER0001", "U").encode()).add(ScreenData.File.USRSEC, user("USER0002", "U").encode());
        more.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        more.write();
        Map<String, Map<String, String>> before = DataDump.of(dir);
        FileResult second = files.unitOfWork(unit -> {
            UserRecord one = users.readForUpdate("USER0001").record();
            CardRecord card = cards.readForUpdate("4000000000000001").record();
            one.setLastName("Changed");
            card.setEmbossedName("Changed");
            assertEquals(FileStatus.NORMAL, users.rewrite(one).status());
            assertEquals(FileStatus.NORMAL, cards.rewrite(card).status());
            assertEquals(FileStatus.NORMAL, users.write(user("USER0003", "U")).status());
            assertEquals(FileStatus.NORMAL, users.delete("USER0002").status());
            FileResult failed = cards.rewrite(card);
            unit.rollback();
            return failed;
        });
        assertEquals(FileStatus.INVALID_REQUEST, second.status());
        assertEquals(before, DataDump.of(dir));
    }

    /** Without a rollback the changes of a unit of work stay, also when a later request in it failed. */
    @Test
    void withoutRollbackEarlierChangesStay() {
        seedUsers("USER0001");
        files.unitOfWork(unit -> {
            assertEquals(FileStatus.NORMAL, users.write(user("USER0002", "U")).status());
            return users.rewrite(user("USER0001", "A"));
        });
        assertEquals(FileStatus.NORMAL, users.read("USER0002").status());
        assertEquals("U", users.read("USER0001").record().getType());
    }

    /** A unit of work that ends with an exception leaves nothing changed. */
    @Test
    void anExceptionRollsTheUnitOfWorkBack() {
        seedUsers("USER0001");
        assertThrows(IllegalStateException.class, () -> files.unitOfWork(unit -> {
            users.write(user("USER0002", "U"));
            throw new IllegalStateException("unexpected");
        }));
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0002").status());
        assertEquals(FileStatus.NORMAL, users.write(user("USER0002", "U")).status(), "the files are free again");
    }

    /** A save rewrites the fetched record with the change applied to it as it is now. */
    @Test
    void saveRewritesTheFetchedRecord() {
        seedUsers("USER0001", "USER0002");
        FetchedRecord fetched = users.fetched(users.read("USER0001").record());
        assertEquals("USER0001", fetched.key());
        assertEquals("First USER0001      ", users.decoded(fetched).getFirstName());
        SaveResult<UserRecord> saved = users.save(fetched, "USER0001", (then, now) -> true, now -> {
            now.setFirstName("Changed");
            return now;
        });
        assertEquals(SaveResult.Outcome.DONE, saved.outcome());
        assertEquals(new FileResult("REWRITE", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), saved.file());
        assertEquals("Changed", users.read("USER0001").record().getFirstName().strip());
        assertEquals("First USER0002", users.read("USER0002").record().getFirstName().strip());
    }

    /** A save without a fetched record, or for another key than the one fetched, writes nothing. */
    @Test
    void saveForAnotherKeyOrWithoutFetchedRecordIsRefused() {
        seedUsers("USER0001", "USER0002");
        Map<String, Map<String, String>> before = DataDump.of(dir);
        FetchedRecord fetched = users.fetched(users.read("USER0001").record());
        SaveResult<UserRecord> otherKey = users.save(fetched, "USER0002", (then, now) -> true, now -> {
            now.setFirstName("Changed");
            return now;
        });
        assertEquals(SaveResult.Outcome.KEY_DIFFERS, otherKey.outcome());
        assertNull(otherKey.file());
        SaveResult<UserRecord> nothing = users.save(null, "USER0001", (then, now) -> true, now -> {
            now.setFirstName("Changed");
            return now;
        });
        assertEquals(SaveResult.Outcome.NOTHING_FETCHED, nothing.outcome());
        assertEquals(SaveResult.Outcome.KEY_DIFFERS, remove(fetched, "USER0002", (then, now) -> true).outcome());
        assertEquals(SaveResult.Outcome.NOTHING_FETCHED, remove(null, "USER0001", (then, now) -> true).outcome());
        assertEquals(before, DataDump.of(dir));
        assertEquals(SaveResult.Outcome.DONE, users.save(fetched, "USER0001  ", (then, now) -> true, now -> now).outcome(),
                "the key on the page is compared as the file compares keys, padded to its length");
    }

    /** A save of a record that someone else changed since it was shown writes nothing and returns it as it is now. */
    @Test
    void saveOfARecordChangedMeanwhileIsRefused() {
        seedUsers("USER0001");
        FetchedRecord fetched = users.fetched(users.read("USER0001").record());
        files.unitOfWork(unit -> {
            UserRecord other = users.readForUpdate("USER0001").record();
            other.setLastName("Someone else");
            return users.rewrite(other);
        });
        SaveResult<UserRecord> stale = users.save(fetched, "USER0001",
                (then, now) -> then.getLastName().equals(now.getLastName()), now -> {
                    now.setFirstName("Mine");
                    return now;
                });
        assertEquals(SaveResult.Outcome.CHANGED, stale.outcome());
        assertEquals("Someone else", stale.record().getLastName().strip());
        assertEquals("First USER0001", users.read("USER0001").record().getFirstName().strip());
    }

    /** A save of a record that is gone, or on a file that cannot be read, tells which request failed and how. */
    @Test
    void saveOfAVanishedRecordOrOnADamagedFile() throws Exception {
        seedUsers("USER0001");
        FetchedRecord fetched = users.fetched(users.read("USER0001").record());
        seedUsers();
        SaveResult<UserRecord> gone = users.save(fetched, "USER0001", (then, now) -> true, now -> now);
        assertEquals(SaveResult.Outcome.COULD_NOT_READ, gone.outcome());
        assertEquals(new FileResult("READ", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), gone.file());
        seedUsers("USER0001");
        SaveResult<UserRecord> failed = users.save(fetched, "USER0001", (then, now) -> true, now -> {
            try {
                Files.writeString(dir.resolve("usrsec.sqlite"), "this is not a database");
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return now;
        });
        assertEquals(SaveResult.Outcome.WRITE_FAILED, failed.outcome());
        assertEquals(new FileResult("REWRITE", Dataset.USRSEC, FileStatus.IO_ERROR, 17, 120), failed.file());
    }

    /**
     * Deletes the record a page shows, with the checks of {@link RecordFile#save}: nothing is
     * deleted when the page carried no fetched record, when the key on the page is not the key
     * that was fetched, when the record cannot be read, or when it is no longer what the page
     * showed. The read for update, the comparison and the delete are one unit of work.
     */
    private SaveResult<UserRecord> remove(FetchedRecord fetched, String keyOnPage,
            BiPredicate<UserRecord, UserRecord> unchanged) {
        if (fetched == null) {
            return new SaveResult<>(SaveResult.Outcome.NOTHING_FETCHED, null, null);
        }
        int keyLength = Dataset.USRSEC.keyLength();
        if (!RecordCodec.text(keyOnPage, keyLength).equals(RecordCodec.text(fetched.key(), keyLength))) {
            return new SaveResult<>(SaveResult.Outcome.KEY_DIFFERS, null, null);
        }
        return files.unitOfWork(unit -> {
            ReadResult<UserRecord> now = users.readForUpdate(fetched.key());
            if (!now.found()) {
                return new SaveResult<>(SaveResult.Outcome.COULD_NOT_READ, now.result(), null);
            }
            if (!unchanged.test(users.decoded(fetched), now.record())) {
                return new SaveResult<>(SaveResult.Outcome.CHANGED, now.result(), now.record());
            }
            FileResult deleted = users.delete(fetched.key());
            return new SaveResult<>(deleted.isNormal() ? SaveResult.Outcome.DONE : SaveResult.Outcome.WRITE_FAILED,
                    deleted, now.record());
        });
    }

    /** A remove deletes the fetched record, and only that one. */
    @Test
    void removeDeletesTheFetchedRecord() {
        seedUsers("USER0001", "USER0002");
        FetchedRecord fetched = users.fetched(users.read("USER0001").record());
        SaveResult<UserRecord> removed = remove(fetched, "USER0001", (then, now) -> true);
        assertEquals(SaveResult.Outcome.DONE, removed.outcome());
        assertEquals("DELETE", removed.file().request());
        assertEquals(FileStatus.NOT_FOUND, users.read("USER0001").status());
        assertEquals(FileStatus.NORMAL, users.read("USER0002").status());
        assertEquals(SaveResult.Outcome.COULD_NOT_READ, remove(fetched, "USER0001", (then, now) -> true).outcome());
    }

    /**
     * Several files in one unit of work, in the order the bill payment program makes its
     * requests: the account is read for update, a record is written to another file, the account
     * is rewritten; nothing else can change the account in between.
     */
    @Test
    void severalFilesInOneUnitOfWork() {
        seedUsers("USER0001");
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.USRSEC, user("USER0001", "U").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.write();
        List<FileStatus> order = files.unitOfWork(unit -> {
            CardRecord held = cards.readForUpdate("4000000000000001").record();
            FileStatus written = users.write(user("USER0002", "U")).status();
            held.setActiveStatus("N");
            return List.of(written, cards.rewrite(held).status());
        });
        assertEquals(List.of(FileStatus.NORMAL, FileStatus.NORMAL), order);
        assertEquals("N", cards.read("4000000000000001").record().getActiveStatus());
        assertEquals(FileStatus.NORMAL, users.read("USER0002").status());
    }

    /**
     * Through the alternate index an account with one card answers NORMAL, an account with
     * several answers DUPKEY with the card of the lowest number, and an unknown account NOTFND.
     */
    @Test
    void alternateIndexAllowsDuplicateKeys() {
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.CARDDAT, card("4000000000000003", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000009").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000002", "00000000007").encode());
        CardCrossReferenceRecord x1 = new CardCrossReferenceRecord();
        x1.setCardNumber("4000000000000003");
        x1.setCustomerId("000000011");
        x1.setAccountId("00000000007");
        CardCrossReferenceRecord x2 = new CardCrossReferenceRecord();
        x2.setCardNumber("4000000000000002");
        x2.setCustomerId("000000011");
        x2.setAccountId("00000000007");
        data.add(ScreenData.File.CCXREF, x1.encode()).add(ScreenData.File.CCXREF, x2.encode());
        data.write();
        assertEquals(List.of("CARDAIX 00000000007", "CXACAIX 00000000007"), data.recordsLeftOutOfAlternateIndexFiles());

        ReadResult<CardRecord> single = cards.readByAccount("00000000009");
        assertEquals(FileStatus.NORMAL, single.status());
        assertEquals("4000000000000001", single.record().getNumber());

        ReadResult<CardRecord> several = cards.readByAccount("00000000007");
        assertEquals(FileStatus.DUPLICATE_KEY, several.status());
        assertTrue(several.found());
        assertEquals("4000000000000002", several.record().getNumber());

        assertEquals(FileStatus.NOT_FOUND, cards.readByAccount("00000000008").status());

        ReadResult<CardCrossReferenceRecord> xref = xrefs.readByAccount("00000000007");
        assertEquals(FileStatus.DUPLICATE_KEY, xref.status());
        assertEquals("4000000000000002", xref.record().getCardNumber());
        assertEquals("000000011", xref.record().getCustomerId());
        assertEquals(FileStatus.NOT_FOUND, xrefs.readByAccount("00000000009").status());
    }

    /** A browse starts at the first key equal to or greater than the start key and ends with ENDFILE. */
    @Test
    void browseForwardFromAKeyBetweenRecords() {
        seedUsers("USER0001", "USER0003", "USER0005");
        try (Browse<UserRecord> browse = users.browse("USER0002")) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals("USER0003", browse.next().record().getId());
            assertEquals("USER0005", browse.next().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
        }
    }

    /** LOW-VALUES starts before the first record; a key beyond the last record is NOTFND at the start. */
    @Test
    void browseStartOutcomes() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals("USER0001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("USER0009")) {
            assertEquals(FileStatus.NOT_FOUND, browse.status());
        }
    }

    /**
     * A start that is NOTFND starts no browse: READNEXT then answers INVREQ with RESP2 34 and
     * READPREV INVREQ with RESP2 41, each time it is asked, and neither returns a record.
     */
    @Test
    void aReadOnABrowseThatDidNotStartIsAnInvalidRequest() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse("USER0009")) {
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.start());
            ReadResult<UserRecord> next = browse.next();
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 34), next.result());
            assertFalse(next.found());
            assertNull(next.record());
            ReadResult<UserRecord> previous = browse.previous();
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 41), previous.result());
            assertFalse(previous.found());
            assertNull(previous.record());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 34), browse.next().result());
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.start());
        }
    }

    /** On an empty file the same holds for a start on any key but HIGH-VALUES. */
    @Test
    void aReadOnAnEmptyFileThatDidNotStartIsAnInvalidRequest() {
        seedUsers();
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(FileStatus.NOT_FOUND, browse.status());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 34), browse.next().result());
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 41), browse.previous().result());
        }
    }

    /**
     * A page read from a browse that did not start has no row and nothing beyond, and ends with
     * the response of its read: the file-error message of a list that reads without looking at
     * the start carries those numbers.
     */
    @Test
    void aPageOfABrowseThatDidNotStartEndsWithTheResponseOfItsRead() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse("USER0009")) {
            Page<UserRecord> forward = browse.pageForward(10, user -> true);
            assertEquals(List.of(), forward.rows());
            assertFalse(forward.hasMore());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 34), forward.end());
            assertEquals("File Error: READ     on USRSEC    returned RESP 000000016 ,RESP2 000000034",
                    Message.fileError("READ", "USRSEC", forward.end()).text());
            Page<UserRecord> backward = browse.pageBackward(10, user -> true);
            assertEquals(List.of(), backward.rows());
            assertFalse(backward.hasMore());
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 41), backward.end());
            assertEquals("File Error: READ     on USRSEC    returned RESP 000000016 ,RESP2 000000041",
                    Message.fileError("READ", "USRSEC", backward.end()).text());
        }
    }

    /** HIGH-VALUES starts after the last record: READPREV reads the last record and then the ones before it. */
    @Test
    void browseFromHighValues() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
        }
    }

    /**
     * A READNEXT directly after a start from HIGH-VALUES answers NOTFND with RESP2 80, not
     * ENDFILE, and returns no record, each time it is asked. The browse stays started and where
     * the start put it: READPREV then reads the last record, and from there on READNEXT reads
     * as in any browse.
     */
    @Test
    void aReadNextDirectlyAfterAStartFromHighValuesIsNotFound() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), browse.start());
            ReadResult<UserRecord> next = browse.next();
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), next.result());
            assertFalse(next.found());
            assertNull(next.record());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.next().result());
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NORMAL, 0, 0), browse.start());
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0003", browse.next().record().getId());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.END_OF_FILE, 20, 90), browse.next().result());
        }
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
            assertEquals("USER0001", browse.next().record().getId(), "a browse that has read is past its start");
        }
    }

    /**
     * A page read forward directly after a start from HIGH-VALUES has no row and nothing beyond,
     * and ends with that NOTFND: a list that pages forward from no last key takes the arm of
     * its READNEXT for any other response, with 13 and 80. A page read backward from there
     * holds the last records of the file.
     */
    @Test
    void aPageForwardDirectlyAfterAStartFromHighValuesEndsNotFound() {
        seedUsers("USER0001", "USER0003", "USER0005");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            Page<UserRecord> forward = browse.pageForward(10, user -> true);
            assertEquals(List.of(), forward.rows());
            assertFalse(forward.hasMore());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), forward.end());
            Page<UserRecord> backward = browse.pageBackward(2, user -> true);
            assertEquals(List.of("USER0003", "USER0005"), backward.rows().stream().map(UserRecord::getId).toList());
            assertTrue(backward.hasMore());
        }
    }

    /**
     * On an empty file a browse from HIGH-VALUES starts: READNEXT directly after the start is
     * NOTFND as on any file, READPREV is ENDFILE. From any other key the start is NOTFND.
     */
    @Test
    void browseOfAnEmptyFile() {
        seedUsers();
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.next().result());
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.END_OF_FILE, 20, 90), browse.previous().result());
        }
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(FileStatus.NOT_FOUND, browse.status());
        }
    }

    /** READPREV directly after a start reads the record with that key, and is NOTFND when no record has it. */
    @Test
    void readPreviousDirectlyAfterTheStart() {
        seedUsers("USER0001", "USER0003", "USER0005");
        try (Browse<UserRecord> browse = users.browse("USER0003")) {
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
        }
        try (Browse<UserRecord> browse = users.browse("USER0002")) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals(FileStatus.NOT_FOUND, browse.previous().status());
            assertEquals("USER0003", browse.next().record().getId());
        }
    }

    /** Reading the other way returns the same record once more. */
    @Test
    void changingDirectionRepeatsTheRecord() {
        seedUsers("USER0001", "USER0003", "USER0005");
        try (Browse<UserRecord> browse = users.browse("USER0001")) {
            assertEquals("USER0001", browse.next().record().getId());
            assertEquals("USER0003", browse.next().record().getId());
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals("USER0001", browse.next().record().getId());
            assertEquals("USER0003", browse.next().record().getId());
        }
    }

    /** After running off either end, reading the other way returns the record at that end. */
    @Test
    void changingDirectionAtTheEnds() {
        seedUsers("USER0001", "USER0003");
        try (Browse<UserRecord> browse = users.browse("USER0003")) {
            assertEquals("USER0003", browse.next().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
            assertEquals("USER0003", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
            assertEquals("USER0001", browse.next().record().getId());
        }
    }

    /** A full page forward names the record that follows it; the rows are in key order. */
    @Test
    void pageForwardWithMoreToCome() {
        seedUsers("U01", "U02", "U03", "U04", "U05");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            Page<UserRecord> page = browse.pageForward(3, u -> true);
            assertEquals(List.of("U01", "U02", "U03"), ids(page));
            assertEquals(FileStatus.NORMAL, page.status());
            assertTrue(page.hasMore());
            assertEquals("U04", page.beyond().getId().strip());
        }
    }

    /** A page that ends exactly at the last record is full and has nothing beyond it. */
    @Test
    void pageForwardEndingExactlyAtTheLastRecord() {
        seedUsers("U01", "U02", "U03");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            Page<UserRecord> page = browse.pageForward(3, u -> true);
            assertEquals(List.of("U01", "U02", "U03"), ids(page));
            assertEquals(FileStatus.NORMAL, page.status());
            assertFalse(page.hasMore());
            assertNull(page.beyond());
        }
    }

    /** A list shorter than a page, and a page asked for beyond the end, end with ENDFILE: the bottom. */
    @Test
    void pageForwardRunningIntoTheBottom() {
        seedUsers("U01", "U02");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            Page<UserRecord> page = browse.pageForward(3, u -> true);
            assertEquals(List.of("U01", "U02"), ids(page));
            assertEquals(FileStatus.END_OF_FILE, page.status());
            assertFalse(page.hasMore());
            Page<UserRecord> beyondTheEnd = browse.pageForward(3, u -> true);
            assertEquals(List.of(), ids(beyondTheEnd));
            assertEquals(FileStatus.END_OF_FILE, beyondTheEnd.status());
        }
    }

    /**
     * The next page starts from the last row of the one before, as the lists do: the browse
     * starts on that key, the first READNEXT reads the row again, and the page follows it.
     */
    @Test
    void pageForwardContinuesFromTheLastRowShown() {
        seedUsers("U01", "U02", "U03", "U04", "U05");
        try (Browse<UserRecord> browse = users.browse("U03")) {
            assertEquals("U03", browse.next().record().getId().strip());
            Page<UserRecord> page = browse.pageForward(3, u -> true);
            assertEquals(List.of("U04", "U05"), ids(page));
            assertEquals(FileStatus.END_OF_FILE, page.status());
        }
    }

    /** A full page backward is returned in key order and names the record before it. */
    @Test
    void pageBackwardWithMoreBefore() {
        seedUsers("U01", "U02", "U03", "U04", "U05");
        try (Browse<UserRecord> browse = users.browse("U05")) {
            assertEquals("U05", browse.previous().record().getId().strip());
            Page<UserRecord> page = browse.pageBackward(3, u -> true);
            assertEquals(List.of("U02", "U03", "U04"), ids(page));
            assertEquals(FileStatus.NORMAL, page.status());
            assertTrue(page.hasMore());
            assertEquals("U01", page.beyond().getId().strip());
        }
    }

    /** A page backward that reaches the first record exactly is full with nothing before it. */
    @Test
    void pageBackwardEndingExactlyAtTheFirstRecord() {
        seedUsers("U01", "U02", "U03", "U04");
        try (Browse<UserRecord> browse = users.browse("U04")) {
            assertEquals("U04", browse.previous().record().getId().strip());
            Page<UserRecord> page = browse.pageBackward(3, u -> true);
            assertEquals(List.of("U01", "U02", "U03"), ids(page));
            assertEquals(FileStatus.NORMAL, page.status());
            assertFalse(page.hasMore());
        }
    }

    /** A page backward that runs into the top holds the rows nearest the top and ends with ENDFILE. */
    @Test
    void pageBackwardRunningIntoTheTop() {
        seedUsers("U01", "U02", "U03");
        try (Browse<UserRecord> browse = users.browse("U03")) {
            assertEquals("U03", browse.previous().record().getId().strip());
            Page<UserRecord> page = browse.pageBackward(3, u -> true);
            assertEquals(List.of("U01", "U02"), ids(page));
            assertEquals(FileStatus.END_OF_FILE, page.status());
            assertFalse(page.hasMore());
        }
    }

    /** Back a page and forward again shows the page the list started from. */
    @Test
    void pageBackwardThenForwardAgain() {
        seedUsers("U01", "U02", "U03", "U04", "U05", "U06");
        try (Browse<UserRecord> back = users.browse("U04")) {
            assertEquals("U04", back.previous().record().getId().strip());
            assertEquals(List.of("U01", "U02", "U03"), ids(back.pageBackward(3, u -> true)));
        }
        try (Browse<UserRecord> forward = users.browse("U03")) {
            assertEquals("U03", forward.next().record().getId().strip());
            Page<UserRecord> page = forward.pageForward(3, u -> true);
            assertEquals(List.of("U04", "U05", "U06"), ids(page));
            assertFalse(page.hasMore());
        }
    }

    /** A filtered page reads on until it has enough rows that pass; the record beyond is not filtered. */
    @Test
    void pageWithAFilter() {
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000002", "00000000009").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000003", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("4000000000000004", "00000000009").encode());
        data.write();
        try (Browse<CardRecord> browse = cards.browse(RecordCodec.neverFilled(16))) {
            Page<CardRecord> page = browse.pageForward(2, c -> c.getAccountId().equals("00000000007"));
            assertEquals(List.of("4000000000000001", "4000000000000003"),
                    page.rows().stream().map(CardRecord::getNumber).toList());
            assertEquals(FileStatus.NORMAL, page.status());
            assertEquals("4000000000000004", page.beyond().getNumber());
        }
        try (Browse<CardRecord> browse = cards.browse(RecordCodec.neverFilled(16))) {
            Page<CardRecord> page = browse.pageForward(2, c -> c.getAccountId().equals("00000000001"));
            assertEquals(List.of(), page.rows());
            assertEquals(FileStatus.END_OF_FILE, page.status());
        }
    }

    /**
     * A file is read in the sequence of the original's file: lower-case letters, then upper-case
     * letters, then digits, forward and backward, whatever order the records were written in.
     */
    @Test
    void aBrowseReadsInTheKeySequenceOfTheOriginalsFile() {
        seedUsers("12345678", "USER0001", "user0001", "ADMIN001", "admin001");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals("admin001", browse.next().record().getId());
            assertEquals("user0001", browse.next().record().getId());
            assertEquals("ADMIN001", browse.next().record().getId());
            assertEquals("USER0001", browse.next().record().getId());
            assertEquals("12345678", browse.next().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
        }
        try (Browse<UserRecord> browse = users.browse(RecordCodec.highestKey(8))) {
            assertEquals("12345678", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals("ADMIN001", browse.previous().record().getId());
            assertEquals("user0001", browse.previous().record().getId());
            assertEquals("admin001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
        }
    }

    /** A space comes before every letter and digit, so a shorter key comes before a longer one that starts with it. */
    @Test
    void aSpaceComesBeforeLettersAndDigits() {
        seedUsers("A1", "AA", "Aa", "A");
        try (Browse<UserRecord> browse = users.browse(RecordCodec.neverFilled(8))) {
            assertEquals(List.of("A", "Aa", "AA", "A1"), ids(browse.pageForward(4, u -> true)));
        }
    }

    /**
     * A start key is placed in the same sequence: a browse starts at the first record that is
     * equal to it or comes after it there, and is NOTFND when the key lies behind the last record.
     */
    @Test
    void aStartKeyIsPlacedInTheKeySequenceOfTheOriginalsFile() {
        seedUsers("12345678", "USER0001", "user0001", "ADMIN001");
        try (Browse<UserRecord> browse = users.browse("")) {
            assertEquals("user0001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("user0001")) {
            assertEquals("user0001", browse.next().record().getId());
            assertEquals("ADMIN001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("z")) {
            assertEquals("ADMIN001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("B")) {
            assertEquals("USER0001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("Z")) {
            assertEquals("12345678", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("0")) {
            assertEquals("12345678", browse.next().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
        }
        try (Browse<UserRecord> browse = users.browse("9")) {
            assertEquals(new FileResult("STARTBR", Dataset.USRSEC, FileStatus.NOT_FOUND, 13, 80), browse.start());
            assertEquals(new FileResult("READNEXT", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 34), browse.next().result());
            assertEquals(new FileResult("READPREV", Dataset.USRSEC, FileStatus.INVALID_REQUEST, 16, 41), browse.previous().result());
        }
    }

    /** READPREV after a start on a record reads that record and then the one before it in the sequence. */
    @Test
    void readingBackwardFromAKeyFollowsTheKeySequenceOfTheOriginalsFile() {
        seedUsers("12345678", "USER0001", "user0001", "ADMIN001");
        try (Browse<UserRecord> browse = users.browse("ADMIN001")) {
            assertEquals("ADMIN001", browse.previous().record().getId());
            assertEquals("user0001", browse.previous().record().getId());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
            assertEquals("user0001", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("12345678")) {
            assertEquals("12345678", browse.previous().record().getId());
            assertEquals("USER0001", browse.previous().record().getId());
            assertEquals("USER0001", browse.next().record().getId());
            assertEquals("12345678", browse.next().record().getId());
        }
        try (Browse<UserRecord> browse = users.browse("a")) {
            assertEquals(FileStatus.NORMAL, browse.status());
            assertEquals(FileStatus.NOT_FOUND, browse.previous().status());
            assertEquals("user0001", browse.next().record().getId());
        }
    }

    /**
     * Pages of a file whose keys mix lower case, upper case and digits end where the sequence of
     * the original's file ends them: the next page forward starts from the last row shown, the
     * page back from the first, as the lists do.
     */
    @Test
    void pagesFollowTheKeySequenceOfTheOriginalsFile() {
        ScreenData data = new ScreenData(dir);
        for (String number : List.of("0000000000000001", "0000000000000002", "A000000000000001",
                "A000000000000002", "a000000000000001", "a000000000000002")) {
            data.add(ScreenData.File.CARDDAT, card(number, "00000000007").encode());
        }
        data.write();
        try (Browse<CardRecord> browse = cards.browse("")) {
            Page<CardRecord> first = browse.pageForward(4, c -> true);
            assertEquals(List.of("a000000000000001", "a000000000000002", "A000000000000001", "A000000000000002"),
                    first.rows().stream().map(CardRecord::getNumber).toList());
            assertEquals(FileStatus.NORMAL, first.status());
            assertEquals("0000000000000001", first.beyond().getNumber());
        }
        try (Browse<CardRecord> browse = cards.browse("A000000000000002")) {
            assertEquals("A000000000000002", browse.next().record().getNumber());
            Page<CardRecord> second = browse.pageForward(4, c -> true);
            assertEquals(List.of("0000000000000001", "0000000000000002"),
                    second.rows().stream().map(CardRecord::getNumber).toList());
            assertEquals(FileStatus.END_OF_FILE, second.status());
        }
        try (Browse<CardRecord> browse = cards.browse("0000000000000001")) {
            assertEquals("0000000000000001", browse.previous().record().getNumber());
            Page<CardRecord> back = browse.pageBackward(3, c -> true);
            assertEquals(List.of("a000000000000002", "A000000000000001", "A000000000000002"),
                    back.rows().stream().map(CardRecord::getNumber).toList());
            assertEquals(FileStatus.NORMAL, back.status());
            assertEquals("a000000000000001", back.beyond().getNumber());
        }
    }

    /** Through the alternate index, of several cards of an account the first in that sequence is read. */
    @Test
    void theAlternateIndexReadsTheFirstRecordInTheKeySequenceOfTheOriginalsFile() {
        ScreenData data = new ScreenData(dir);
        data.add(ScreenData.File.CARDDAT, card("4000000000000001", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("B000000000000001", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("b000000000000001", "00000000007").encode());
        data.add(ScreenData.File.CARDDAT, card("a000000000000001", "00000000009").encode());
        data.write();
        ReadResult<CardRecord> several = cards.readByAccount("00000000007");
        assertEquals(FileStatus.DUPLICATE_KEY, several.status());
        assertEquals("b000000000000001", several.record().getNumber());
    }

    /**
     * A browse reads the keys the file held when it started: a record deleted since is passed
     * over in both directions, a record changed since is read as it is now, and a record added
     * since is left to the next browse.
     */
    @Test
    void aBrowseReadsTheRecordsOfItsStartAsTheyAreNow() {
        seedUsers("U01", "U02", "U03", "U04");
        try (Browse<UserRecord> browse = users.browse("U01")) {
            assertEquals("U01", browse.next().record().getId().strip());
            assertEquals(FileStatus.NORMAL, users.delete("U02").status());
            assertEquals(FileStatus.NORMAL, users.write(user("U025", "U")).status());
            files.unitOfWork(unit -> {
                UserRecord changed = users.readForUpdate("U03").record();
                changed.setFirstName("Changed");
                return users.rewrite(changed);
            });
            ReadResult<UserRecord> third = browse.next();
            assertEquals("U03", third.record().getId().strip());
            assertEquals("Changed", third.record().getFirstName().strip());
            assertEquals("U04", browse.next().record().getId().strip());
            assertEquals(FileStatus.END_OF_FILE, browse.next().status());
            assertEquals("U04", browse.previous().record().getId().strip());
            assertEquals("U03", browse.previous().record().getId().strip());
            assertEquals("U01", browse.previous().record().getId().strip());
            assertEquals(FileStatus.END_OF_FILE, browse.previous().status());
        }
        try (Browse<UserRecord> browse = users.browse("U01")) {
            assertEquals(List.of("U01", "U025", "U03", "U04"), ids(browse.pageForward(10, u -> true)));
        }
    }

    /** A file that shrinks between two requests is read as it is now. */
    @Test
    void aFileReplacedBetweenRequestsIsReadAfresh() {
        seedUsers("U01", "U02", "U03");
        assertEquals(FileStatus.NORMAL, users.read("U03").status());
        seedUsers("U01");
        assertEquals(FileStatus.NOT_FOUND, users.read("U03").status());
        try (Browse<UserRecord> browse = users.browse("U02")) {
            assertEquals(FileStatus.NOT_FOUND, browse.status());
        }
    }
}
