package carddemo.customerlisting;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.CustomerLayout;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import java.math.BigInteger;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.ConsoleBytes;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The whole READCUST job, launched as it is for real, compared with the original COBOL program
 * (CBCUS01C) on the same customer file. The job has one step, so its exit code and printed
 * output must be the program's.
 */
@Tag("mobuild")
class ReadcustJobEquivalenceTest {

    private static final NameRef<VsamFile> CUSTFILE = NameRef.of("CUSTFILE", VsamFile.class);

    /**
     * The customer file as READCUST.jcl names it. The name is written out here, not taken from
     * the job's own definition, so the job reading any other dataset fails this test.
     */
    private static DataResourceBindings bindings() {
        return DataResourceBindings.builder()
                .bind(CUSTFILE, Disposition.INPUT,
                        new VsamResourceDefinition("AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS",
                                VsamClusterDefinition.builder("CUSTIDX").primaryKey("pk", 0, 9).build()))
                .build();
    }

    @Test
    void severalCustomers(@TempDir Path tmp) throws Exception {
        ExecutionPlan plan = ExecutionPlan.builder()
                .bindings(bindings())
                .initialState(State.of(RecordsContent.of(CUSTFILE, List.of(
                        customer(1L, "JOHN", "PUBLIC", "NY", 750L),
                        customer(2L, "MARY", "MAJOR", "CA", 680L),
                        customer(3L, "ALEX", "DOE", "TX", 815L)))))
                .build();

        Evidence cobol = JobProcess.cobolProgram("CBCUS01C", tmp.resolve("cobol")).running(plan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();

        Evidence job = JobProcess.of("READCUST", tmp.resolve("job")).running(plan).execute();

        Equivalence.initialState(plan.initialState())
                .of(cobol, job)
                .exitCodes()
                .console(ConsoleBytes.masking(JobProcess.JAVA_STARTUP_NOTICE))
                .evaluate()
                .assertPasses();
    }

    private static RecordsChanged.Record customer(long custId, String firstName, String lastName,
            String state, long fico) {
        CustomerLayout cust = new CustomerLayout();
        cust.customerNumber().set(BigInteger.valueOf(custId));
        cust.firstName().set(firstName);
        cust.middleName().set("Q");
        cust.lastName().set(lastName);
        cust.addressLine1().set("123 MAIN ST");
        cust.addressLine2().set("APT 4");
        cust.addressLine3().set("");
        cust.stateCode().set(state);
        cust.countryCode().set("USA");
        cust.zipCode().set("10001");
        cust.phoneNumber1().set("555-123-4567");
        cust.phoneNumber2().set("");
        cust.socialSecurityNumber().set(BigInteger.valueOf(123456789L));
        cust.governmentIssuedId().set("DL12345678901234567");
        cust.dateOfBirth().set("1980-01-01");
        cust.eftAccountId().set("ACH12345");
        cust.primaryCardHolderIndicator().set("Y");
        cust.ficoCreditScore().set(BigInteger.valueOf(fico));
        byte[] image = cust.getBytes();
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, 9), image);
    }
}
