package carddemo.statements;

import static org.assertj.core.api.Assertions.assertThat;

import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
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
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for the two utility steps of the CREASTMT job: the sort step that reorders and reshapes
 * the transaction file, and the copy step that loads the result into a keyed file for the
 * statement program.
 *
 * <p>On the mainframe these steps are system utilities, not COBOL programs, so there is no
 * original program to run beside the Java. The expected results below are worked out by hand from
 * the control statements in the job definition, which each test quotes.
 *
 * <p>A transaction record is 350 bytes: the transaction id is bytes 1-16 (the key of the keyed
 * transaction file) and the card number is bytes 263-278.
 */
class CreastmtSortAndCopyStepsTest {

    private static final Charset EBCDIC = Charset.forName("IBM037");
    private static final int RECORD_LENGTH = 350;

    // --- Sort step (STEP010) -----------------------------------------------------------------
    //
    //   SORT FIELDS=(263,16,CH,A,1,16,CH,A)
    //   OUTREC FIELDS=(1:263,16,17:1,262,279:279,50)

    /**
     * SORT FIELDS=(263,16,CH,A,1,16,CH,A): ascending by card number, and within one card ascending
     * by transaction id. Output bytes 1-16 hold the card number and 17-32 the transaction id.
     */
    @Test
    void sortOrdersRecordsByCardNumberThenTransactionId(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("0000000000000001", "4000000000000002"),
                transaction("0000000000000002", "4000000000000001"),
                transaction("0000000000000003", "4000000000000003"),
                transaction("0000000000000004", "4000000000000001"),
                transaction("0000000000000005", "4000000000000002"),
                transaction("0000000000000006", "4000000000000001"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(cardAndId(output)).containsExactly(
                "4000000000000001 0000000000000002",
                "4000000000000001 0000000000000004",
                "4000000000000001 0000000000000006",
                "4000000000000002 0000000000000001",
                "4000000000000002 0000000000000005",
                "4000000000000003 0000000000000003");
    }

    /**
     * The keys are compared as characters (CH), in the order of the bytes as stored, which is
     * EBCDIC: a blank comes before lower case letters, lower case before upper case, and letters
     * before digits. This is the reverse of ASCII for letters and digits.
     */
    @Test
    void sortComparesCardNumbersInEbcdicOrder(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("0000000000000001", "4000000000000001"),
                transaction("0000000000000002", "A000000000000001"),
                transaction("0000000000000003", "a000000000000001"),
                transaction("0000000000000004", " 000000000000001"),
                transaction("0000000000000005", "Z000000000000001"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(cardAndId(output)).containsExactly(
                " 000000000000001 0000000000000004",
                "a000000000000001 0000000000000003",
                "A000000000000001 0000000000000002",
                "Z000000000000001 0000000000000005",
                "4000000000000001 0000000000000001");
    }

    /** The transaction id, the second sort field, is compared in EBCDIC order too. */
    @Test
    void sortComparesTransactionIdsInEbcdicOrder(@TempDir Path tmp) throws Exception {
        List<byte[]> input = List.of(
                transaction("9000000000000000", "4000000000000001"),
                transaction("B000000000000000", "4000000000000001"),
                transaction(" 000000000000000", "4000000000000001"),
                transaction("b000000000000000", "4000000000000001"));

        List<byte[]> output = runSort(tmp, input);

        assertThat(cardAndId(output)).containsExactly(
                "4000000000000001  000000000000000",
                "4000000000000001 b000000000000000",
                "4000000000000001 B000000000000000",
                "4000000000000001 9000000000000000");
    }

    /**
     * OUTREC FIELDS=(1:263,16,17:1,262,279:279,50): each output record is the card number, then the
     * first 262 bytes of the input record, then input bytes 279-328. The output file is 350 bytes
     * wide and OUTREC builds 328, so the last 22 bytes are blanks. Input bytes 329-350 are not
     * carried over.
     */
    @Test
    void sortReshapesEachRecordAsTheOutrecStatementSays(@TempDir Path tmp) throws Exception {
        byte[] in = new byte[RECORD_LENGTH];
        for (int i = 0; i < RECORD_LENGTH; i++) {
            in[i] = (byte) (i * 7 + 3);   // a different, mostly non-text, byte in every position
        }
        put(in, 0, "0000000000000001");
        put(in, 262, "4000000000000001");

        List<byte[]> output = runSort(tmp, List.of(in));

        assertThat(output).hasSize(1);
        byte[] out = output.get(0);
        assertThat(out).hasSize(RECORD_LENGTH);
        assertThat(Arrays.copyOfRange(out, 0, 16)).as("output 1-16 = input 263-278")
                .isEqualTo(Arrays.copyOfRange(in, 262, 278));
        assertThat(Arrays.copyOfRange(out, 16, 278)).as("output 17-278 = input 1-262")
                .isEqualTo(Arrays.copyOfRange(in, 0, 262));
        assertThat(Arrays.copyOfRange(out, 278, 328)).as("output 279-328 = input 279-328")
                .isEqualTo(Arrays.copyOfRange(in, 278, 328));
        byte[] blanks = new byte[22];
        Arrays.fill(blanks, (byte) 0x40);
        assertThat(Arrays.copyOfRange(out, 328, 350)).as("output 329-350 = blanks").isEqualTo(blanks);
    }

    /** With no transactions the step succeeds and writes an empty file. */
    @Test
    void sortOfAnEmptyFileWritesAnEmptyFile(@TempDir Path tmp) throws Exception {
        assertThat(runSort(tmp, List.of())).isEmpty();
    }

    // --- Copy step (STEP020) -----------------------------------------------------------------
    //
    //   REPRO INFILE(INFILE) OUTFILE(OUTFILE)
    //   The keyed file it loads is defined with KEYS(32 0): card number then transaction id.

    /** Every record of the sorted file is loaded, unchanged, and can be read back in key order. */
    @Test
    void copyLoadsEverySortedRecordUnchanged(@TempDir Path tmp) throws Exception {
        byte[] first = sorted("4000000000000001", "0000000000000002");
        byte[] second = sorted("4000000000000001", "0000000000000007");
        byte[] third = sorted("4000000000000002", "0000000000000001");
        for (int i = 32; i < 328; i++) {
            first[i] = (byte) i;
            second[i] = (byte) (255 - i);
            third[i] = (byte) (i * 3);
        }

        Evidence evidence = runCopy(tmp, List.of(first, second, third));

        assertThat(evidence.get(Exited.class).code()).as("the step's return code").isZero();
        List<byte[]> loaded = images(evidence.get(RecordsContent.class, KeyedCopy.OUTPUT));
        assertThat(loaded).hasSize(3);
        assertThat(loaded.get(0)).isEqualTo(first);
        assertThat(loaded.get(1)).isEqualTo(second);
        assertThat(loaded.get(2)).isEqualTo(third);
    }

    /** An empty sorted file gives an empty keyed file. */
    @Test
    void copyOfAnEmptyFileLoadsNothing(@TempDir Path tmp) throws Exception {
        Evidence evidence = runCopy(tmp, List.of());

        assertThat(evidence.get(Exited.class).code()).as("the step's return code").isZero();
        assertThat(images(evidence.get(RecordsContent.class, KeyedCopy.OUTPUT))).isEmpty();
    }

    /**
     * Two records with the same key cannot both be loaded. The step stops with return code 12 and
     * leaves no keyed file behind, so the job fails before the statement step runs.
     *
     * <p>This cannot arise through the job: the key is the card number followed by the transaction
     * id, and transaction ids are unique in the file the sort step reads. On the mainframe the copy
     * utility would report the duplicate and also end with a non-zero return code, which skips the
     * statement step there as well.
     */
    @Test
    void copyStopsWhenTwoRecordsHaveTheSameKey(@TempDir Path tmp) throws Exception {
        byte[] first = sorted("4000000000000001", "0000000000000002");
        byte[] sameKey = sorted("4000000000000001", "0000000000000002");
        sameKey[100] = (byte) 0xC1;
        byte[] third = sorted("4000000000000002", "0000000000000001");

        Evidence evidence = runCopy(tmp, List.of(first, sameKey, third));

        assertThat(evidence.get(Exited.class).code()).as("the step's return code").isEqualTo(12);
        assertThat(evidence.find(RecordsContent.class, KeyedCopy.OUTPUT))
                .as("no keyed file is left behind").isEmpty();
    }

    /** The sort step's output loads into the keyed file as it is: the two steps fit together. */
    @Test
    void theSortedFileLoadsIntoTheKeyedFile(@TempDir Path tmp) throws Exception {
        List<byte[]> transactions = List.of(
                transaction("0000000000000003", "4000000000000002"),
                transaction("0000000000000001", "4000000000000002"),
                transaction("0000000000000002", "4000000000000001"));

        List<byte[]> sorted = runSort(tmp.resolve("sort"), transactions);
        Evidence evidence = runCopy(tmp.resolve("copy"), sorted);

        assertThat(evidence.get(Exited.class).code()).as("the copy step's return code").isZero();
        List<byte[]> loaded = images(evidence.get(RecordsContent.class, KeyedCopy.OUTPUT));
        assertThat(cardAndId(loaded)).containsExactly(
                "4000000000000001 0000000000000002",
                "4000000000000002 0000000000000001",
                "4000000000000002 0000000000000003");
    }

    // --- Running a step ----------------------------------------------------------------------

    private static List<byte[]> runSort(Path tmp, List<byte[]> input) throws Exception {
        DataResourceBindings bindings = StatementsJob.TRANSACTION_SORT_BINDINGS;
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings)
                .initialState(State.of(
                        RecordsContent.of(TransactionSort.INPUT, input.stream()
                                .map(r -> new RecordsChanged.Record(Arrays.copyOfRange(r, 0, 16), r))
                                .toList()),
                        Absent.of(TransactionSort.OUTPUT)))
                .observe(ObservationRequest.records(TransactionSort.OUTPUT))
                .build();
        Evidence evidence = run(tmp, new TransactionSort(), bindings, plan);
        assertThat(evidence.get(Exited.class).code()).as("the step's return code").isZero();
        return images(evidence.get(RecordsContent.class, TransactionSort.OUTPUT));
    }

    private static Evidence runCopy(Path tmp, List<byte[]> input) throws Exception {
        DataResourceBindings bindings = StatementsJob.KEYED_COPY_BINDINGS;
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings)
                .initialState(State.of(
                        RecordsContent.inOrder(KeyedCopy.INPUT, input),
                        Absent.of(KeyedCopy.OUTPUT)))
                .observe(ObservationRequest.records(KeyedCopy.OUTPUT))
                .build();
        return run(tmp, new KeyedCopy(), bindings, plan);
    }

