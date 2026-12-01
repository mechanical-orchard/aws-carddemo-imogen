package carddemo.cardlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.records.CardLayout;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.ExecutableManifest;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The READCARD job, started as a real launch starts it, prints the same bytes as the original
 * COBOL program for a card record that holds accented letters, symbols and control bytes.
 *
 * <p>The original writes one byte for every character it prints. The application sets its output
 * to do the same; this test fails if that setting is lost, because Java would then write some of
 * these characters as two bytes or as a question mark.
 */
@Tag("mobuild")
class ReadcardPrintedBytesTest {

    private static final String CARD_NUMBER = "1234567890123456";

    // Bytes for the unused tail of the card record (from offset 91): accented letters and symbols
    // in the mainframe's character set, two control bytes, and the highest byte value.
    private static final byte[] UNUSUAL_BYTES = {
            (byte) 0x42, (byte) 0x4A, (byte) 0x51, (byte) 0x5F, (byte) 0x6A, (byte) 0x9C,
            (byte) 0xB1, (byte) 0xB5, (byte) 0xCA, (byte) 0xDF, (byte) 0xEB, (byte) 0xFE,
            (byte) 0x20, (byte) 0x30, (byte) 0xFF};

    @Test
    void theLaunchedJobPrintsTheCardRecordByteForByteAsTheOriginalDoes(
            @TempDir Path jobDir, @TempDir Path originalDir) throws Exception {
        CardLayout card = new CardLayout();
        card.cardNumber().set(CARD_NUMBER);
        card.accountNumber().set(BigInteger.valueOf(12345678901L));
        card.verificationCode().set(BigInteger.valueOf(123L));
        card.embossedName().set("JOHN DOE");
        card.expirationDate().set("2027-12-31");
        card.activeStatus().set("Y");
        byte[] image = card.getBytes();
        Arrays.fill(image, 91, image.length, (byte) 0x40);
        System.arraycopy(UNUSUAL_BYTES, 0, image, 91, UNUSUAL_BYTES.length);

        // The original program on this record.
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(CardListingJob.CARD_LISTING_BINDINGS)
                .initialState(State.of(RecordsContent.of(CardFile.NAME,
                        List.of(new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 16), image)))))
                .build();
        ExecutableManifest original =
                MobuildBundle.load(Path.of("src/test/cobol/mobuild/build")).executable("CBACT02C");
        Evidence reference = new MocobcBatchExecutor(original, originalDir).running(plan).execute();
        assertThat(reference.get(Exited.class).code()).as("the original's return code").isZero();
        byte[] originalOutput = reference.get(Console.class).stdout().bytes();
        int at = indexOf(originalOutput, CARD_NUMBER.getBytes(StandardCharsets.US_ASCII));
        assertThat(at).as("the original printed the card record").isNotNegative();
        // The record is 150 characters and the original prints each as one byte.
        byte[] printedRecord = Arrays.copyOfRange(originalOutput, at, at + 150);
        assertThat(indexOf(printedRecord, new byte[] {(byte) 0x9F}))
                .as("the printed record holds bytes above the plain-text range").isNotNegative();

        // The job, started in its own process.
        new VsamTestOpener(WorkingDirectoryLocations.rootedAt(jobDir), new Transfer(new StorageRegistry()), jobDir)
                .prepareRecords(CardListingJob.CARDS_DATASET, List.of(image));
        Path log = jobDir.resolve("launch.log");
        assertThat(launchReadcard(jobDir, log)).as("exit code; see " + log).isZero();

        assertThat(indexOf(Files.readAllBytes(log), printedRecord))
                .as("the job's output holds the card record exactly as the original printed it; see " + log)
                .isNotNegative();
    }

    // Starts the application in its own process, as a real launch does.
    private static int launchReadcard(Path dir, Path log) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(
                ProcessHandle.current().info().command().orElse("java"),
                "-cp", System.getProperty("java.class.path"),
                "carddemo.CarddemoApplication")
                .directory(dir.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        String location = dir.toUri().toString();
        builder.environment().put("SPRING_BATCH_JOB_NAME", "READCARD");
        builder.environment().put("MO_BATCH_RUNTIME_FILE_LOCATION_PREFIX", location);
        builder.environment().put("MO_BATCH_RUNTIME_MO_ARCHIVE_LOCATION", location);
        builder.environment().put("MO_BATCH_RUNTIME_MO_INPUT_SNAPSHOT_LOCATION", location);
        Process process = builder.start();
        if (!process.waitFor(3, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new AssertionError("the launched job did not finish; see " + log);
        }
        return process.exitValue();
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}
