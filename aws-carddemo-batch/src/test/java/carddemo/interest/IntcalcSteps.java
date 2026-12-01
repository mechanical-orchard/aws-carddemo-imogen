package carddemo.interest;

import carddemo.interest.IntcalcDay.InputFile;
import com.mechanicalorchard.imogen.data.gdg.DirectoryCurrentGeneration;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.data.vsam.test.VsamTestOpener;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.ManagedResource;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.runtime.test.RecordContent;
import com.mechanicalorchard.imogen.runtime.test.WorkingDirectoryLocations;
import com.mechanicalorchard.imogen.runtime.transfer.StorageRegistry;
import com.mechanicalorchard.imogen.runtime.transfer.Transfer;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Runs INTCALC's step as the job binds it: the interest program with the step's own file
 * bindings ({@link InterestJob#INTEREST_POSTING_BINDINGS}), the run date the job definition gives
 * it unless the day's launcher passes another, and the day's date and time of the run unless the
 * day leaves the program to read the clock.
 *
 * <p>Every file of the run lives in the folder a test gives it, so runs share nothing.
 */
final class IntcalcSteps {

    /** The interest transaction file's name, without its generation. */
    private static final String TRANSACTIONS = "AWS.M2.CARDDEMO.SYSTRAN";

    private IntcalcSteps() {}

    /** Seeds the day's files in {@code folder}, runs the interest step on them and reads what it left. */
    static IntcalcOutcome runInterestStep(Path folder, IntcalcDay day) throws Exception {
        seed(folder, day);

        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("PARM", day.launcherRunDate() != null ? day.launcherRunDate() : InterestJob.DEFAULT_RUN_DATE);
        if (day.runTime() != null) {
            parameters.put("CURRENT_DATE", day.runTime());
        }

        ProgramTestRunner step = ProgramTestRunner.builder()
                .program(new InterestPosting())
                .bindings(InterestJob.INTEREST_POSTING_BINDINGS)
                .build();
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        PrintStream console = System.out;
        int returnCode;
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try {
            returnCode = step.run(folder, parameters);
        } finally {
            System.setOut(console);
        }
        String text = printed.toString(StandardCharsets.UTF_8);
        console.print(text);

        return outcome(folder, day, returnCode, text);
    }

    /** Writes the day's input files into {@code folder}, leaving out the ones the day does without. */
    static void seed(Path folder, IntcalcDay day) {
        VsamTestOpener files = opener(folder);
        seed(files, InterestJob.CATEGORY_BALANCES_DATASET, day.has(InputFile.CATEGORY_BALANCES), day.categoryBalances());
        seed(files, InterestJob.CARD_CROSS_REFERENCE_DATASET, day.has(InputFile.CARD_CROSS_REFERENCE), day.cards());
        seed(files, InterestJob.DISCLOSURE_GROUPS_DATASET, day.has(InputFile.DISCLOSURE_GROUPS), day.interestRates());
        seed(files, InterestJob.ACCOUNTS_DATASET, day.has(InputFile.ACCOUNTS), day.accounts());
    }

    /** What a run in {@code folder} left: the account file and the interest transaction file it wrote. */
    static IntcalcOutcome outcome(Path folder, IntcalcDay day, int returnCode, String console) throws Exception {
        Map<Long, byte[]> accounts = day.has(InputFile.ACCOUNTS) ? accounts(opener(folder)) : Map.of();
        return new IntcalcOutcome(returnCode, console.lines().toList(), transactions(folder), accounts);
    }

    private static VsamTestOpener opener(Path folder) {
        return new VsamTestOpener(WorkingDirectoryLocations.rootedAt(folder), new Transfer(new StorageRegistry()), folder);
    }

    private static void seed(VsamTestOpener files, VsamResourceDefinition file, boolean present, List<byte[]> records) {
        if (present) {
            files.prepareRecords(file, records);
        } else {
            files.prepareAbsence(file);
        }
    }

    private static Map<Long, byte[]> accounts(VsamTestOpener files) {
        Map<Long, byte[]> accounts = new LinkedHashMap<>();
        try (ManagedResource<VsamFile> file = files.open(InterestJob.ACCOUNTS_DATASET, Disposition.INPUT)) {
            for (RecordContent record : files.readRecords(file.handle())) {
                byte[] bytes = record.bytes();
                accounts.put(IntcalcOutcome.Account.of(bytes).number(), bytes);
            }
        }
        return accounts;
    }

    /** The interest transaction file the run wrote, or null when it wrote none. */
    private static byte[] transactions(Path folder) throws Exception {
        OptionalInt generation = new DirectoryCurrentGeneration(folder).lookup(TRANSACTIONS);
        if (generation.isEmpty()) {
            return null;
        }
        return Files.readAllBytes(folder.resolve(String.format("%s.G%04dV00", TRANSACTIONS, generation.getAsInt())));
    }
}