    private static Evidence run(Path tmp, Program step, DataResourceBindings bindings, ExecutionPlan plan)
            throws Exception {
        ProgramTestRunner runner = ProgramTestRunner.builder().program(step).bindings(bindings).build();
        return new JavaBlackBoxExecutor(tmp.resolve("java"), runner::run).running(plan).execute();
    }

    private static List<byte[]> images(RecordsContent content) {
        return content.records().stream().map(RecordsChanged.Record::bytes).toList();
    }

    // --- Building records --------------------------------------------------------------------

    /** A 350-byte transaction record as the keyed transaction file holds it; the rest is blank. */
    private static byte[] transaction(String id, String cardNumber) {
        byte[] record = new byte[RECORD_LENGTH];
        Arrays.fill(record, (byte) 0x40);
        put(record, 0, id);
        put(record, 262, cardNumber);
        return record;
    }

    /** A 350-byte record as the sort step writes it: card number, then transaction id. */
    private static byte[] sorted(String cardNumber, String id) {
        byte[] record = new byte[RECORD_LENGTH];
        Arrays.fill(record, (byte) 0x40);
        put(record, 0, cardNumber);
        put(record, 16, id);
        return record;
    }

    private static void put(byte[] record, int offset, String text) {
        byte[] bytes = text.getBytes(EBCDIC);
        System.arraycopy(bytes, 0, record, offset, bytes.length);
    }

    /** The card number and transaction id at the front of a sorted record. */
    private static List<String> cardAndId(List<byte[]> records) {
        return records.stream()
                .map(r -> new String(r, 0, 16, EBCDIC) + " " + new String(r, 16, 16, EBCDIC))
                .toList();
    }
}
