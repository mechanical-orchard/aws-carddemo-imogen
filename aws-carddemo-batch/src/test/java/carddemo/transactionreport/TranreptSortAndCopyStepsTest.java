package carddemo.transactionreport;

import static org.assertj.core.api.Assertions.assertThat;

import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.java.JavaBlackBoxExecutor;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for the two utility steps of the TRANREPT job: the copy step that unloads the keyed
 * transaction file into a sequential file, and the sort step that filters and orders it for the
 * report program.
 *
 * <p>On the mainframe these steps are system utilities, not COBOL programs, so there is no
 * original program to run beside the Java. The expected results below are worked out by hand from
 * the control statements in the job definition, which each test quotes.
 *
 * <p>A transaction record is 350 bytes. The fields these steps look at are the transaction id
 * (bytes 1-16, the key of the keyed file), the card number (bytes 263-278) and the processing
 * timestamp (bytes 305-330, of which the first 10 are the date as YYYY-MM-DD).
 */
class TranreptSortAndCopyStepsTest {

    private static final Charset EBCDIC = Charset.forName("IBM037");
    private static final int RECORD_LENGTH = 350;

    // --- Sort step ---------------------------------------------------------------------------
    //
    //   SORT FIELDS=(TRAN-CARD-NUM,A)                     TRAN-CARD-NUM is 263,16,ZD
    //   INCLUDE COND=(TRAN-PROC-DT,GE,PARM-START-DATE,AND,     TRAN-PROC-DT is 305,10,CH
    //           TRAN-PROC-DT,LE,PARM-END-DATE)            the dates are 2022-01-01 and 2022-07-06

