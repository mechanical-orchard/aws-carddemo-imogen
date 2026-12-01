package carddemo.screens.coactvwc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DualLegTest;
import carddemo.harness.ScreenData;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.records.UserRecord;
import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import com.mechanicalorchard.screentest.api.Target;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

/**
 * What the tests of Account View (COACTVWC, map CACTVWA, transaction CAVW) share: the accounts,
 * customers and cross-references on file, the texts the program sends, and what one send of the
 * screen looks like as a whole.
 *
 * <p>The program builds the whole map anew on every send (1100-SCREEN-INIT starts from
 * LOW-VALUES and the map is sent with ERASE), so {@link Shown#on} asserts every one of the 37
 * fields each time: the header, the account number, the ten account fields, the eighteen
 * customer fields, the information line and the message line, and that the account number is
 * the one field that can be typed into.
 */
abstract class CoactvwcConversation extends DualLegTest {

    /** INFOMSG on every send (WS-PROMPT-FOR-INPUT). */
    static final String PROMPT = "Enter or update id of account to display";

    /** ERRMSG when no account number was supplied (NO-SEARCH-CRITERIA-RECEIVED). */
    static final String NO_INPUT = "No input received";

    /** ERRMSG of 2210-EDIT-ACCOUNT for a number that is not eleven digits or is all zeros; two blanks after "must". */
    static final String NOT_A_NUMBER = "Account Filter must  be a non-zero 11 digit number";

    static final List<String> ACCOUNT_FIELDS = List.of(
            "ACSTTUS", "ADTOPEN", "ACRDLIM", "AEXPDT", "ACSHLIM", "AREISDT", "ACURBAL", "ACRCYCR", "AADDGRP", "ACRCYDB");

    static final List<String> CUSTOMER_FIELDS = List.of(
            "ACSTNUM", "ACSTSSN", "ACSTDOB", "ACSTFCO", "ACSFNAM", "ACSMNAM", "ACSLNAM", "ACSADL1", "ACSSTTE",
            "ACSADL2", "ACSZIPC", "ACSCITY", "ACSCTRY", "ACSPHN1", "ACSGOVT", "ACSPHN2", "ACSEFTC", "ACSPFLG");

