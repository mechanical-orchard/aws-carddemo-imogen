package carddemo.screens.coactupc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.DataDump;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * What the tests of Account Update (COACTUPC, map CACTUPA, transaction CAUP) share: the accounts,
 * customers and cross-references on file, the texts the program sends, the six pages the screen
 * has, and what one send of the screen looks like as a whole.
 *
 * <p>The program builds the whole map anew on every send (3100-SCREEN-INIT starts from
 * LOW-VALUES and the map is sent with ERASE), so {@link #assertPage} asserts every field each
 * time: the header, the account number, the 42 detail fields, the information line, the message
 * line and the three legends, and which of the fields can be typed into.
 */
abstract class CoactupcConversation extends DualLegTest {

    // ------------------------------------------------------------------ texts of the program

    /** INFOMSG while no account is fetched (PROMPT-FOR-SEARCH-KEYS). */
    static final String ENTER_ACCOUNT = "Enter or update id of account to update";

    /** INFOMSG while the details can be typed over (PROMPT-FOR-CHANGES). */
    static final String UPDATE_DETAILS = "Update account details presented above.";

    /** INFOMSG once every edit has passed (PROMPT-FOR-CONFIRMATION); no blank behind the period. */
    static final String PRESS_F5 = "Changes validated.Press F5 to save";

    /** INFOMSG after a save (CONFIRM-UPDATE-SUCCESS). */
    static final String COMMITTED = "Changes committed to database";

    /** INFOMSG after a save that could not be made (INFORM-FAILURE). */
    static final String UNSUCCESSFUL = "Changes unsuccessful. Please try again";

    /** ERRMSG when no account number was supplied (NO-SEARCH-CRITERIA-RECEIVED). */
    static final String NO_INPUT = "No input received";

    /** ERRMSG of 1210-EDIT-ACCOUNT for a number that is not eleven digits or is all zeros. */
    static final String NOT_A_NUMBER = "Account Number if supplied must be a 11 digit Non-Zero Number";

    /** ERRMSG when the screen comes back as it was fetched (NO-CHANGES-DETECTED). */
    static final String NO_CHANGE = "No change detected with respect to values fetched.";

    /** ERRMSG when the account record cannot be read for update (COULD-NOT-LOCK-ACCT-FOR-UPDATE). */
    static final String NO_ACCOUNT_LOCK = "Could not lock account record for update";

    /** ERRMSG when the customer record cannot be read for update (COULD-NOT-LOCK-CUST-FOR-UPDATE). */
    static final String NO_CUSTOMER_LOCK = "Could not lock customer record for update";

    /** ERRMSG when a record differs from the one fetched (DATA-WAS-CHANGED-BEFORE-UPDATE). */
    static final String CHANGED_BY_SOMEONE_ELSE = "Record changed by some one else. Please review";

    static final String NO_MESSAGE = "";

    /**
     * ERRMSG of 9200-GETCARDXREF-BYACCT when no cross-reference has the account: the STRING is cut
     * at the 75 characters of WS-RETURN-MSG, after the fourth digit of the second response.
     */
    static String notInCrossReference(String account) {
        return "Account:" + account + " not found in Cross ref file.  Resp:000000013  Reas:0000";
    }

    /** ERRMSG of 9300-GETACCTDATA-BYACCT when no account record has the number; cut at 75 characters. */
    static String notInAccountMaster(String account) {
        return "Account:" + account + " not found in Acct Master file.Resp:000000013  Reas:0000";
    }

    /** ERRMSG of 9400-GETCUSTDATA-BYCUST when no customer record has the id; cut at 75 characters. */
    static String notInCustomerMaster(String customer) {
        return "CustId:" + customer + " not found in customer master.Resp: 000000013  REAS:0000000";
    }

    // ------------------------------------------------------------------ fields of the map

    /** The 42 fields below the account number, in the order of the map. */
    static final List<String> DETAIL_FIELDS = List.of(
            "ACSTTUS", "OPNYEAR", "OPNMON", "OPNDAY", "ACRDLIM", "EXPYEAR", "EXPMON", "EXPDAY", "ACSHLIM",
            "RISYEAR", "RISMON", "RISDAY", "ACURBAL", "ACRCYCR", "AADDGRP", "ACRCYDB", "ACSTNUM", "ACTSSN1",
            "ACTSSN2", "ACTSSN3", "DOBYEAR", "DOBMON", "DOBDAY", "ACSTFCO", "ACSFNAM", "ACSMNAM", "ACSLNAM",
            "ACSADL1", "ACSSTTE", "ACSADL2", "ACSZIPC", "ACSCITY", "ACSCTRY", "ACSPH1A", "ACSPH1B", "ACSPH1C",
            "ACSGOVT", "ACSPH2A", "ACSPH2B", "ACSPH2C", "ACSEFTC", "ACSPFLG");

    /** The two detail fields 3320-UNPROTECT-FEW-ATTRS keeps protected: customer id and country. */
    static final Set<String> NEVER_OPEN = Set.of("ACSTNUM", "ACSCTRY");

    /**
     * The eighteen fields the map fills from the right (JUSTIFY=(RIGHT) in COACTUP.bms), each with
     * its length: the year, month and day of the four dates and the area code, prefix and line
     * number of the two phone numbers. A value shorter than such a field reaches the program moved
     * to the right behind zeros; a value that fills the field reaches it as typed.
     */
    static final Map<String, Integer> FILLED_FROM_THE_RIGHT = filledFromTheRight();

    private static Map<String, Integer> filledFromTheRight() {
        Map<String, Integer> lengths = new LinkedHashMap<>();
        for (String date : List.of("OPN", "EXP", "RIS", "DOB")) {
            lengths.put(date + "YEAR", 4);
            lengths.put(date + "MON", 2);
            lengths.put(date + "DAY", 2);
        }
        for (String phone : List.of("ACSPH1", "ACSPH2")) {
            lengths.put(phone + "A", 3);
            lengths.put(phone + "B", 3);
            lengths.put(phone + "C", 4);
        }
        return Collections.unmodifiableMap(lengths);
    }

    /**
     * A value as it is typed to reach the program character for character: in a field the map
     * fills from the right, with blanks behind it to the end of the field ('*' in a year is typed
     * as '*' and three blanks, 'J' in a month as 'J' and a blank); in every other field as it is.
     */
    static String toTheEndOfTheField(String field, String value) {
        int length = FILLED_FROM_THE_RIGHT.getOrDefault(field, 0);
        return value + " ".repeat(Math.max(0, length - value.length()));
    }

    private static final List<String> HEADER_AND_LEGEND_FIELDS = List.of(
            "TRNNAME", "TITLE01", "CURDATE", "PGMNAME", "TITLE02", "CURTIME", "INFOMSG", "ERRMSG", "FKEYS", "FKEY05",
            "FKEY12");

    /** The pages of the screen, by what ACUP-CHANGE-ACTION holds when the map is sent. */
    enum Page {
        /** Nothing fetched: the account number is the one open field. */
        ASKING(ENTER_ACCOUNT, "", "", true, false),
        /** An account shown ('S'): 40 fields open, account number, customer id and country protected. */
        SHOWN(UPDATE_DETAILS, "", "", false, true),
        /** An edit failed ('E'): as shown, and the legend of F12 is visible. */
        REFUSED(UPDATE_DETAILS, "", "F12=Cancel", false, true),
        /** Every edit passed ('N'): every field protected, both legends visible. */
        VALIDATED(PRESS_F5, "F5=Save", "F12=Cancel", false, false),
        /** Saved ('C'): every field protected, both legends dark. */
        SAVED(COMMITTED, "", "", false, false),
        /** The save could not be made ('L' or 'F'): the account number open again, the legend of F12 visible. */
        FAILED(UNSUCCESSFUL, "", "F12=Cancel", true, false);

        final String info;
        final String f5;
        final String f12;
        final boolean numberOpen;
        final boolean detailsOpen;

        Page(String info, String f5, String f12, boolean numberOpen, boolean detailsOpen) {
            this.info = info;
            this.f5 = f5;
            this.f12 = f12;
            this.numberOpen = numberOpen;
            this.detailsOpen = detailsOpen;
        }
    }

    // ------------------------------------------------------------------ the records on file

    /** An account as ACCTDAT holds it, with what the five amount fields make of its amounts (+ZZZ,ZZZ,ZZZ.99). */
    static final class Account {
        String id;
        String status = "Y";
        String balance = "194.00";
        String balanceShown = "+        194.00";
        String limit = "2020.00";
        String limitShown = "+      2,020.00";
        String cashLimit = "1020.00";
        String cashLimitShown = "+      1,020.00";
        String cycleCredit = "0.00";
        String cycleCreditShown = "+           .00";
        String cycleDebit = "0.00";
        String cycleDebitShown = "+           .00";
        String opened = "2014-11-20";
        String expiry = "2025-05-20";
        String reissue = "2025-05-20";
        String zip = "A000000000";
        String group = "";

        Account(String id) {
            this.id = id;
        }

        /** A copy with something changed. */
        Account with(Consumer<Account> change) {
            Account a = new Account(id);
            a.status = status;
            a.balance = balance;
            a.balanceShown = balanceShown;
            a.limit = limit;
            a.limitShown = limitShown;
            a.cashLimit = cashLimit;
            a.cashLimitShown = cashLimitShown;
            a.cycleCredit = cycleCredit;
            a.cycleCreditShown = cycleCreditShown;
            a.cycleDebit = cycleDebit;
            a.cycleDebitShown = cycleDebitShown;
            a.opened = opened;
            a.expiry = expiry;
            a.reissue = reissue;
            a.zip = zip;
            a.group = group;
            change.accept(a);
            return a;
        }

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
            record.setAddressZip(zip);
            record.setGroupId(group);
            return record.encode();
        }
    }

    /** A customer as CUSTDAT holds it. */
    static final class Customer {
        String id;
        String firstName = "Immanuel";
        String middleName = "Madeline";
        String lastName = "Kessler";
        String line1 = "618 Deshaun Route";
        String line2 = "Apt. 802";
        String line3 = "Altenwerthshire";
        String state = "NY";
        String country = "USA";
        String zip = "12546";
        String phone1 = "(908)119-8310";
        String phone2 = "(212)693-8684";
        String ssn = "020973888";
        String governmentId = "00000000000049368437";
        String born = "1961-06-08";
        String eftAccount = "0053581756";
        String primaryHolder = "Y";
        String fico = "700";

        Customer(String id) {
            this.id = id;
        }

        /** A copy with something changed. */
        Customer with(Consumer<Customer> change) {
            Customer c = new Customer(id);
            c.firstName = firstName;
            c.middleName = middleName;
            c.lastName = lastName;
            c.line1 = line1;
            c.line2 = line2;
            c.line3 = line3;
            c.state = state;
            c.country = country;
            c.zip = zip;
            c.phone1 = phone1;
            c.phone2 = phone2;
            c.ssn = ssn;
            c.governmentId = governmentId;
            c.born = born;
            c.eftAccount = eftAccount;
            c.primaryHolder = primaryHolder;
            c.fico = fico;
            change.accept(c);
            return c;
        }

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
    }

    private static final String ZERO = "+           .00";

    /**
     * Account 1 with a group, and its customer with a FICO score of 700, the state NY for the zip
     * 12546 and the area code 212 for the second phone: a pair that passes every edit of the
     * screen as stored and has no blank field.
     */
    static final Account ACCOUNT_1 = new Account("00000000001").with(a -> a.group = "GRP0000001");

    static final Customer CUSTOMER_1 = new Customer("000000001");

    static final String CARD_1 = "9680294154603697";

    /**
     * Account 1 and customer 1 as the sample files of the application have them: no group, a FICO
     * score of 274, the state NC with the zip 12546 and the area code 373, none of which the
     * edits of the screen accept.
     */
    static final Account SAMPLE_ACCOUNT_1 = new Account("00000000001");

    static final Customer SAMPLE_CUSTOMER_1 = new Customer("000000001").with(c -> {
        c.state = "NC";
        c.phone2 = "(373)693-8684";
        c.fico = "274";
    });

    /** Account 2 of the sample files and its customer. */
    static final Account ACCOUNT_2 = new Account("00000000002").with(a -> {
        a.balance = "158.00";
        a.balanceShown = "+        158.00";
        a.limit = "6130.00";
        a.limitShown = "+      6,130.00";
        a.cashLimit = "5448.00";
        a.cashLimitShown = "+      5,448.00";
        a.opened = "2013-06-19";
        a.expiry = "2024-08-11";
        a.reissue = "2024-08-11";
    });

    static final Customer CUSTOMER_2 = new Customer("000000002").with(c -> {
        c.firstName = "Enrico";
        c.middleName = "April";
        c.lastName = "Rosenbaum";
        c.line1 = "4917 Myrna Flats";
        c.line2 = "Apt. 453";
        c.line3 = "West Bernita";
        c.state = "IN";
        c.zip = "22770";
        c.phone1 = "(429)706-9510";
        c.phone2 = "(744)950-5272";
        c.ssn = "587518382";
        c.governmentId = "00000000000506210371";
        c.born = "1961-10-08";
        c.eftAccount = "0069194009";
        c.fico = "268";
    });

    static final String CARD_2 = "0923877193247330";

    /**
     * An account that is owed money: a negative balance and negative cycle totals, the largest
     * limit the picture of the screen shows in full, a fraction of a unit, the status N and
     * dates at both ends of what the edits accept. Its customer passes every edit.
     */
    static final Account ACCOUNT_60 = new Account("00000000060").with(a -> {
        a.status = "N";
        a.balance = "-194.00";
        a.balanceShown = "-        194.00";
        a.limit = "999999999.99";
        a.limitShown = "+999,999,999.99";
        a.cashLimit = "0.05";
        a.cashLimitShown = "+           .05";
        a.cycleCredit = "-0.01";
        a.cycleCreditShown = "-           .01";
        a.cycleDebit = "-1234.56";
        a.cycleDebitShown = "-      1,234.56";
        a.opened = "1900-01-01";
        a.expiry = "2099-12-31";
        a.reissue = "2024-02-29";
        a.group = "GOLD";
    });

    static final Customer CUSTOMER_60 = new Customer("000000060").with(c -> {
        c.firstName = "Mary Ann";
        c.middleName = "de la";
        c.lastName = "Cruz";
        c.ssn = "001010001";
        c.born = "2000-02-29";
        c.primaryHolder = "N";
        c.fico = "300";
    });

    static final String CARD_60 = "4000000000000060";

    /**
     * An account whose amounts have ten digits before the point, of which the screen shows the
     * lower nine. Its customer passes every edit.
     */
    static final Account ACCOUNT_61 = new Account("00000000061").with(a -> {
        a.balance = "9999999999.99";
        a.balanceShown = "+999,999,999.99";
        a.limit = "1234567890.12";
        a.limitShown = "+234,567,890.12";
        a.cashLimit = "1000000000.00";
        a.cashLimitShown = ZERO;
        a.cycleCredit = "-9999999999.99";
        a.cycleCreditShown = "-999,999,999.99";
        a.cycleDebit = "100.50";
        a.cycleDebitShown = "+        100.50";
        a.group = "GOLDMEMBER";
    });

    static final Customer CUSTOMER_61 = new Customer("000000061").with(c -> c.fico = "850");

    static final String CARD_61 = "4000000000000061";

    /** A cross-reference whose account is not on ACCTDAT; its customer is on CUSTDAT. */
    static final String ACCOUNT_WITHOUT_RECORD = "00000000070";

    static final Customer CUSTOMER_70 = new Customer("000000070");

    static final String CARD_70 = "4000000000000070";

    /** A cross-reference whose account is not on ACCTDAT and whose customer is not on CUSTDAT. */
    static final String ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER = "00000000071";

    static final String CARD_71 = "4000000000000071";

    /** An account with its cross-reference whose customer is not on CUSTDAT. */
    static final Account ACCOUNT_72 = new Account("00000000072").with(a -> a.group = "SILVER");

    static final String CUSTOMER_OF_72 = "000000072";
    static final String CARD_72 = "4000000000000072";

    /** An account on ACCTDAT that no cross-reference names. */
    static final Account ACCOUNT_73 = new Account("00000000073");

    /** An account whose customer has no country on file. */
    static final Account ACCOUNT_80 = new Account("00000000080").with(a -> a.group = "GRP0000080");

    static final Customer CUSTOMER_80 = new Customer("000000080").with(c -> c.country = "");

    static final String CARD_80 = "4000000000000080";

    /** An account whose customer has a country on file that is not three letters. */
    static final Account ACCOUNT_81 = new Account("00000000081").with(a -> a.group = "GRP0000081");

    static final Customer CUSTOMER_81 = new Customer("000000081").with(c -> c.country = "U1A");

    static final String CARD_81 = "4000000000000081";

    /**
     * An account and a customer in which every field the screen does not ask for is blank on
     * file: group, middle name, address line 2, government id and the second phone. Everything
     * else passes the edits.
     */
    static final Account ACCOUNT_82 = new Account("00000000082");

    static final Customer CUSTOMER_82 = new Customer("000000082").with(c -> {
        c.middleName = "";
        c.line2 = "";
        c.governmentId = "";
        c.phone2 = "";
    });

    static final String CARD_82 = "4000000000000082";

    /**
     * An account whose stored values do not have the usual shape: dates with other separators,
     * and a customer with a phone number stored as ten digits and a zip of ten characters.
     */
    static final Account ACCOUNT_83 = new Account("00000000083").with(a -> {
        a.opened = "2014/11/20";
        a.expiry = "2025.05.20";
        a.reissue = "20250520";
        a.group = "GRP0000083";
    });

    static final Customer CUSTOMER_83 = new Customer("000000083").with(c -> {
        c.state = "PA";
        c.zip = "19852-6716";
        c.phone1 = "9081198310";
    });

    static final String CARD_83 = "4000000000000083";

    /** The largest account number, with the largest customer id. */
    static final Account ACCOUNT_99999999999 = new Account("99999999999").with(a -> a.group = "NINES");

    static final Customer CUSTOMER_999999999 = new Customer("999999999");

    static final String CARD_99999999999 = "9999999999999999";

    /** An account number of eleven digits that is on no file until a test adds it. */
    static final String NO_SUCH_ACCOUNT = "00000000099";

    static final Account ACCOUNT_99 = new Account(NO_SUCH_ACCOUNT).with(a -> a.group = "NEW");

    static final Customer CUSTOMER_99 = new Customer("000000099").with(c -> c.firstName = "Nell");

    static final String CARD_99 = "4000000000000099";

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
        for (Account account : List.of(ACCOUNT_1, ACCOUNT_2, ACCOUNT_60, ACCOUNT_61, ACCOUNT_72, ACCOUNT_73,
                ACCOUNT_80, ACCOUNT_81, ACCOUNT_82, ACCOUNT_83, ACCOUNT_99999999999)) {
            data.add(ScreenData.File.ACCTDAT, account.record());
        }
        for (Customer customer : List.of(CUSTOMER_1, CUSTOMER_2, CUSTOMER_60, CUSTOMER_61, CUSTOMER_70,
                CUSTOMER_80, CUSTOMER_81, CUSTOMER_82, CUSTOMER_83, CUSTOMER_999999999)) {
            data.add(ScreenData.File.CUSTDAT, customer.record());
        }
        data.add(ScreenData.File.CCXREF, crossReference(CARD_1, CUSTOMER_1.id, ACCOUNT_1.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_2, CUSTOMER_2.id, ACCOUNT_2.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_60, CUSTOMER_60.id, ACCOUNT_60.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_61, CUSTOMER_61.id, ACCOUNT_61.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_70, CUSTOMER_70.id, ACCOUNT_WITHOUT_RECORD));
        data.add(ScreenData.File.CCXREF,
                crossReference(CARD_71, "000000071", ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_72, CUSTOMER_OF_72, ACCOUNT_72.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_80, CUSTOMER_80.id, ACCOUNT_80.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_81, CUSTOMER_81.id, ACCOUNT_81.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_82, CUSTOMER_82.id, ACCOUNT_82.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_83, CUSTOMER_83.id, ACCOUNT_83.id));
        data.add(ScreenData.File.CCXREF,
                crossReference(CARD_99999999999, CUSTOMER_999999999.id, ACCOUNT_99999999999.id));
    }

    /** The users, and account 1 and 2 with their customers as the sample files have them. */
    static void sample(ScreenData data) {
        users(data);
        data.add(ScreenData.File.ACCTDAT, SAMPLE_ACCOUNT_1.record());
        data.add(ScreenData.File.ACCTDAT, ACCOUNT_2.record());
        data.add(ScreenData.File.CUSTDAT, SAMPLE_CUSTOMER_1.record());
        data.add(ScreenData.File.CUSTDAT, CUSTOMER_2.record());
        data.add(ScreenData.File.CCXREF, crossReference(CARD_1, SAMPLE_CUSTOMER_1.id, SAMPLE_ACCOUNT_1.id));
        data.add(ScreenData.File.CCXREF, crossReference(CARD_2, CUSTOMER_2.id, ACCOUNT_2.id));
    }

    // ------------------------------------------------------------------ records changed under the running application

    private static byte[] key(String key) {
        return key.getBytes(StandardCharsets.ISO_8859_1);
    }

    private interface Change {
        void on(VsamSqliteFile file) throws Exception;
    }

    private static void change(Path dir, ScreenData.File file, Change change) throws Exception {
        try (VsamSqliteFile records = new VsamSqliteFile(file.in(dir).toString())) {
            records.openIO(file.name());
            change.on(records);
        }
    }

    /**
     * The same for the file the original reads cross-references by account from: the alternate
     * index CXACAIX as a file of its own.
     */
    private static void changeByAccount(Path dir, Change change) throws Exception {
        try (VsamSqliteFile records = new VsamSqliteFile(dir.resolve("cxacaix.sqlite").toString())) {
            records.openIO("CXACAIX");
            change.on(records);
        }
    }

    /** Rewrites an account record from under the running application, as another user's save would. */
    static void rewriteAccount(Account account) throws Exception {
        rewriteAccount(dataDir(), account);
    }

    /** Rewrites an account record of a directory of data files. */
    static void rewriteAccount(Path dir, Account account) throws Exception {
        change(dir, ScreenData.File.ACCTDAT, accounts -> {
            accounts.readAt(key(account.id));
            accounts.rewrite(account.record());
        });
    }

    /** Adds an account record from under the running application. */
    static void addAccount(Account account) throws Exception {
        change(dataDir(), ScreenData.File.ACCTDAT, accounts -> accounts.write(account.record()));
    }

    /** Deletes an account record from under the running application. */
    static void deleteAccount(String id) throws Exception {
        deleteAccount(dataDir(), id);
    }

    /** Deletes an account record of a directory of data files. */
    static void deleteAccount(Path dir, String id) throws Exception {
        change(dir, ScreenData.File.ACCTDAT, accounts -> {
            accounts.readAt(key(id));
            accounts.delete(key(id));
        });
    }

    /** Rewrites a customer record from under the running application. */
    static void rewriteCustomer(Customer customer) throws Exception {
        rewriteCustomer(dataDir(), customer);
    }

    /** Rewrites a customer record of a directory of data files. */
    static void rewriteCustomer(Path dir, Customer customer) throws Exception {
        change(dir, ScreenData.File.CUSTDAT, customers -> {
            customers.readAt(key(customer.id));
            customers.rewrite(customer.record());
        });
    }

    /** Adds a customer record from under the running application. */
    static void addCustomer(Customer customer) throws Exception {
        change(dataDir(), ScreenData.File.CUSTDAT, customers -> customers.write(customer.record()));
    }

    /** Deletes a customer record from under the running application. */
    static void deleteCustomer(String id) throws Exception {
        deleteCustomer(dataDir(), id);
    }

    /** Deletes a customer record of a directory of data files. */
    static void deleteCustomer(Path dir, String id) throws Exception {
        change(dir, ScreenData.File.CUSTDAT, customers -> {
            customers.readAt(key(id));
            customers.delete(key(id));
        });
    }

    /**
     * Adds a cross-reference from under the running application, to the file itself and to the
     * file the original reads it from by account.
     */
    static void addCrossReference(String cardNumber, String customerId, String accountId) throws Exception {
        byte[] record = crossReference(cardNumber, customerId, accountId);
        change(dataDir(), ScreenData.File.CCXREF, byCard -> byCard.write(record));
        changeByAccount(dataDir(), byAccount -> byAccount.write(record));
    }

    /**
     * Deletes the cross-reference of a card and account from under the running application, from
     * the file itself and from the file the original reads it from by account.
     */
    static void deleteCrossReference(String cardNumber, String accountId) throws Exception {
        change(dataDir(), ScreenData.File.CCXREF, byCard -> {
            byCard.readAt(key(cardNumber));
            byCard.delete(key(cardNumber));
        });
        changeByAccount(dataDir(), byAccount -> {
            byAccount.readAt(key(accountId));
            byAccount.delete(key(accountId));
        });
    }

    /**
     * Takes a file away from under the running application: its records and the table that
     * holds them are removed, so that a request on it finds nothing to open.
     */
    static void takeAway(ScreenData.File file) throws Exception {
        takeAway(dataDir(), file);
    }

    /** Takes a file of a directory of data files away. */
    static void takeAway(Path dir, ScreenData.File file) throws Exception {
        dropTable(file.in(dir), file.name());
        if (file == ScreenData.File.CCXREF) {
            dropTable(dir.resolve("cxacaix.sqlite"), "CXACAIX");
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
        Path dir = dataDir();
        defineTable(file.in(dir), file.name(), 0,
                file == ScreenData.File.ACCTDAT ? 11 : file == ScreenData.File.CUSTDAT ? 9 : 16);
        if (file == ScreenData.File.CCXREF) {
            defineTable(dir.resolve("cxacaix.sqlite"), "CXACAIX", 25, 11);
        }
    }

    private static void defineTable(Path path, String table, int keyOffset, int keyLength) throws Exception {
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(path.toString())) {
            if (!admin.clusterExists(table)) {
                admin.defineCluster(VsamClusterDefinition.builder(table).primaryKey("pk", keyOffset, keyLength).build());
            }
        }
    }

    /** Every record of every data file as it is now, as hex, by file and key. */
    static Map<String, Map<String, String>> everyRecord() {
        return DataDump.of(dataDir());
    }

    // ------------------------------------------------------------------ what the 43 input fields show

    /** What the account number and the 42 detail fields show on one send of the screen. */
    static final class Shown {
        private final Map<String, String> values = new LinkedHashMap<>();

        private Shown() {
            values.put("ACCTSID", "");
            for (String field : DETAIL_FIELDS) {
                values.put(field, "");
            }
        }

        /** A copy in which the named fields show other values: field, value, field, value. */
        Shown with(String... fieldsAndValues) {
            Shown copy = new Shown();
            copy.values.putAll(values);
            for (int i = 0; i < fieldsAndValues.length; i += 2) {
                if (!copy.values.containsKey(fieldsAndValues[i])) {
                    throw new IllegalArgumentException("not an input field of the map: " + fieldsAndValues[i]);
                }
                copy.values.put(fieldsAndValues[i], fieldsAndValues[i + 1]);
            }
            return copy;
        }

        String of(String field) {
            return values.get(field);
        }
    }

    /**
     * The fields as the program sends them when it supplies nothing: all empty, and the three
     * parts of the SSN showing the INITIAL of the map, 999, 99 and 9999.
     */
    static final Shown NOTHING = new Shown().with("ACTSSN1", "999", "ACTSSN2", "99", "ACTSSN3", "9999");

    /** The fields with nothing fetched and this in the account number. */
    static Shown number(String accountNumber) {
        return NOTHING.with("ACCTSID", accountNumber);
    }

    /**
     * The fields showing an account and its customer as 9500-STORE-FETCHED-DATA cuts the records:
     * positions 1-4, 6-7 and 9-10 of a stored date, 3, 2 and 4 digits of the SSN, positions 2-4,
     * 6-8 and 10-13 of a phone number, the first five characters of the zip, address line 3 as
     * the city.
     */
    static Shown showing(Account a, Customer c) {
        return account(new Shown().with("ACCTSID", a.id), a).with(
                "ACSTNUM", c.id,
                "ACTSSN1", c.ssn.substring(0, 3), "ACTSSN2", c.ssn.substring(3, 5), "ACTSSN3", c.ssn.substring(5),
                "DOBYEAR", cut(c.born, 0, 4), "DOBMON", cut(c.born, 5, 7), "DOBDAY", cut(c.born, 8, 10),
                "ACSTFCO", c.fico, "ACSFNAM", c.firstName, "ACSMNAM", c.middleName, "ACSLNAM", c.lastName,
                "ACSADL1", c.line1, "ACSSTTE", c.state, "ACSADL2", c.line2, "ACSZIPC", cut(c.zip, 0, 5),
                "ACSCITY", c.line3, "ACSCTRY", c.country,
                "ACSPH1A", cut(c.phone1, 1, 4), "ACSPH1B", cut(c.phone1, 5, 8), "ACSPH1C", cut(c.phone1, 9, 13),
                "ACSGOVT", c.governmentId,
                "ACSPH2A", cut(c.phone2, 1, 4), "ACSPH2B", cut(c.phone2, 5, 8), "ACSPH2C", cut(c.phone2, 9, 13),
                "ACSEFTC", c.eftAccount, "ACSPFLG", c.primaryHolder);
    }

    private static Shown account(Shown shown, Account a) {
        return shown.with(
                "ACSTTUS", a.status,
                "OPNYEAR", cut(a.opened, 0, 4), "OPNMON", cut(a.opened, 5, 7), "OPNDAY", cut(a.opened, 8, 10),
                "ACRDLIM", a.limitShown,
                "EXPYEAR", cut(a.expiry, 0, 4), "EXPMON", cut(a.expiry, 5, 7), "EXPDAY", cut(a.expiry, 8, 10),
                "ACSHLIM", a.cashLimitShown,
                "RISYEAR", cut(a.reissue, 0, 4), "RISMON", cut(a.reissue, 5, 7), "RISDAY", cut(a.reissue, 8, 10),
                "ACURBAL", a.balanceShown, "ACRCYCR", a.cycleCreditShown, "AADDGRP", a.group,
                "ACRCYDB", a.cycleDebitShown);
    }

    private static String cut(String stored, int from, int to) {
        String padded = stored + " ".repeat(Math.max(0, to - stored.length()));
        return padded.substring(from, to).strip();
    }

    /**
     * The 36 open fields that must be supplied, in the order of the edits, each with the whole
     * message of its edit when it is the one field left empty beside an otherwise complete screen.
     * The name of the current cycle credit is cut to the 25 characters of WS-EDIT-VARIABLE-NAME.
     * A part of a phone number must be supplied only while another part of that number is.
     */
    static final Map<String, String> MUST_BE_SUPPLIED = mustBeSupplied();

    private static Map<String, String> mustBeSupplied() {
        Map<String, String> messages = new LinkedHashMap<>();
        messages.put("ACSTTUS", "Account Status must be supplied.");
        messages.put("OPNYEAR", "Open Date : Year must be supplied.");
        messages.put("OPNMON", "Open Date : Month must be supplied.");
        messages.put("OPNDAY", "Open Date : Day must be supplied.");
        messages.put("ACRDLIM", "Credit Limit must be supplied.");
        messages.put("EXPYEAR", "Expiry Date : Year must be supplied.");
        messages.put("EXPMON", "Expiry Date : Month must be supplied.");
        messages.put("EXPDAY", "Expiry Date : Day must be supplied.");
        messages.put("ACSHLIM", "Cash Credit Limit must be supplied.");
        messages.put("RISYEAR", "Reissue Date : Year must be supplied.");
        messages.put("RISMON", "Reissue Date : Month must be supplied.");
        messages.put("RISDAY", "Reissue Date : Day must be supplied.");
        messages.put("ACURBAL", "Current Balance must be supplied.");
        messages.put("ACRCYCR", "Current Cycle Credit Limi must be supplied.");
        messages.put("ACRCYDB", "Current Cycle Debit Limit must be supplied.");
        messages.put("ACTSSN1", "SSN: First 3 chars must be supplied.");
        messages.put("ACTSSN2", "SSN 4th & 5th chars must be supplied.");
        messages.put("ACTSSN3", "SSN Last 4 chars must be supplied.");
        messages.put("DOBYEAR", "Date of Birth : Year must be supplied.");
        messages.put("DOBMON", "Date of Birth : Month must be supplied.");
        messages.put("DOBDAY", "Date of Birth : Day must be supplied.");
        messages.put("ACSTFCO", "FICO Score must be supplied.");
        messages.put("ACSFNAM", "First Name must be supplied.");
        messages.put("ACSLNAM", "Last Name must be supplied.");
        messages.put("ACSADL1", "Address Line 1 must be supplied.");
        messages.put("ACSSTTE", "State must be supplied.");
        messages.put("ACSZIPC", "Zip must be supplied.");
        messages.put("ACSCITY", "City must be supplied.");
        messages.put("ACSPH1A", "Phone Number 1: Area code must be supplied.");
        messages.put("ACSPH1B", "Phone Number 1: Prefix code must be supplied.");
        messages.put("ACSPH1C", "Phone Number 1: Line number code must be supplied.");
        messages.put("ACSPH2A", "Phone Number 2: Area code must be supplied.");
        messages.put("ACSPH2B", "Phone Number 2: Prefix code must be supplied.");
        messages.put("ACSPH2C", "Phone Number 2: Line number code must be supplied.");
        messages.put("ACSEFTC", "EFT Account Id must be supplied.");
        messages.put("ACSPFLG", "Primary Card Holder must be supplied.");
        return Collections.unmodifiableMap(messages);
    }

    /** Account 1 and its customer as the screen shows them. */
    static final Shown ACCOUNT_1_SHOWN = showing(ACCOUNT_1, CUSTOMER_1);

    // ------------------------------------------------------------------ the conversation

    /** Signs on at the sign-on screen; every user of the fixture has the password PASSWORD. */
    static void signOn(ScreenTestContext screen, String userId) {
        screen.fillIn("USERID", userId);
        screen.fillIn("PASSWD", "PASSWORD");
        screen.pressEnter();
    }

    /** Takes option 02 of the main menu. */
    static void chooseAccountUpdate(ScreenTestContext screen) {
        screen.fillIn("OPTION", "02");
        screen.pressEnter();
    }

    /**
     * Signs on as the regular user and takes option 02 of the main menu: Account Update as
     * COMEN01C enters it, showing its first page.
     */
    static void open(ScreenTestContext screen) {
        signOn(screen, "USER0001");
        assertMainMenu(screen);
        chooseAccountUpdate(screen);
        assertPage(screen, Page.ASKING, NOTHING, NO_MESSAGE);
    }

    /** Types an account number and presses Enter. */
    static void fetch(ScreenTestContext screen, String account) {
        screen.fillIn("ACCTSID", account);
        screen.pressEnter();
    }

    /** Opens the screen as {@link #open} and fetches account 1, which is then shown with no message. */
    static void openAccount1(ScreenTestContext screen) {
        open(screen);
        fetch(screen, ACCOUNT_1.id);
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    /** Types into fields of the page that is showing: field, value, field, value. */
    static void type(ScreenTestContext screen, String... fieldsAndValues) {
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            screen.fillIn(fieldsAndValues[i], fieldsAndValues[i + 1]);
        }
    }

    /** Types into fields as {@link #type} and presses Enter. */
    static void enter(ScreenTestContext screen, String... fieldsAndValues) {
        type(screen, fieldsAndValues);
        screen.pressEnter();
    }

    /** Overtypes each of the named fields with spaces. */
    static void blankOut(ScreenTestContext screen, String... fields) {
        for (String field : fields) {
            screen.clearField(field);
        }
    }

    /**
     * Types values over account 1 as it was fetched (an empty value overtypes the field with
     * spaces), presses Enter and asserts the refusal: the whole message, every field showing what
     * was received, an emptied field that must be supplied showing '*', the 40 fields open and the
     * legend of F12 shown. F12 then reads the account again, so the next attempt starts from the
     * account as fetched.
     *
     * <p>A value shorter than a part of a date or of a phone number is typed with blanks behind it
     * to the end of the field ({@link #toTheEndOfTheField}), here and in {@link #accepted}: the
     * program then receives the characters typed, and '*' alone is "not supplied" as in any other
     * field. Typed short, such a value arrives behind zeros, which is another input with another
     * answer (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    static void refused(ScreenTestContext screen, String message, String... fieldsAndValues) {
        String[] expected = fieldsAndValues.clone();
        for (int i = 1; i < expected.length; i += 2) {
            if (expected[i].isEmpty()) {
                expected[i] = "*";
            }
        }
        refusedShowing(screen, message, ACCOUNT_1_SHOWN.with(expected), fieldsAndValues);
    }

    /**
     * As {@link #refused}, for a refusal page that does not show each typed value as it was typed.
     * After a refusal of an empty part of the SSN the fields are typed back instead of F12 being
     * pressed: F12 leaves the mark of such a part in place.
     */
    static void refusedShowing(ScreenTestContext screen, String message, Shown expected, String... fieldsAndValues) {
        typeOrBlank(screen, fieldsAndValues);
        screen.pressEnter();
        assertPage(screen, Page.REFUSED, expected, message);
        boolean anSsnPartShowsAnAsterisk = false;
        for (String part : List.of("ACTSSN1", "ACTSSN2", "ACTSSN3")) {
            anSsnPartShowsAnAsterisk |= expected.of(part).equals("*");
        }
        if (anSsnPartShowsAnAsterisk) {
            for (int i = 0; i < fieldsAndValues.length; i += 2) {
                screen.fillIn(fieldsAndValues[i], ACCOUNT_1_SHOWN.of(fieldsAndValues[i]));
            }
        } else {
            screen.pressFunctionKey("F12");
            assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
        }
    }

    /**
     * Types values over account 1 as it was fetched, presses Enter and asserts that every edit
     * passed: 'Changes validated.Press F5 to save', every field protected and showing what was
     * received. F12 then abandons the change, and the account is shown as fetched again.
     */
    static void accepted(ScreenTestContext screen, String... fieldsAndValues) {
        acceptedShowing(screen, ACCOUNT_1_SHOWN.with(fieldsAndValues), fieldsAndValues);
    }

    /** As {@link #accepted}, for a page that does not show each typed value as it was typed. */
    static void acceptedShowing(ScreenTestContext screen, Shown expected, String... fieldsAndValues) {
        typeOrBlank(screen, fieldsAndValues);
        screen.pressEnter();
        assertPage(screen, Page.VALIDATED, expected, NO_MESSAGE);
        screen.pressFunctionKey("F12");
        assertPage(screen, Page.SHOWN, ACCOUNT_1_SHOWN, NO_MESSAGE);
    }

    private static void typeOrBlank(ScreenTestContext screen, String... fieldsAndValues) {
        for (int i = 0; i < fieldsAndValues.length; i += 2) {
            if (fieldsAndValues[i + 1].isEmpty()) {
                screen.clearField(fieldsAndValues[i]);
            } else if (FILLED_FROM_THE_RIGHT.containsKey(fieldsAndValues[i])) {
                screen.fillIn(fieldsAndValues[i], toTheEndOfTheField(fieldsAndValues[i], fieldsAndValues[i + 1]));
            } else {
                screen.fillIn(fieldsAndValues[i], fieldsAndValues[i + 1]);
            }
        }
    }

    /** True on the original, where a field is read from the terminal with the blanks in front of its value. */
    static boolean onATerminal(ScreenTestContext screen) {
        return screen.getTarget() == Target.LEGACY;
    }

    /** What a field shows, without the blanks around it. */
    static String shown(ScreenTestContext screen, String field) {
        return screen.readField(field).replace('\0', ' ').strip();
    }

    /**
     * What an input field of the map shows as it can be read on the side that is showing. On the
     * original the field is read with the blanks in front of its value. On the Java the page is
     * read without them; that a value is shown again with a blank in front is held on both sides
     * by the comparison of what the two show.
     */
    private static void assertShows(ScreenTestContext screen, String field, String expected) {
        String read = screen.readField(field).replace('\0', ' ');
        if (onATerminal(screen)) {
            assertEquals(expected, read.stripTrailing(), field);
        } else {
            assertEquals(expected.strip(), read.strip(), field);
        }
    }

    /**
     * The main menu (COMEN01C, CM00) as an arrival shows it: its option for this screen, nothing
     * typed and no message.
     */
    static void assertMainMenu(ScreenTestContext screen) {
        screen.assertScreenId("COMEN01C");
        assertEquals("CM00", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COMEN01C", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("02. Account Update", shown(screen, "OPTN002"), "OPTN002");
        assertEquals("", shown(screen, "OPTION"), "OPTION");
        assertEquals("", shown(screen, "ERRMSG"), "ERRMSG");
        screen.assertNoMessage();
        screen.assertEditable("OPTION");
    }

    /** Asserts one send of the screen at the usual moment, 15 January 2024, 08:30:00. */
    static void assertPage(ScreenTestContext screen, Page page, Shown fields, String message) {
        assertPageAt(screen, "01/15/24", "08:30:00", page, fields, message);
    }

    /**
     * Asserts one send of the screen as a whole: the header with its date and time, what each of
     * the 43 input fields shows, the information line of the page, the whole message line, the
     * legends (F5=Save and F12=Cancel read as nothing while they are dark), and which fields can
     * be typed into.
     *
     * @param date the whole of CURDATE, as MM/DD/YY
     * @param time the whole of CURTIME, as HH:MM:SS
     * @param message the whole of ERRMSG, empty for none
     */
    static void assertPageAt(ScreenTestContext screen, String date, String time, Page page, Shown fields,
            String message) {
        screen.assertScreenId("COACTUPC");
        assertEquals("CAUP", shown(screen, "TRNNAME"), "TRNNAME");
        assertEquals("COACTUPC", shown(screen, "PGMNAME"), "PGMNAME");
        assertEquals("AWS Mainframe Modernization", shown(screen, "TITLE01"), "TITLE01");
        assertEquals("CardDemo", shown(screen, "TITLE02"), "TITLE02");
        assertEquals(date, shown(screen, "CURDATE"), "CURDATE");
        assertEquals(time, shown(screen, "CURTIME"), "CURTIME");

        assertShows(screen, "ACCTSID", fields.of("ACCTSID"));
        for (String field : DETAIL_FIELDS) {
            assertShows(screen, field, fields.of(field));
        }

        assertEquals(page.info, shown(screen, "INFOMSG"), "INFOMSG");
        assertEquals(message, shown(screen, "ERRMSG"), "ERRMSG");
        if (message.isEmpty()) {
            screen.assertNoMessage();
        } else {
            screen.assertMessage(message);
        }
        assertEquals("ENTER=Process F3=Exit", shown(screen, "FKEYS"), "FKEYS");
        assertEquals(page.f5, shown(screen, "FKEY05"), "FKEY05");
        assertEquals(page.f12, shown(screen, "FKEY12"), "FKEY12");

        if (page.numberOpen) {
            screen.assertEditable("ACCTSID");
        } else {
            screen.assertNotEditable("ACCTSID");
        }
        for (String field : DETAIL_FIELDS) {
            if (page.detailsOpen && !NEVER_OPEN.contains(field)) {
                screen.assertEditable(field);
            } else {
                screen.assertNotEditable(field);
            }
        }
        for (String field : HEADER_AND_LEGEND_FIELDS) {
            screen.assertNotEditable(field);
        }
    }
}