    /** SORT FIELDS=(TRAN-CARD-NUM,A): records come out in ascending card-number order. */
    @Test
    void sortOrdersRecordsByCardNumberAscending(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("T000000000000001", "4000000000000005", "2022-03-01"),
                transaction("T000000000000002", "4000000000000001", "2022-03-02"),
                transaction("T000000000000003", "9999999999999999", "2022-03-03"),
                transaction("T000000000000004", "0000000000000000", "2022-03-04"),
                transaction("T000000000000005", "4000000000000003", "2022-03-05"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(transactionIds(output)).containsExactly(
                "T000000000000004",   // card 0000000000000000
                "T000000000000002",   // card 4000000000000001
                "T000000000000005",   // card 4000000000000003
                "T000000000000001",   // card 4000000000000005
                "T000000000000003");  // card 9999999999999999
    }

    /**
     * The card number is the only sort field. Records with the same card number are written in the
     * order they were read. The mainframe sort utility only promises this when it is asked to
     * (its EQUALS option), which this job does not do; the report program does not depend on it.
     */
    @Test
    void sortKeepsInputOrderForRecordsWithTheSameCardNumber(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("T000000000000009", "4000000000000002", "2022-03-01"),
                transaction("T000000000000003", "4000000000000001", "2022-03-01"),
                transaction("T000000000000007", "4000000000000002", "2022-03-01"),
                transaction("T000000000000001", "4000000000000001", "2022-03-01"),
                transaction("T000000000000005", "4000000000000002", "2022-03-01"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(transactionIds(output)).containsExactly(
                "T000000000000003", "T000000000000001",                      // card ...1, as read
                "T000000000000009", "T000000000000007", "T000000000000005"); // card ...2, as read
    }

    /**
     * INCLUDE COND: only records whose processing date is from 2022-01-01 to 2022-07-06, both days
     * included, are kept. The time of day that follows the date plays no part.
     */
    @Test
    void sortKeepsOnlyRecordsProcessedWithinTheDateRange(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("T-DAY-BEFORE----", "4000000000000001", "2021-12-31"),
                transaction("T-FIRST-DAY-----", "4000000000000002", "2022-01-01"),
                transaction("T-MIDDLE--------", "4000000000000003", "2022-04-15"),
                transaction("T-LAST-DAY------", "4000000000000004", "2022-07-06"),
                transaction("T-DAY-AFTER-----", "4000000000000005", "2022-07-07"),
                transaction("T-YEAR-BEFORE---", "4000000000000006", "2021-03-01"),
                transaction("T-YEAR-AFTER----", "4000000000000007", "2023-03-01"));
        // The latest moment of the last day is still inside the range.
        byte[] lastMoment = transaction("T-LAST-MOMENT---", "4000000000000008", "2022-07-06");
        put(lastMoment, 304, "2022-07-06 23:59:59.999999");
        List<byte[]> all = new ArrayList<>(input);
        all.add(lastMoment);

        List<byte[]> output = runSort(tmp, all);

        assertThat(transactionIds(output)).containsExactly(
                "T-FIRST-DAY-----", "T-MIDDLE--------", "T-LAST-DAY------", "T-LAST-MOMENT---");
    }

    /** A record whose date field is blank is outside the range and is dropped. */
    @Test
    void sortDropsARecordWithABlankProcessingDate(@TempDir Path tmp) throws Exception {
        byte[] blankDate = transaction("T-BLANK-DATE----", "4000000000000001", "2022-03-01");
        Arrays.fill(blankDate, 304, 330, (byte) 0x40);
        byte[] kept = transaction("T-KEPT----------", "4000000000000002", "2022-03-01");

        List<byte[]> output = runSort(tmp, List.of(blankDate, kept));

        assertThat(transactionIds(output)).containsExactly("T-KEPT----------");
    }

    /**
     * The card number is declared to the sort as a zoned decimal number (ZD), not as characters.
     * Only the digit half of each byte counts, and the other half of the last byte is the sign.
     * So a card number that is not all digits is still ordered by the number its bytes spell:
     * "A" reads as the digit 1, and a last byte of "J" reads as the digit 1 with a minus sign.
     */
    @Test
    void sortComparesCardNumbersAsNumbersNotCharacters(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("T-TWO-----------", "2000000000000000", "2022-03-01"),
                transaction("T-LETTER-A-FIRST", "A000000000000000", "2022-03-01"),   // 1000000000000000
                transaction("T-ZERO----------", "0000000000000000", "2022-03-01"),
                transaction("T-MINUS-ONE-----", "000000000000000J", "2022-03-01"),   // -1
                transaction("T-NINE-HUNDRED--", "0999999999999999", "2022-03-01"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(transactionIds(output)).containsExactly(
                "T-MINUS-ONE-----", "T-ZERO----------", "T-NINE-HUNDRED--", "T-LETTER-A-FIRST", "T-TWO-----------");
    }

    /** No control statement changes the record: every byte is written as it was read. */
    @Test
    void sortWritesEachRecordUnchanged(@TempDir Path tmp) throws Exception {
        byte[] second = transaction("T000000000000001", "4000000000000002", "2022-03-01");
        byte[] first = transaction("T000000000000002", "4000000000000001", "2022-07-06");
        // Bytes that are not text, in the parts of the record the sort does not look at.
        for (int i = 16; i < 262; i++) {
            second[i] = (byte) i;
            first[i] = (byte) (255 - i);
        }
        Arrays.fill(first, 330, 350, (byte) 0x00);
        Arrays.fill(second, 330, 350, (byte) 0xFF);

        List<byte[]> output = runSort(tmp, List.of(second, first));

        assertThat(output).hasSize(2);
        assertThat(output.get(0)).isEqualTo(first);
        assertThat(output.get(1)).isEqualTo(second);
    }

    /** With nothing to sort the step succeeds and writes an empty file. */
    @Test
    void sortOfAnEmptyFileWritesAnEmptyFile(@TempDir Path tmp) throws Exception {
        assertThat(runSort(tmp, List.of())).isEmpty();
    }

    /** When every record is outside the date range the step succeeds and writes an empty file. */
    @Test
    void sortWritesAnEmptyFileWhenNoRecordIsInTheDateRange(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("T000000000000001", "4000000000000001", "2021-12-31"),
                transaction("T000000000000002", "4000000000000002", "2022-07-07"));

        assertThat(runSort(tmp, input)).isEmpty();
    }

    // --- Copy step ---------------------------------------------------------------------------
    //
    //   The REPROC procedure copies the keyed transaction file (FILEIN) to a sequential file
    //   (FILEOUT). A keyed file is read in ascending key order; the key is the transaction id.

    /** Records are written in ascending transaction-id order, each one unchanged. */
    @Test
    void copyUnloadsTheKeyedFileInKeyOrderUnchanged(@TempDir Path tmp) throws Exception {
        byte[] c = transaction("0000000000000300", "4000000000000001", "2022-03-01");
        byte[] a = transaction("0000000000000100", "4000000000000003", "2021-01-01");
        byte[] b = transaction("0000000000000200", "4000000000000002", "2023-12-31");
        // Every byte after the key is different, and most are not text.
        for (int i = 16; i < RECORD_LENGTH; i++) {
            a[i] = (byte) i;
            b[i] = (byte) (255 - i);
        }

        List<byte[]> output = runCopy(tmp, List.of(c, a, b));

        assertThat(output).hasSize(3);
        assertThat(output.get(0)).isEqualTo(a);
        assertThat(output.get(1)).isEqualTo(b);
        assertThat(output.get(2)).isEqualTo(c);
    }

    /**
     * Key order is the order of the bytes as stored, which is EBCDIC: a blank comes before lower
     * case letters, lower case before upper case, and letters before digits.
     */
    @Test
    void copyReadsKeysInEbcdicOrder(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("1000000000000000", "4000000000000001", "2022-03-01"),
                transaction("A000000000000000", "4000000000000001", "2022-03-01"),
                transaction("a000000000000000", "4000000000000001", "2022-03-01"),
                transaction(" 000000000000000", "4000000000000001", "2022-03-01"));

        List<byte[]> output = runCopy(tmp, input);

        assertThat(transactionIds(output)).containsExactly(
                " 000000000000000", "a000000000000000", "A000000000000000", "1000000000000000");
    }

