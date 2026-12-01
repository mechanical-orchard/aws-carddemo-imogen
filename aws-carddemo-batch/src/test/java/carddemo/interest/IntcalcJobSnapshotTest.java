package carddemo.interest;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.interest.IntcalcDay.Account;
import carddemo.interest.IntcalcJobLaunch.Launched;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;

/**
 * The whole INTCALC job, launched through Spring Batch as the application does, on three business
 * days. Everything the job leaves is compared with saved copies under
 * {@code src/test/resources/carddemo/jobs/intcalc/snapshots/<day>/}: the job's status and each
 * step's exit code, the interest transaction file and the account file, each as an exact dump.
 * Regenerate the copies deliberately with {@code -Dsnapshots.update=true}.
 */
@DisplayName("INTCALC: the whole job, compared with saved copies of its output")
class IntcalcJobSnapshotTest {

    private static final String TRANSACTIONS = "AWS.M2.CARDDEMO.SYSTRAN.G0001V00";
    private static final String ACCOUNTS = "AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS";

    @Test
    @DisplayName("Month end: six accounts with own-group rates, a fall-back to DEFAULT, a 0.00% rate and a "
            + "credit balance last; six interest transactions and the first five accounts updated")
    void monthEnd(@TempDir Path folder) throws Exception {
        IntcalcDay day = IntcalcDay.threeAccounts()
                // An account in a group with no rates of its own: DEFAULT's 12.00% applies.
                .categoryBalance(4, "PU", 1, "1200.00")
                .card("4000000000000004", 104, 4)
                .interestRate("DEFAULT", "PU", 1, "12.00")
                .account(Account.number(4).inGroup("PLATINUM"))
                // An account whose only balance is at 0.00%.
                .categoryBalance(5, "PU", 1, "1000.00")
                .card("4000000000000005", 105, 5)
                .interestRate("BRONZE", "PU", 1, "0.00")
                .account(Account.number(5).inGroup("BRONZE").balance("250.00").cycle("10.00", "-5.00"))
                // The last account, with a credit balance.
                .categoryBalance(6, "PU", 2, "-500.00")
                .card("4000000000000006", 106, 6)
                .interestRate("DEFAULT", "PU", 2, "18.00")
                .account(Account.number(6).balance("1000.00"));

        Launched launched = IntcalcJobLaunch.launch(folder, day);

        assertThat(launched.jobStatus()).isEqualTo(BatchStatus.COMPLETED);
        Snapshot.of("month-end").matches(outputs(launched));
    }

    @Test
    @DisplayName("No balances: with account 00000000001 at $1,000.00 on file, the job completes, writes an empty "
            + "interest transaction file and leaves the account alone")
    void noBalances(@TempDir Path folder) throws Exception {
        IntcalcDay day = IntcalcDay.accountWithNoBalances();

        Launched launched = IntcalcJobLaunch.launch(folder, day);

        assertThat(launched.jobStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(launched.files().accountRecord(1))
                .as("the account record, unchanged")
                .isEqualTo(day.accountAsGiven(1));
        Snapshot.of("no-balances").matches(outputs(launched));
    }

    @Test
    @DisplayName("An unknown account: a balance for account 00000000001, which the account file does not "
            + "hold, ends the step with exit code 231 and the job is reported as failed")
    void unknownAccount(@TempDir Path folder) throws Exception {
        IntcalcDay day = IntcalcDay.empty().categoryBalance(1, "PU", 1, "1000.00");

        Launched launched = IntcalcJobLaunch.launch(folder, day);

        assertThat(launched.jobStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(launched.stepExitCodes()).containsExactly(Map.entry("step15", "231"));
        Snapshot.of("unknown-account").matches(outputs(launched));
    }

    private static Map<String, String> outputs(Launched launched) {
        StringBuilder job = new StringBuilder("job INTCALC: " + launched.jobStatus() + "\n");
        launched.stepExitCodes().forEach((step, code) -> job.append(step).append(": exit code ").append(code)
                .append('\n'));
        IntcalcOutcome files = launched.files();
        Map<String, String> outputs = new LinkedHashMap<>();
        outputs.put("job.txt", job.toString());
        outputs.put(TRANSACTIONS + ".txt", files.transactionFileWritten()
                ? Snapshot.dump(TRANSACTIONS, files.transactionRecords())
                : Snapshot.absent(TRANSACTIONS));
        outputs.put(ACCOUNTS + ".txt", Snapshot.dump(ACCOUNTS, files.accountRecords()));
        return outputs;
    }
}
