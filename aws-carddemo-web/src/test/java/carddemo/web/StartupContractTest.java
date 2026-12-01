package carddemo.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.DataDump;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.harness.WebApp;
import carddemo.harness.contract.WebClient;
import carddemo.web.data.AccountRepository;
import carddemo.web.data.CardCrossReferenceRepository;
import carddemo.web.data.CardRepository;
import carddemo.web.data.CustomerRepository;
import carddemo.web.data.DataFiles;
import carddemo.web.data.FileStatus;
import carddemo.web.data.ReadResult;
import carddemo.web.data.SampleDataLoader;
import carddemo.web.data.TransactionRepository;
import carddemo.web.data.UserRepository;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * What the application is started with: the properties the screen tests start it with are
 * honored, the sample data loads, and records written as test fixtures or loaded as sample data
 * read correctly through the repositories.
 */
class StartupContractTest {

    private static ConfigurableApplicationContext context(WebApp app) throws Exception {
        java.lang.reflect.Field field = WebApp.class.getDeclaredField("context");
        field.setAccessible(true);
        return (ConfigurableApplicationContext) field.get(app);
    }

    /** Started the way the screen tests start it, the application uses their directory, clock, queue file and names. */
    @Test
    void thePropertiesOfTheScreenTestsAreHonored(@TempDir Path dir) throws Exception {
        new ScreenData(dir).write();
        try (WebApp app = WebApp.start(dir)) {
            ConfigurableApplicationContext context = context(app);
            assertTrue(app.baseUrl().matches("http://127\\.0\\.0\\.1:[1-9][0-9]+"), app.baseUrl());
            assertEquals(dir.toAbsolutePath(), context.getBean(DataFiles.class).directory());
            assertEquals(Instant.parse("2024-01-15T08:30:00Z"), context.getBean(Clock.class).instant());
            SystemSettings region = context.getBean(SystemSettings.class);
            assertEquals("CARDDEMO", region.applicationId());
            assertEquals("CICS", region.systemId());
            assertEquals(dir.resolve("JOBS.queue").toAbsolutePath(), region.submittedJobsFile());
            assertEquals(FileStatus.NOT_FOUND, context.getBean(UserRepository.class).read("NOBODY").status());
        }
    }

    /** Other values given at start-up are taken, and the defaults apply when nothing is given. */
    @Test
    void regionNamesAndQueueFileComeFromTheStartUpProperties(@TempDir Path dir) throws Exception {
        try (WebApp app = WebApp.start(dir, Map.of("carddemo.system.applid", "REGION01", "carddemo.system.sysid", "SYS1",
                "carddemo.jobs.queue-file", dir.resolve("jobs.txt").toString()))) {
            SystemSettings region = context(app).getBean(SystemSettings.class);
            assertEquals("REGION01", region.applicationId());
            assertEquals("SYS1", region.systemId());
            assertEquals(dir.resolve("jobs.txt").toAbsolutePath(), region.submittedJobsFile());
        }
        try (ConfigurableApplicationContext plain = new SpringApplicationBuilder(CarddemoWebApplication.class)
                .properties(Map.of("server.port", "0", "carddemo.data.dir", dir.toString())).run()) {
            SystemSettings region = plain.getBean(SystemSettings.class);
            assertEquals("CARDDEMO", region.applicationId());
            assertEquals("CICS", region.systemId());
            assertEquals(dir.resolve("JOBS.queue").toAbsolutePath(), region.submittedJobsFile());
            assertEquals(Clock.systemDefaultZone().getZone(), plain.getBean(Clock.class).getZone());
        }
    }

    /** The loader fills the six record files from AWS's sample files; the sample users can be read. */
    @Test
    void theSampleDataLoads(@TempDir Path dir) throws Exception {
        DataFiles files = new DataFiles(dir.resolve("data").toString());
        new SampleDataLoader(files, true).run(new DefaultApplicationArguments());
        Map<String, Map<String, String>> loaded = DataDump.of(files.directory());
        assertEquals(10, loaded.get("USRSEC").size());
        assertEquals(50, loaded.get("ACCTDAT").size());
        assertEquals(50, loaded.get("CARDDAT").size());
        assertEquals(50, loaded.get("CCXREF").size());
        assertEquals(50, loaded.get("CUSTDAT").size());
        assertEquals(300, loaded.get("TRANSACT").size());

        UserRecord admin = new UserRepository(files).read("ADMIN001").record();
        assertEquals("PASSWORD", admin.getPassword());
        assertEquals("A", admin.getType());
        assertEquals("U", new UserRepository(files).read("USER0001").record().getType());

        Path fixture = dir.resolve("fixture");
        SampleData.load(new ScreenData(fixture)).write();
        Map<String, Map<String, String>> fixtures = DataDump.of(fixture);
        for (String file : List.of("USRSEC", "ACCTDAT", "CARDDAT", "CCXREF", "CUSTDAT", "TRANSACT")) {
            assertEquals(fixtures.get(file), loaded.get(file), file + ": the same records as the test fixtures");
        }
    }

    /** Without the sample-data setting the loader leaves the data directory alone. */
    @Test
    void withoutTheSampleDataSettingNothingIsLoaded(@TempDir Path dir) throws Exception {
        DataFiles files = new DataFiles(dir.resolve("data").toString());
        new SampleDataLoader(files, false).run(new DefaultApplicationArguments());
        assertTrue(Files.notExists(files.directory()));
    }

