package carddemo.transactionreport;

import static org.assertj.core.api.Assertions.assertThat;

import carddemo.jobs.JobProcess;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.TransactionLayout;
import com.mechanicalorchard.imogen.data.flatfile.Codecs;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.data.flatfile.FlatFileDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Disposition;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.verify.sdk.api.Absent;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.ObservationRequest;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.api.State;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The whole TRANREPT job, launched as it is for real, compared with the original COBOL report
 * program (CBTRN03C): exit code, printed output and the report.
 *
 * <p>In the original job the report program is the third step. The two steps before it are
 * mainframe utilities, not COBOL programs: one copies the transaction file, the other keeps the
 * transactions of the reporting period and sorts them by card number. So the job is given the
 * transaction file as it is stored, and the COBOL program is given the same transactions laid
 * out here by hand the way those two steps must leave them.
 */
@Tag("mobuild")
class TranreptJobEquivalenceTest {

    private static final NameRef<VsamFile> TRANSACT = NameRef.of("TRANSACT", VsamFile.class);
    private static final NameRef<FlatFile> TRANFILE = NameRef.of("TRANFILE", FlatFile.class);
    private static final NameRef<VsamFile> CARDXREF = NameRef.of("CARDXREF", VsamFile.class);
    private static final NameRef<VsamFile> TRANTYPE = NameRef.of("TRANTYPE", VsamFile.class);
    private static final NameRef<VsamFile> TRANCATG = NameRef.of("TRANCATG", VsamFile.class);
    private static final NameRef<FlatFile> DATEPARM = NameRef.of("DATEPARM", FlatFile.class);
    private static final NameRef<FlatFile> TRANREPT = NameRef.of("TRANREPT", FlatFile.class);

    private static final String CARD_A = "4000001234560001";
    private static final String CARD_B = "4000001234560002";
    private static final String CARD_C = "4000001234560003";