    private static final List<String> HEADER_AND_MESSAGE_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "INFOMSG", "ERRMSG");

    /**
     * ERRMSG of 9200-GETCARDXREF-BYACCT when no cross-reference has the account: the STRING is cut
     * at the 75 characters of WS-RETURN-MSG, after the fourth digit of the second response.
     */
    static String notInCrossReference(String account) {
        return "Account:" + account + " not found in Cross ref file.  Resp:000000013  Reas:0000";
    }

    /** ERRMSG of 9300-GETACCTDATA-BYACCT when no account record has the number; cut at 75 characters like the one above. */
    static String notInAccountMaster(String account) {
        return "Account:" + account + " not found in Acct Master file.Resp:000000013  Reas:0000";
    }

    /** ERRMSG of 9400-GETCUSTDATA-BYCUST when no customer record has the id; cut at 75 characters after the seventh digit. */
    static String notInCustomerMaster(String customer) {
        return "CustId:" + customer + " not found in customer master.Resp: 000000013  REAS:0000000";
    }

    // ------------------------------------------------------------------ the records on file

    /**
     * An account as ACCTDAT holds it, with what the screen makes of it.
     *
     * @param status ACCT-ACTIVE-STATUS
     * @param balance ACCT-CURR-BAL, and what ACURBAL shows of it through +ZZZ,ZZZ,ZZZ.99
     */
    record Account(String id, String status, String balance, String balanceShown, String limit, String limitShown,
            String cashLimit, String cashLimitShown, String cycleCredit, String cycleCreditShown, String cycleDebit,
            String cycleDebitShown, String opened, String expiry, String reissue, String group) {

        byte[] record() {
            AccountRecord record = new AccountRecord();
            record.setId(id);
            record.setActiveStatus(status);
            record.setCurrentBalance(new BigDecimal(balance));
            record.setCreditLimit(new BigDecimal(limit));
            record.setCashCreditLimit(new BigDecimal(cashLimit));
            record.setOpenDate(new StoredDate(opened));
            record.setExpirationDate(new StoredDate(expiry));
            record.setReissueDate(new StoredDate(reissue));
            record.setCurrentCycleCredit(new BigDecimal(cycleCredit));
            record.setCurrentCycleDebit(new BigDecimal(cycleDebit));
            record.setAddressZip("A000000000");
            record.setGroupId(group);
            return record.encode();
        }

        Account withStatus(String other) {
            return new Account(id, other, balance, balanceShown, limit, limitShown, cashLimit, cashLimitShown,
                    cycleCredit, cycleCreditShown, cycleDebit, cycleDebitShown, opened, expiry, reissue, group);
        }

        Account withBalance(String other, String shown) {
            return new Account(id, status, other, shown, limit, limitShown, cashLimit, cashLimitShown,
                    cycleCredit, cycleCreditShown, cycleDebit, cycleDebitShown, opened, expiry, reissue, group);
        }
    }

    /**
     * A customer as CUSTDAT holds it. The screen shows the first five characters of the ZIP, the
     * first thirteen of each phone number, the SSN cut 3-2-4 with hyphens and address line 3
     * under "City"; those are given as the screen shows them.
     */
    record Customer(String id, String firstName, String middleName, String lastName, String line1, String line2,
            String line3, String state, String country, String zip, String zipShown, String phone1, String phone1Shown,
            String phone2, String phone2Shown, String ssn, String ssnShown, String governmentId, String born,
            String eftAccount, String primaryHolder, String fico) {

        byte[] record() {
            CustomerRecord record = new CustomerRecord();
            record.setId(id);
            record.setFirstName(firstName);
            record.setMiddleName(middleName);
            record.setLastName(lastName);
            record.setAddressLine1(line1);
            record.setAddressLine2(line2);
            record.setAddressLine3(line3);
            record.setAddressStateCode(state);
            record.setAddressCountryCode(country);
            record.setAddressZip(zip);
            record.setPhoneNumber1(phone1);
            record.setPhoneNumber2(phone2);
            record.setSsn(ssn);
            record.setGovernmentIssuedId(governmentId);
            record.setDateOfBirth(new StoredDate(born));
            record.setEftAccountId(eftAccount);
            record.setPrimaryCardHolderIndicator(primaryHolder);
            record.setFicoCreditScore(fico);
            return record.encode();
        }

        Customer withFirstName(String other) {
            return new Customer(id, other, middleName, lastName, line1, line2, line3, state, country, zip, zipShown,
                    phone1, phone1Shown, phone2, phone2Shown, ssn, ssnShown, governmentId, born, eftAccount,
                    primaryHolder, fico);
        }
    }

    private static final String ZERO = "+           .00";

    /** Account 1 of the sample data, with its customer and its one card. */
    static final Account ACCOUNT_1 = new Account("00000000001", "Y", "194.00", "+        194.00",
            "2020.00", "+      2,020.00", "1020.00", "+      1,020.00", "0.00", ZERO, "0.00", ZERO,
            "2014-11-20", "2025-05-20", "2025-05-20", "");

    static final Customer CUSTOMER_1 = new Customer("000000001", "Immanuel", "Madeline", "Kessler",
            "618 Deshaun Route", "Apt. 802", "Altenwerthshire", "NC", "USA", "12546", "12546",
            "(908)119-8310", "(908)119-8310", "(373)693-8684", "(373)693-8684", "020973888", "020-97-3888",
            "00000000000049368437", "1961-06-08", "0053581756", "Y", "274");

    static final String CARD_1 = "9680294154603697";

    /** Account 2 of the sample data. */
    static final Account ACCOUNT_2 = new Account("00000000002", "Y", "158.00", "+        158.00",
            "6130.00", "+      6,130.00", "5448.00", "+      5,448.00", "0.00", ZERO, "0.00", ZERO,
            "2013-06-19", "2024-08-11", "2024-08-11", "");

    static final Customer CUSTOMER_2 = new Customer("000000002", "Enrico", "April", "Rosenbaum",
            "4917 Myrna Flats", "Apt. 453", "West Bernita", "IN", "USA", "22770", "22770",
            "(429)706-9510", "(429)706-9510", "(744)950-5272", "(744)950-5272", "587518382", "587-51-8382",
            "00000000000506210371", "1961-10-08", "0069194009", "Y", "268");

    static final String CARD_2 = "0923877193247330";

    /** Account 3 of the sample data; its customer has a ZIP of ten characters, of which the screen shows five. */
    static final Account ACCOUNT_3 = new Account("00000000003", "Y", "147.00", "+        147.00",
            "4909.00", "+      4,909.00", "538.00", "+        538.00", "0.00", ZERO, "0.00", ZERO,
            "2013-08-23", "2024-01-10", "2024-01-10", "");

    static final Customer CUSTOMER_3 = new Customer("000000003", "Larry", "Cody", "Homenick",
            "362 Esta Parks", "Apt. 390", "New Gladys", "GA", "USA", "19852-6716", "19852",
            "(950)396-9024", "(950)396-9024", "(685)168-8826", "(685)168-8826", "317460867", "317-46-0867",
            "00000000000052419303", "1987-11-30", "0006465789", "Y", "616");

    static final String CARD_3 = "3999169246375885";

    /** Account 50, the last of the sample data. */
    static final Account ACCOUNT_50 = new Account("00000000050", "Y", "492.00", "+        492.00",
            "6169.00", "+      6,169.00", "4587.00", "+      4,587.00", "0.00", ZERO, "0.00", ZERO,
            "2011-04-22", "2023-03-09", "2023-03-09", "");

    static final Customer CUSTOMER_50 = new Customer("000000050", "Aniya", "Alba", "Von",
            "1588 Nienow Cape", "Suite 187", "New Aricchester", "OR", "USA", "04257", "04257",
            "(325)301-0827", "(325)301-0827", "(493)985-9283", "(493)985-9283", "931248469", "931-24-8469",
            "00000000000030387824", "1960-12-01", "0074883577", "Y", "623");

    static final String CARD_50 = "0500024453765740";

    /**
     * An account that owes nothing but is owed: a negative balance and negative cycle totals,
     * the largest limit the picture of the screen can show in full, a fraction of a unit, a status
     * of N and a group. Its customer has an SSN and a FICO score of leading zeros, phone numbers
     * and a ZIP that fill their fields in the record, and text in mixed case.
     */
    static final Account ACCOUNT_60 = new Account("00000000060", "N", "-194.00", "-        194.00",
            "999999999.99", "+999,999,999.99", "0.05", "+           .05", "-0.01", "-           .01",
            "-50.25", "-         50.25", "0000-00-00", "9999-12-31", "not a date", "GOLD");

    static final Customer CUSTOMER_60 = new Customer("000000060", "mary-Ann", "d'Arcy", "O'Neil",
            "1 a Street; unit #2 (rear)", "c/o Mr. & Mrs. Smith", "saint-Jean-sur-Richelieu", "qc", "can",
            "12546-1234", "12546", "+1(908)119-8310", "+1(908)119-83", "001 908 119 831", "001 908 119 8",
            "000000001", "000-00-0001", "a-1/b.2", "0000-00-00", "A1B2C3D4E5", "N", "005");

    static final String CARD_60 = "4000000000000060";

    /**
     * An account whose amounts have ten integer digits, of which the screen shows the lower
     * nine: the largest and the smallest value the record can hold, and one billion.
     * Its status is a blank. Its customer fills every text field to its last position.
     */
    static final Account ACCOUNT_61 = new Account("00000000061", " ", "1234567890.12", "+234,567,890.12",
            "9999999999.99", "+999,999,999.99", "1000000000.00", ZERO, "-9999999999.99", "-999,999,999.99",
            "100.50", "+        100.50", "2024-02-29", "2023-02-30", "1999-13-01", "GOLDMEMBER");

    static final Customer CUSTOMER_61 = new Customer("000000061", "Maximiliana-Alexandrina-Q", "Bartholomew-Christopher-J",
            "Featherstonehaugh-Cholmon",
            "Flat 1234, Building 56, 7890 The Long Winding Road", "Second Floor West Wing behind the Blue Door, no 9",
            "Llanfairpwllgwyngyllgogerychwyrndrobwllllantysilio", "ZZ", "ZZZ",
            "9876543210", "98765", "(999)999-9999 x1", "(999)999-9999", "123456789012345", "1234567890123",
            "999999999", "999-99-9999", "GOVT-ID-0123456789-Z", "not a date", "9999999999", " ", "850");

    static final String CARD_61 = "4000000000000061";

    /** An account whose status is neither Y nor N and whose customer has a FICO score of zero. */
    static final Account ACCOUNT_62 = new Account("00000000062", "x", "0.00", ZERO,
            "0.00", ZERO, "0.00", ZERO, "0.00", ZERO, "0.00", ZERO, "", "", "", "");

    static final Customer CUSTOMER_62 = new Customer("000000062", "", "", "", "", "", "", "", "",
            "", "", "", "", "", "", "000000000", "000-00-0000", "", "", "", "x", "000");

    static final String CARD_62 = "4000000000000062";

    /** A cross-reference whose account is not on ACCTDAT; its customer is on CUSTDAT. */
    static final String ACCOUNT_WITHOUT_RECORD = "00000000070";

    static final Customer CUSTOMER_70 = new Customer("000000070", "Odalys", "Brook", "Wiegand",
            "77 Kiln Lane", "", "Port Emmett", "VT", "USA", "05401", "05401",
            "(802)555-0170", "(802)555-0170", "(802)555-0171", "(802)555-0171", "111223333", "111-22-3333",
            "00000000000000000070", "1970-07-07", "0000000070", "Y", "700");

    static final String CARD_70 = "4000000000000070";

    /** A cross-reference whose account is not on ACCTDAT and whose customer is not on CUSTDAT. */
    static final String ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER = "00000000071";

    static final String CUSTOMER_NOT_ON_FILE = "000000071";
    static final String CARD_71 = "4000000000000071";

    /** An account with its cross-reference whose customer is not on CUSTDAT. */
    static final Account ACCOUNT_72 = new Account("00000000072", "Y", "72.72", "+         72.72",
            "7200.00", "+      7,200.00", "720.00", "+        720.00", "7.20", "+          7.20", "0.72", "+           .72",
            "2020-07-02", "2027-07-31", "2024-07-31", "SILVER");

    static final String CUSTOMER_OF_72 = "000000072";
    static final String CARD_72 = "4000000000000072";

    /** An account on ACCTDAT that no cross-reference names. */
    static final Account ACCOUNT_73 = new Account("00000000073", "Y", "73.00", "+         73.00",
            "7300.00", "+      7,300.00", "730.00", "+        730.00", "0.00", ZERO, "0.00", ZERO,
            "2020-07-03", "2027-07-31", "2024-07-31", "");

    /** An account whose cross-reference names customer 2, who is also the customer of account 2. */
    static final Account ACCOUNT_74 = new Account("00000000074", "Y", "74.00", "+         74.00",
            "7400.00", "+      7,400.00", "740.00", "+        740.00", "0.00", ZERO, "0.00", ZERO,
            "2020-07-04", "2027-07-31", "2024-07-31", "");

    static final String CARD_74 = "4000000000000074";

    /** The largest account number: eleven nines, with its customer, the largest customer id. */
    static final Account ACCOUNT_99999999999 = new Account("99999999999", "Y", "9.99", "+          9.99",
            "99.00", "+         99.00", "9.00", "+          9.00", "0.00", ZERO, "0.00", ZERO,
            "2009-09-09", "2029-09-09", "2019-09-09", "");

    static final Customer CUSTOMER_999999999 = new Customer("999999999", "Nina", "Nona", "Nines",
            "9 Ninth Street", "", "Ninety Six", "SC", "USA", "29666", "29666",
            "(999)555-0199", "(999)555-0199", "", "", "999009999", "999-00-9999",
            "00000000000000000099", "1999-09-09", "0000000099", "Y", "799");

    static final String CARD_99999999999 = "9999999999999999";

    /**
     * What the ten account fields show when the customer was read and the account was not:
     * 1200-SETUP-SCREEN-VARS moves them from a record area nothing was read into, which shows as
     * an account record holding nothing: no text, and each amount '+           .00'.
     */
    static final Account ACCOUNT_NOT_READ = new Account("", "", "0.00", ZERO, "0.00", ZERO, "0.00", ZERO,
            "0.00", ZERO, "0.00", ZERO, "", "", "", "");

    /** An account that is on no file until a test adds it, with its customer and card. */
    static final Account ACCOUNT_99 = new Account("00000000099", "Y", "99.99", "+         99.99",
            "990.00", "+        990.00", "99.00", "+         99.00", "0.00", ZERO, "0.00", ZERO,
            "2024-01-15", "2029-01-31", "2024-01-15", "NEW");

    static final Customer CUSTOMER_99 = new Customer("000000099", "Nell", "", "Newcomer",
            "99 New Road", "", "Newtown", "NY", "USA", "10099", "10099",
            "(212)555-0199", "(212)555-0199", "", "", "099099099", "099-09-9099",
            "00000000000000000199", "1999-01-01", "0000000199", "Y", "699");

    static final String CARD_99 = "4000000000000099";

    /** An account number of eleven digits that is on no file. */
    static final String NO_SUCH_ACCOUNT = "00000000099";

    /** One record of the user file (SEC-USER-DATA of CSUSR01Y). */
    static byte[] user(String id, String type) {
        UserRecord record = new UserRecord();
        record.setId(id);
        record.setFirstName("TEST");
        record.setLastName("USER");
        record.setPassword("PASSWORD");
        record.setType(type);
        return record.encode();
    }

    /** One record of the cross-reference file (CARD-XREF-RECORD of CVACT03Y). */
    static byte[] crossReference(String cardNumber, String customerId, String accountId) {
        CardCrossReferenceRecord record = new CardCrossReferenceRecord();
        record.setCardNumber(cardNumber);
        record.setCustomerId(customerId);
        record.setAccountId(accountId);
        return record.encode();
    }

    @Override
    protected void seed(ScreenData data) {
        users(data);
        records(data);
    }

    /** A regular user and an administrator. */
    static void users(ScreenData data) {
        data.add(ScreenData.File.USRSEC, user("USER0001", "U"));
        data.add(ScreenData.File.USRSEC, user("ADMIN001", "A"));
    }

    /** The accounts, customers and cross-references every test starts with; each account has one card. */
    static void records(ScreenData data) {
        accounts(data);
        customers(data);
        crossReferences(data);
    }

    /** The accounts on ACCTDAT. */
    static void accounts(ScreenData data) {
        for (Account account : List.of(ACCOUNT_1, ACCOUNT_2, ACCOUNT_3, ACCOUNT_50, ACCOUNT_60, ACCOUNT_61,
                ACCOUNT_62, ACCOUNT_72, ACCOUNT_73, ACCOUNT_74, ACCOUNT_99999999999)) {
            data.add(ScreenData.File.ACCTDAT, account.record());
        }
    }

    /** The customers on CUSTDAT. */
    static void customers(ScreenData data) {
        for (Customer customer : List.of(CUSTOMER_1, CUSTOMER_2, CUSTOMER_3, CUSTOMER_50, CUSTOMER_60, CUSTOMER_61,
                CUSTOMER_62, CUSTOMER_70, CUSTOMER_999999999)) {
            data.add(ScreenData.File.CUSTDAT, customer.record());
        }
    }

    /** The cross-references on CCXREF: one card for each account. */
    static void crossReferences(ScreenData data) {
        data.add(ScreenData.File.CCXREF, crossReference(CARD_1, CUSTOMER_1.id(), ACCOUNT_1.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_2, CUSTOMER_2.id(), ACCOUNT_2.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_3, CUSTOMER_3.id(), ACCOUNT_3.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_50, CUSTOMER_50.id(), ACCOUNT_50.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_60, CUSTOMER_60.id(), ACCOUNT_60.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_61, CUSTOMER_61.id(), ACCOUNT_61.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_62, CUSTOMER_62.id(), ACCOUNT_62.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_70, CUSTOMER_70.id(), ACCOUNT_WITHOUT_RECORD));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_71, CUSTOMER_NOT_ON_FILE, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_72, CUSTOMER_OF_72, ACCOUNT_72.id()));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_74, CUSTOMER_2.id(), ACCOUNT_74.id()));
        data.add(ScreenData.File.CCXREF,
                crossReference(CARD_99999999999, CUSTOMER_999999999.id(), ACCOUNT_99999999999.id()));
    }

    // ------------------------------------------------------------------ records changed under the running application

    private static Path file(ScreenData.File file) {
        return file.in(dataDir());
    }

    /** The file the original reads cross-references by account from: the alternate index CXACAIX as a file of its own. */
    private static Path crossReferencesByAccount() {
        return dataDir().resolve("cxacaix.sqlite");
    }

    private static byte[] key(String key) {
        return key.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Rewrites an account record from under the running application. */
    static void rewriteAccount(Account account) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.readAt(key(account.id()));
            accounts.rewrite(account.record());
        }
    }

    /** Adds an account record from under the running application. */
    static void addAccount(Account account) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.write(account.record());
        }
    }

    /** Deletes an account record from under the running application. */
    static void deleteAccount(String id) throws Exception {
        try (VsamSqliteFile accounts = new VsamSqliteFile(file(ScreenData.File.ACCTDAT).toString())) {
            accounts.openIO("ACCTDAT");
            accounts.readAt(key(id));
            accounts.delete(key(id));
        }
    }

    /** Rewrites a customer record from under the running application. */
    static void rewriteCustomer(Customer customer) throws Exception {
        try (VsamSqliteFile customers = new VsamSqliteFile(file(ScreenData.File.CUSTDAT).toString())) {
            customers.openIO("CUSTDAT");
            customers.readAt(key(customer.id()));
            customers.rewrite(customer.record());
        }
    }

    /** Adds a customer record from under the running application. */
    static void addCustomer(Customer customer) throws Exception {
        try (VsamSqliteFile customers = new VsamSqliteFile(file(ScreenData.File.CUSTDAT).toString())) {
            customers.openIO("CUSTDAT");
            customers.write(customer.record());
        }
    }

    /** Deletes a customer record from under the running application. */
    static void deleteCustomer(String id) throws Exception {
        try (VsamSqliteFile customers = new VsamSqliteFile(file(ScreenData.File.CUSTDAT).toString())) {
            customers.openIO("CUSTDAT");
            customers.readAt(key(id));
            customers.delete(key(id));
        }
    }

    /**
     * Adds a cross-reference from under the running application, to the file itself and to the
     * file the original reads it from by account.
     */
    static void addCrossReference(String cardNumber, String customerId, String accountId) throws Exception {
        byte[] record = crossReference(cardNumber, customerId, accountId);
        try (VsamSqliteFile byCard = new VsamSqliteFile(file(ScreenData.File.CCXREF).toString())) {
            byCard.openIO("CCXREF");
            byCard.write(record);
        }
        try (VsamSqliteFile byAccount = new VsamSqliteFile(crossReferencesByAccount().toString())) {
            byAccount.openIO("CXACAIX");
            byAccount.write(record);
        }
    }

    /**
     * Deletes the cross-reference of a card and account from under the running application, from
     * the file itself and from the file the original reads it from by account.
     */
    static void deleteCrossReference(String cardNumber, String accountId) throws Exception {
        try (VsamSqliteFile byCard = new VsamSqliteFile(file(ScreenData.File.CCXREF).toString())) {
            byCard.openIO("CCXREF");
            byCard.readAt(key(cardNumber));
            byCard.delete(key(cardNumber));
        }
        try (VsamSqliteFile byAccount = new VsamSqliteFile(crossReferencesByAccount().toString())) {
            byAccount.openIO("CXACAIX");
            byAccount.readAt(key(accountId));
            byAccount.delete(key(accountId));
        }
    }

    /**
     * Takes a file away from under the running application: its records and the table that
     * holds them are removed, so that a request on it finds nothing to open.
     */
    static void takeAway(ScreenData.File file) throws Exception {
        dropTable(file(file), file.name());
        if (file == ScreenData.File.CCXREF) {
            dropTable(crossReferencesByAccount(), "CXACAIX");
        }
    }

    private static void dropTable(Path path, String table) throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(path.toString())) {
            if (admin.clusterExists(table)) {
                admin.deleteCluster(table);
            }
        }
    }

    /** Puts an empty file back where {@link #takeAway} took one. */
    static void putBackEmpty(ScreenData.File file) throws Exception {
        defineTable(file(file), file.name(), 0, file == ScreenData.File.ACCTDAT ? 11 : file == ScreenData.File.CUSTDAT ? 9 : 16);
        if (file == ScreenData.File.CCXREF) {
            defineTable(crossReferencesByAccount(), "CXACAIX", 25, 11);
        }
    }

    private static void defineTable(Path path, String table, int keyOffset, int keyLength) throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(path.toString())) {
            if (!admin.clusterExists(table)) {
                admin.defineCluster(VsamClusterDefinition.builder(table).primaryKey("pk", keyOffset, keyLength).build());
            }
        }
    }

    // ------------------------------------------------------------------ the conversation

    /** Signs on at the sign-on screen; every user of the fixture has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Signs on as the regular user and takes option 01 of the main menu: Account View as COMEN01C enters it. */
    static void openAccountView(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseAccountView(screen);
    }

    /** Takes option 01 of the main menu. */
    static void chooseAccountView(ScreenTestContext screen) {
        screen.fillIn("OPTION", "01");
        screen.pressEnter();
    }

    /** Types an account number and presses Enter. */
    static void lookUp(ScreenTestContext screen, String account) {
        screen.fillIn("ACCTSID", account);
        screen.pressEnter();
    }

    /** What a field that cannot be typed into shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /** What a field that can be typed into shows: blanks in front count, blanks behind do not. */
    static String typed(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').stripTrailing();
    }

    /**
     * The value expected of the account number as it can be read on the side that is showing.
     * On the original the field is read with the blanks in front of its value. On the Java the
     * page is read without them, so there the expected value is taken without them as well; that
     * a number refused with a blank in front is shown again with that blank is held on both sides
     * by the comparison of what the two show, which keeps blanks in front, and on the page itself
     * by CoactvwcWebTest.
     */
    static String asRead(ScreenTestContext screen, String expected) {
        return screen.getTarget() == Target.LEGACY ? expected : expected.stripLeading();
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("01. Account View", shown(screen, "OPTN001"), "OPTN001");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** The screen as a first display shows it: the header, nothing in any field, the prompt and no message. */
    static Shown prompt() {
        return new Shown();
    }

    /** The screen with an account and its customer shown and no message; ACCTSID shows the account's number. */
    static Shown showing(Account account, Customer customer) {
        return new Shown().number(account.id()).account(account).customer(customer);
    }

    /** One send of the screen: what each of its 37 fields shows. */
    static final class Shown {
        private String date = "01/15/24";
        private String time = "08:30:00";
        private String number = "";
        private Account account;
        private Customer customer;
        private String message = "";
        private String fileErrorFile;

        /** What ACCTSID shows. */
        Shown number(String value) {
            number = value;
            return this;
        }

        /** The ten account fields show this account. */
        Shown account(Account shownAccount) {
            account = shownAccount;
            return this;
        }

        /** The eighteen customer fields show this customer. */
        Shown customer(Customer shownCustomer) {
            customer = shownCustomer;
            return this;
        }

        /** The whole of ERRMSG. */
        Shown message(String text) {
            message = text;
            return this;
        }

        /**
         * ERRMSG is the message the three reads build of a response they have no arm for, here
         * of a file that is not there to be opened: 'File Error: READ     on ', the file name in
         * nine characters, ' returned RESP ', the response as nine digits and a blank, ',RESP2 '
         * and the second response as nine digits. The whole message is asserted on each side,
         * each with its own two responses: CICS answers a file that is not open with 19 and 60,
         * and so does the Java.
         *
         * @param file the file name the message carries: CXACAIX, ACCTDAT or CUSTDAT
         */
        Shown fileNotOpen(String file) {
            fileErrorFile = file;
            return this;
        }

        /** The date and time the header shows, as MM/DD/YY and HH:MM:SS. */
        Shown at(String curdate, String curtime) {
            date = curdate;
            time = curtime;
            return this;
        }

        /** Asserts that the screen showing is Account View exactly as described. */
        void on(ScreenTestContext screen) {
            screen.assertScreenId("COACTVWC");
            assertEquals("CAVW", shown(screen, "TRNNAME"), "TRNNAME");
            assertEquals("COACTVWC", shown(screen, "PGMNAME"), "PGMNAME");
            assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
            assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
            assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
            assertEquals(time, shown(screen, "CURTIME"), "CURTIME");
            assertEquals(asRead(screen, number), typed(screen, "ACCTSID"), "ACCTSID");

            Account a = account;
            assertEquals(a == null ? "" : a.status().strip(), shown(screen, "ACSTTUS"), "ACSTTUS");
            assertEquals(a == null ? "" : a.opened().strip(), shown(screen, "ADTOPEN"), "ADTOPEN");
            assertEquals(a == null ? "" : a.limitShown(), shown(screen, "ACRDLIM"), "ACRDLIM");
            assertEquals(a == null ? "" : a.expiry().strip(), shown(screen, "AEXPDT"), "AEXPDT");
            assertEquals(a == null ? "" : a.cashLimitShown(), shown(screen, "ACSHLIM"), "ACSHLIM");
            assertEquals(a == null ? "" : a.reissue().strip(), shown(screen, "AREISDT"), "AREISDT");
            assertEquals(a == null ? "" : a.balanceShown(), shown(screen, "ACURBAL"), "ACURBAL");
            assertEquals(a == null ? "" : a.cycleCreditShown(), shown(screen, "ACRCYCR"), "ACRCYCR");
            assertEquals(a == null ? "" : a.group().strip(), shown(screen, "AADDGRP"), "AADDGRP");
            assertEquals(a == null ? "" : a.cycleDebitShown(), shown(screen, "ACRCYDB"), "ACRCYDB");

            Customer c = customer;
            assertEquals(c == null ? "" : c.id(), shown(screen, "ACSTNUM"), "ACSTNUM");
            assertEquals(c == null ? "" : c.ssnShown(), shown(screen, "ACSTSSN"), "ACSTSSN");
            assertEquals(c == null ? "" : c.born().strip(), shown(screen, "ACSTDOB"), "ACSTDOB");
            assertEquals(c == null ? "" : c.fico(), shown(screen, "ACSTFCO"), "ACSTFCO");
            assertEquals(c == null ? "" : c.firstName().strip(), shown(screen, "ACSFNAM"), "ACSFNAM");
            assertEquals(c == null ? "" : c.middleName().strip(), shown(screen, "ACSMNAM"), "ACSMNAM");
            assertEquals(c == null ? "" : c.lastName().strip(), shown(screen, "ACSLNAM"), "ACSLNAM");
            assertEquals(c == null ? "" : c.line1().strip(), shown(screen, "ACSADL1"), "ACSADL1");
            assertEquals(c == null ? "" : c.state().strip(), shown(screen, "ACSSTTE"), "ACSSTTE");
            assertEquals(c == null ? "" : c.line2().strip(), shown(screen, "ACSADL2"), "ACSADL2");
            assertEquals(c == null ? "" : c.zipShown(), shown(screen, "ACSZIPC"), "ACSZIPC");
            assertEquals(c == null ? "" : c.line3().strip(), shown(screen, "ACSCITY"), "ACSCITY");
            assertEquals(c == null ? "" : c.country().strip(), shown(screen, "ACSCTRY"), "ACSCTRY");
            assertEquals(c == null ? "" : c.phone1Shown().strip(), shown(screen, "ACSPHN1"), "ACSPHN1");
            assertEquals(c == null ? "" : c.governmentId().strip(), shown(screen, "ACSGOVT"), "ACSGOVT");
            assertEquals(c == null ? "" : c.phone2Shown().strip(), shown(screen, "ACSPHN2"), "ACSPHN2");
            assertEquals(c == null ? "" : c.eftAccount().strip(), shown(screen, "ACSEFTC"), "ACSEFTC");
            assertEquals(c == null ? "" : c.primaryHolder().strip(), shown(screen, "ACSPFLG"), "ACSPFLG");

            assertEquals(PROMPT, shown(screen, "INFOMSG"), "INFOMSG");
            if (fileErrorFile != null) {
                String responses = screen.getTarget() == Target.LEGACY
                        ? "RESP 000000017 ,RESP2 000000000" : "RESP 000000019 ,RESP2 000000060";
                assertEquals("File Error: READ     on " + (fileErrorFile + "         ").substring(0, 9) + " returned " + responses,
                        shown(screen, "ERRMSG"), "ERRMSG");
            } else {
                assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
                if (message.isEmpty()) {
                    screen.assertNoMessage();
                }
            }

            screen.assertEditable("ACCTSID");
            for (String field : HEADER_AND_MESSAGE_FIELDS) {
                screen.assertNotEditable(field);
            }
            for (String field : ACCOUNT_FIELDS) {
                screen.assertNotEditable(field);
            }
            for (String field : CUSTOMER_FIELDS) {
                screen.assertNotEditable(field);
            }
        }
    }
}