    /**
     * The application started in-process with exactly the arguments of the start command
     * loads the sample data and answers: the root leads to the sign-on route and a sample user is
     * in the user file. The command itself is run by {@link StartCommandJourneyTest}.
     */
    @Test
    void theArgumentsOfTheStartCommandLoadTheSampleDataAndStart(@TempDir Path dir) throws Exception {
        String command = StartCommand.line();
        String arguments = command.substring(command.indexOf("-Dspring-boot.run.arguments=") + 28);
        List<String> args = new ArrayList<>(List.of(arguments.split(",")));
        args.add("--server.port=0");
        args.add("--carddemo.data.dir=" + dir);
        try (ConfigurableApplicationContext started = new SpringApplicationBuilder(CarddemoWebApplication.class)
                .run(args.toArray(String[]::new))) {
            String base = "http://127.0.0.1:" + started.getEnvironment().getProperty("local.server.port");
            WebClient.Response root = new WebClient(base).get("/");
            assertEquals("/signon", root.location());
            assertEquals(303, new WebClient(base).get("/menu").status());
            assertEquals("ADMIN001", started.getBean(UserRepository.class).read("ADMIN001").record().getId());
            assertEquals(300, DataDump.of(dir).get("TRANSACT").size());
        }
    }

    /** Sample records written as test fixtures read through the repositories with every field in place. */
    @Test
    void fixtureRecordsReadCorrectlyThroughTheRepositories(@TempDir Path dir) {
        SampleData.load(new ScreenData(dir)).write();
        DataFiles files = new DataFiles(dir.toString());

        AccountRecord account = new AccountRepository(files).read("00000000001").record();
        assertEquals("00000000001", account.getId());
        assertEquals("Y", account.getActiveStatus());
        assertEquals(new BigDecimal("194.00"), account.getCurrentBalance());
        assertEquals(new BigDecimal("2020.00"), account.getCreditLimit());
        assertEquals(new BigDecimal("1020.00"), account.getCashCreditLimit());
        assertEquals(Optional.of(LocalDate.of(2014, 11, 20)), account.getOpenDate().date());
        assertEquals("2025-05-20", account.getExpirationDate().text());
        assertEquals(Optional.of(LocalDate.of(2025, 5, 20)), account.getReissueDate().date());
        assertEquals(new BigDecimal("0.00"), account.getCurrentCycleCredit());
        assertEquals(new BigDecimal("0.00"), account.getCurrentCycleDebit());
        assertEquals("A000000000", account.getAddressZip());
        assertEquals("          ", account.getGroupId());

        ReadResult<CardCrossReferenceRecord> xref = new CardCrossReferenceRepository(files).readByAccount("00000000001");
        assertEquals(FileStatus.NORMAL, xref.status());
        assertEquals("9680294154603697", xref.record().getCardNumber());
        assertEquals("000000001", xref.record().getCustomerId());
        assertEquals("00000000001", new CardCrossReferenceRepository(files).read("9680294154603697").record().getAccountId());

        CardRecord card = new CardRepository(files).read("9680294154603697").record();
        assertEquals("00000000001", card.getAccountId());
        assertEquals("045", card.getCvvCode());
        assertEquals("Immanuel Kessler", card.getEmbossedName().stripTrailing());
        assertEquals(Optional.of(LocalDate.of(2025, 5, 20)), card.getExpirationDate().date());
        assertEquals("Y", card.getActiveStatus());
        assertEquals("9680294154603697", new CardRepository(files).readByAccount("00000000001").record().getNumber());

        CustomerRecord customer = new CustomerRepository(files).read("000000001").record();
        assertEquals("Immanuel", customer.getFirstName().stripTrailing());
        assertEquals("Madeline", customer.getMiddleName().stripTrailing());
        assertEquals("Kessler", customer.getLastName().stripTrailing());
        assertEquals("618 Deshaun Route", customer.getAddressLine1().stripTrailing());
        assertEquals("Apt. 802", customer.getAddressLine2().stripTrailing());
        assertEquals("Altenwerthshire", customer.getAddressLine3().stripTrailing());
        assertEquals("(908)119-8310  ", customer.getPhoneNumber1());
        assertEquals("(373)693-8684  ", customer.getPhoneNumber2());
        assertEquals("00000000000049368437", customer.getGovernmentIssuedId());
        assertEquals("0053581756", customer.getEftAccountId());
        assertEquals("NC", customer.getAddressStateCode());
        assertEquals("USA", customer.getAddressCountryCode());
        assertEquals("12546", customer.getAddressZip().stripTrailing());
        assertEquals("020973888", customer.getSsn());
        assertEquals(Optional.of(LocalDate.of(1961, 6, 8)), customer.getDateOfBirth().date());
        assertEquals("Y", customer.getPrimaryCardHolderIndicator());
        assertEquals("274", customer.getFicoCreditScore());

        TransactionRecord transaction = new TransactionRepository(files).read("0000000000683580").record();
        assertEquals("01", transaction.getTypeCode());
        assertEquals("0001", transaction.getCategoryCode());
        assertEquals("POS TERM", transaction.getSource().stripTrailing());
        assertEquals(new BigDecimal("504.77"), transaction.getAmount());
        assertEquals("800000000", transaction.getMerchantId());
        assertEquals("4859452612877065", transaction.getCardNumber());
        assertEquals("2022-06-10 19:27:53.000000", transaction.getOriginTimestamp());
        TransactionRepository transactions = new TransactionRepository(files);
        assertEquals(new BigDecimal("-919.00"), transactions.read("0000000001774260").record().getAmount());
        assertEquals(new BigDecimal("-56.77"), transactions.read("0000000016259484").record().getAmount());
    }
}