    /**
     * The datasets as TRANREPT.jcl names them, written out here and not taken from the job's own
     * definitions, so the job reading or writing any other dataset fails this test.
     */
    private static DataResourceBindings.Builder lookupsAndReport() {
        return DataResourceBindings.builder()
                .bind(CARDXREF, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", "CARDXREFIDX", 16))
                .bind(TRANTYPE, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.TRANTYPE.VSAM.KSDS", "TRANTYPEIDX", 2))
                .bind(TRANCATG, Disposition.INPUT, keyedFile("AWS.M2.CARDDEMO.TRANCATG.VSAM.KSDS", "TRANCATGIDX", 6))
                .bind(DATEPARM, Disposition.INPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.DATEPARM", Codecs.fixed(80)))
                .bind(TRANREPT, Disposition.OUTPUT,
                        new FlatFileDefinition("AWS.M2.CARDDEMO.TRANREPT(+1)", Codecs.fixed(133)));
    }

    private static VsamResourceDefinition keyedFile(String dataset, String index, int keyLength) {
        return new VsamResourceDefinition(dataset,
                VsamClusterDefinition.builder(index).primaryKey("pk", 0, keyLength).build());
    }

    /**
     * Twenty-four transactions in the reporting period, eight for each of three cards, stored in
     * transaction-id order so that the cards alternate, plus one transaction after the period.
     * Twenty-four lines is more than one report page, so the report has a page break, page
     * totals, a total for each card and a grand total.
     */
    @Test
    void reportOverSeveralCardsAndPages(@TempDir Path tmp) throws Exception {
        String[] cards = {CARD_A, CARD_B, CARD_C};
        List<byte[]> stored = new ArrayList<>();
        for (int i = 1; i <= 24; i++) {
            String amount = (i % 5 == 0 ? "-" : "") + i + "." + String.format("%02d", i);
            stored.add(transaction(i, cards[(i - 1) % 3], i % 2 == 0 ? "PS" : "RF", i % 2 == 0 ? 1 : 2,
                    amount, "2022-03-" + String.format("%02d", i)));
        }
        stored.add(transaction(25, CARD_A, "PS", 1, "999.99", "2022-08-01"));

        // As the report program must receive them: the period's transactions only, card by card,
        // each card's transactions in the order they were stored.
        List<byte[]> forTheReport = new ArrayList<>();
        for (String card : cards) {
            for (int i = 0; i < 24; i++) {
                if (cards[i % 3].equals(card)) {
                    forTheReport.add(stored.get(i));
                }
            }
        }

        List<RecordsChanged.Record> xrefs = List.of(xref(CARD_A, 1L), xref(CARD_B, 2L), xref(CARD_C, 3L));
        List<RecordsChanged.Record> types = List.of(type("PS", "PURCHASE SALE"), type("RF", "REFUND"));
        List<RecordsChanged.Record> categories =
                List.of(category("PS", 1, "GROCERIES"), category("RF", 2, "RETURNED GOODS"));
        List<byte[]> period = List.of(dateRange("2022-01-01", "2022-07-06"));

        ExecutionPlan cobolPlan = ExecutionPlan.builder()
                .bindings(lookupsAndReport()
                        .bind(TRANFILE, Disposition.INPUT,
                                new FlatFileDefinition("AWS.M2.CARDDEMO.TRANSACT.DALY(0)", Codecs.fixed(350)))
                        .build())
                .initialState(State.of(
                        RecordsContent.inOrder(TRANFILE, forTheReport),
                        RecordsContent.of(CARDXREF, xrefs),
                        RecordsContent.of(TRANTYPE, types),
                        RecordsContent.of(TRANCATG, categories),
                        RecordsContent.inOrder(DATEPARM, period),
                        Absent.of(TRANREPT)))
                .observe(ObservationRequest.records(TRANREPT))
                .build();
        Evidence cobol = JobProcess.cobolProgram("CBTRN03C", tmp.resolve("cobol")).running(cobolPlan).execute();
        assertThat(cobol.get(Exited.class).code())
                .as("COBOL exit code; stdout: %s; stderr: %s",
                        cobol.get(Console.class).stdoutText(), cobol.get(Console.class).stderrText())
                .isZero();
        assertThat(cobol.get(RecordsContent.class, TRANREPT).records().size())
                .as("report lines written by the COBOL: more than the 24 transactions")
                .isGreaterThan(24);

        State jobFiles = State.of(
                RecordsContent.of(TRANSACT, stored.stream().map(t -> keyed(t, 16)).toList()),
                RecordsContent.of(CARDXREF, xrefs),
                RecordsContent.of(TRANTYPE, types),
                RecordsContent.of(TRANCATG, categories),
                RecordsContent.inOrder(DATEPARM, period),
                Absent.of(TRANREPT));
        ExecutionPlan jobPlan = ExecutionPlan.builder()
                .bindings(lookupsAndReport()
                        .bind(TRANSACT, Disposition.INPUT,
                                keyedFile("AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", "TRANFILEIDX", 16))
                        .build())
                .initialState(jobFiles)
                .observe(ObservationRequest.records(TRANREPT))
                .build();
        Evidence job = JobProcess.of("TRANREPT", tmp.resolve("job")).running(jobPlan).execute();

        // The two runs start from different files (the job from the stored transactions, the
        // COBOL from the sorted ones), so the results are compared here one by one.
        assertThat(job.get(Exited.class).code())
                .as("job exit code; stdout: %s; stderr: %s",
                        job.get(Console.class).stdoutText(), job.get(Console.class).stderrText())
                .isEqualTo(cobol.get(Exited.class).code());
        assertThat(job.get(Console.class).stdoutText())
                .as("printed output")
                .isEqualTo(cobol.get(Console.class).stdoutText());
        assertThat(reportLines(job)).as("report").containsExactlyElementsOf(reportLines(cobol));
    }

    /** The report as text, one string per 133-byte line. */
    private static List<String> reportLines(Evidence run) {
        return run.get(RecordsContent.class, TRANREPT).records().stream()
                .map(line -> new String(line.bytes(), Charset.forName("IBM037")))
                .toList();
    }

    private static byte[] transaction(int number, String cardNum, String typeCd, int catCd,
            String amount, String date) {
        TransactionLayout t = new TransactionLayout();
        t.id().set(String.format("%016d", number));
        t.typeCode().set(typeCd);
        t.categoryCode().set(BigInteger.valueOf(catCd));
        t.source().set("ONLINE");
        t.description().set("TRANSACTION " + number);
        t.amount().set(new BigDecimal(amount));
        t.merchantId().set(BigInteger.valueOf(100000001L));
        t.merchantName().set("TEST MERCHANT");
        t.merchantCity().set("NEW YORK");
        t.merchantZip().set("10001");
        t.cardNumber().set(cardNum);
        t.originTimestamp().set(date + " 10:00:00.000000");
        t.processingTimestamp().set(date + " 10:00:00.000000");
        return t.getBytes();
    }

    private static RecordsChanged.Record xref(String cardNum, long acctId) {
        CardCrossReferenceLayout x = new CardCrossReferenceLayout();
        x.cardNumber().set(cardNum);
        x.customerNumber().set(BigInteger.valueOf(100L + acctId));
        x.accountNumber().set(BigInteger.valueOf(acctId));
        return keyed(x.getBytes(), 16);
    }

    private static RecordsChanged.Record type(String typeCd, String description) {
        TransactionTypeLayout t = new TransactionTypeLayout();
        t.typeCode().set(typeCd);
        t.description().set(description);
        return keyed(t.getBytes(), 2);
    }

    private static RecordsChanged.Record category(String typeCd, int catCd, String description) {
        TransactionCategoryLayout c = new TransactionCategoryLayout();
        c.key().typeCode().set(typeCd);
        c.key().categoryCode().set(BigInteger.valueOf(catCd));
        c.description().set(description);
        return keyed(c.getBytes(), 6);
    }

    /** The one record of the date-range file: start date, a space, end date, in 80 bytes. */
    private static byte[] dateRange(String startDate, String endDate) {
        DateParameterLayout range = new DateParameterLayout();
        range.startDate().set(startDate);
        range.endDate().set(endDate);
        return Arrays.copyOf(range.getBytes(), 80);
    }

    private static RecordsChanged.Record keyed(byte[] image, int keyLength) {
        return new RecordsChanged.Record(Arrays.copyOfRange(image, 0, keyLength), image);
    }
}