    /** The copy does not filter: records outside the report's date range are copied too. */
    @Test
    void copyDoesNotFilterByDate(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("0000000000000001", "4000000000000001", "2019-01-01"),
                transaction("0000000000000002", "4000000000000001", "2030-01-01"));

        assertThat(transactionIds(runCopy(tmp, input)))
                .containsExactly("0000000000000001", "0000000000000002");
    }

    /** An empty keyed file gives an empty sequential file. */
    @Test
    void copyOfAnEmptyFileWritesAnEmptyFile(@TempDir Path tmp) throws Exception {
        assertThat(runCopy(tmp, List.of())).isEmpty();
    }

    // --- Running a step ----------------------------------------------------------------------

    private static List<byte[]> runSort(Path tmp, List<byte[]> input) throws Exception {
        // In the job the sort reads the generation the copy step has just created. Here the input
        // is supplied directly, so it is bound as the current generation of the same file.
        DataResourceBindings bindings = DataResourceBindings.builder()
                .bind(DailyTransactionSort.INPUT, Disposition.INPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.BKUP(0)", Codecs.fixed(RECORD_LENGTH)))
                .bind(DailyTransactionSort.OUTPUT, Disposition.OUTPUT, TransactionReportJob.DAILY_TRANSACTIONS_DATASET)
                .build();
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings)
                .initialState(State.of(
                        RecordsContent.inOrder(DailyTransactionSort.INPUT, input),
                        Absent.of(DailyTransactionSort.OUTPUT)))
                .observe(ObservationRequest.records(DailyTransactionSort.OUTPUT))
                .build();
        Evidence evidence = run(tmp, new DailyTransactionSort(), bindings, plan);
        return images(evidence.get(RecordsContent.class, DailyTransactionSort.OUTPUT));
    }

    private static List<byte[]> runCopy(Path tmp, List<byte[]> input) throws Exception {
        DataResourceBindings bindings = TransactionReportJob.TRANSACTION_BACKUP_BINDINGS;
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings)
                .initialState(State.of(
                        RecordsContent.of(TransactionBackup.INPUT, input.stream()
                                .map(r -> new RecordsChanged.Record(Arrays.copyOfRange(r, 0, 16), r))
                                .toList()),
                        Absent.of(TransactionBackup.OUTPUT)))
                .observe(ObservationRequest.records(TransactionBackup.OUTPUT))
                .build();
        Evidence evidence = run(tmp, new TransactionBackup(), bindings, plan);
        return images(evidence.get(RecordsContent.class, TransactionBackup.OUTPUT));
    }

    private static Evidence run(Path tmp, Program step, DataResourceBindings bindings, ExecutionPlan plan)
            throws Exception {
        ProgramTestRunner runner = ProgramTestRunner.builder().program(step).bindings(bindings).build();
        Evidence evidence = new JavaBlackBoxExecutor(tmp.resolve("java"), runner::run).running(plan).execute();
        assertThat(evidence.get(Exited.class).code()).as("the step's return code").isZero();
        return evidence;
    }

    private static List<byte[]> images(RecordsContent content) {
        return content.records().stream().map(RecordsChanged.Record::bytes).toList();
    }

    // --- Building records --------------------------------------------------------------------

    /** A 350-byte transaction record; everything but the three named fields is blank. */
    private static byte[] transaction(String id, String cardNumber, String processingDate) {
        byte[] record = new byte[RECORD_LENGTH];
        Arrays.fill(record, (byte) 0x40);
        put(record, 0, id);
        put(record, 262, cardNumber);
        put(record, 304, processingDate + " 10:00:00.000000");
        return record;
    }

    private static void put(byte[] record, int offset, String text) {
        byte[] bytes = text.getBytes(EBCDIC);
        System.arraycopy(bytes, 0, record, offset, bytes.length);
    }

    private static List<String> transactionIds(List<byte[]> records) {
        return records.stream().map(r -> new String(r, 0, 16, EBCDIC)).toList();
    }
}
