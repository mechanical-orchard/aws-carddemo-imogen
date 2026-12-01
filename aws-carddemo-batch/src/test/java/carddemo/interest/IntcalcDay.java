package carddemo.interest;

import carddemo.records.AccountLayout;
import carddemo.records.CardCrossReferenceLayout;
import carddemo.records.CategoryBalanceLayout;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One business day's input to INTCALC, stated in business terms: the category balances to charge
 * interest on, the cards that link each account to its card number, the interest rates of each
 * disclosure group, and the accounts.
 *
 * <p>A day starts empty, with every input file present and holding no records, the run date the
 * job definition gives the program, and a fixed date and time of the run (18 July 2022, midnight).
 * A test adds only the records its rule needs.
 */
final class IntcalcDay {

    /** The input files a day can leave out. */
    enum InputFile {
        CATEGORY_BALANCES,
        CARD_CROSS_REFERENCE,
        DISCLOSURE_GROUPS,
        ACCOUNTS
    }

    /** The date and time of the run, as YYYYMMDDHHMMSS: 18 July 2022 at midnight. */
    static final String RUN_TIME = "20220718000000";

    private final List<byte[]> categoryBalances = new ArrayList<>();
    private final List<byte[]> cards = new ArrayList<>();
    private final List<byte[]> interestRates = new ArrayList<>();
    private final List<Account> accounts = new ArrayList<>();
    private final Set<InputFile> missing = EnumSet.noneOf(InputFile.class);
    private String runDate;
    private String runTime = RUN_TIME;

    private IntcalcDay() {}

    /** A day whose input files are all present and empty. */
    static IntcalcDay empty() {
        return new IntcalcDay();
    }

    /**
     * One account (number 1, in group DEFAULT, at $0.00) with one card, and one category balance
     * of $1,000.00 on transaction type PU, category 1, which the group DEFAULT charges at 18.00%.
     */
    static IntcalcDay oneAccount() {
        return empty()
                .categoryBalance(1, "PU", 1, "1000.00")
                .card("0000000000000001", 1, 1)
                .interestRate("DEFAULT", "PU", 1, "18.00")
                .account(Account.number(1));
    }

    /**
     * Three accounts, each with one card and each starting with a cycle credit of $10.00 and a
     * cycle debit of -$5.00:
     *
     * <ul>
     *   <li>account 1, group GOLD, at $1,000.00: $100.00 on type 01, category 1;
     *   <li>account 2, group SILVER, at $2,500.50: $1,000.00 on type 01, category 1 and $250.55 on
     *       type 02, category 2;
     *   <li>account 3, group GOLD, at -$75.25: $77.77 on type 01, category 1.
     * </ul>
     *
     * GOLD charges 12.35% on type 01, category 1; SILVER charges 18.00% on type 01, category 1 and
     * 24.00% on type 02, category 2.
     */
    static IntcalcDay threeAccounts() {
        return empty()
                .categoryBalance(1, "01", 1, "100.00")
                .categoryBalance(2, "01", 1, "1000.00")
                .categoryBalance(2, "02", 2, "250.55")
                .categoryBalance(3, "01", 1, "77.77")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .card("4000000000000003", 103, 3)
                .interestRate("GOLD", "01", 1, "12.35")
                .interestRate("SILVER", "01", 1, "18.00")
                .interestRate("SILVER", "02", 2, "24.00")
                .account(Account.number(1).inGroup("GOLD").balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).inGroup("SILVER").balance("2500.50").cycle("10.00", "-5.00"))
                .account(Account.number(3).inGroup("GOLD").balance("-75.25").cycle("10.00", "-5.00"));
    }

    /**
     * Two accounts in group DEFAULT, each with one card and both at $0.00: account 1 with $500.00
     * and account 2 with $800.00 on type PU, category 1, which DEFAULT charges at 12.00%. Account 2
     * has limits of $3,000.00 and $500.00, dates 2021-06-01, 2026-06-01 and 2024-06-01 and zip code
     * 67890.
     */
    static IntcalcDay twoAccounts() {
        return empty()
                .categoryBalance(1, "PU", 1, "500.00")
                .categoryBalance(2, "PU", 1, "800.00")
                .card("0000000000000001", 1, 1)
                .card("0000000000000002", 2, 2)
                .interestRate("DEFAULT", "PU", 1, "12.00")
                .account(Account.number(1))
                .account(Account.number(2)
                        .creditLimits("3000.00", "500.00")
                        .dates("2021-06-01", "2026-06-01", "2024-06-01")
                        .zip("67890"));
    }

    /**
     * Account 1, group GOLD, at $1,000.00, whose $500.00 and $300.00 on type PU, categories 1 and 2,
     * GOLD charges at 0.00%; then account 2, group DEFAULT, at $2,500.50, whose $1,000.00 and $250.55
     * on the same type and categories DEFAULT charges at 18.00% and 24.00%. Each account has one card
     * and starts with a cycle credit of $10.00 and a cycle debit of -$5.00.
     */
    static IntcalcDay zeroRatesThenCharged() {
        return empty()
                .categoryBalance(1, "PU", 1, "500.00")
                .categoryBalance(1, "PU", 2, "300.00")
                .categoryBalance(2, "PU", 1, "1000.00")
                .categoryBalance(2, "PU", 2, "250.55")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .interestRate("DEFAULT", "PU", 1, "18.00")
                .interestRate("DEFAULT", "PU", 2, "24.00")
                .interestRate("GOLD", "PU", 1, "0.00")
                .interestRate("GOLD", "PU", 2, "0.00")
                .account(Account.number(1).inGroup("GOLD").balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).balance("2500.50").cycle("10.00", "-5.00"));
    }

    /**
     * Account 1 at $1,000.00 with a credit balance of -$100.00, then account 2 at $0.00 with
     * $1,000.00, both on type PU, category 1, which DEFAULT charges at 12.35%. Each account is in
     * group DEFAULT, has one card and starts with a cycle credit of $10.00 and a cycle debit of
     * -$5.00.
     */
    static IntcalcDay creditBalanceThenAnother() {
        return empty()
                .categoryBalance(1, "PU", 1, "-100.00")
                .categoryBalance(2, "PU", 1, "1000.00")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .interestRate("DEFAULT", "PU", 1, "12.35")
                .account(Account.number(1).balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).cycle("10.00", "-5.00"));
    }

    /**
     * Account 1 at $1,000.00 with $100.00 on type PU, categories 1 and 2, then account 2 at $0.00
     * with $100.00 on category 1, all of which DEFAULT charges at 12.35%. Each account is in group
     * DEFAULT, has one card and starts with a cycle credit of $10.00 and a cycle debit of -$5.00.
     */
    static IntcalcDay twoBalancesWithAPartOfACent() {
        return empty()
                .categoryBalance(1, "PU", 1, "100.00")
                .categoryBalance(1, "PU", 2, "100.00")
                .categoryBalance(2, "PU", 1, "100.00")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .interestRate("DEFAULT", "PU", 1, "12.35")
                .interestRate("DEFAULT", "PU", 2, "12.35")
                .account(Account.number(1).balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).cycle("10.00", "-5.00"));
    }

    /**
     * Account 1, group PROMO, at $1,000.00, whose $1,000.00 on type PU, category 1, PROMO charges
     * at -12.00%; then account 2, group DEFAULT, at $0.00, whose $500.00 on the same type and
     * category DEFAULT charges at 18.00%. Each account has one card and starts with a cycle credit
     * of $10.00 and a cycle debit of -$5.00.
     */
    static IntcalcDay negativeRateThenAnother() {
        return empty()
                .categoryBalance(1, "PU", 1, "1000.00")
                .categoryBalance(2, "PU", 1, "500.00")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .interestRate("DEFAULT", "PU", 1, "18.00")
                .interestRate("PROMO", "PU", 1, "-12.00")
                .account(Account.number(1).inGroup("PROMO").balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).cycle("10.00", "-5.00"));
    }

    /**
     * Account 1, not active, at $1,000.00 with $1,000.00 on type PU, category 1; then account 2,
     * active, at $0.00 with $500.00 on the same type and category, which DEFAULT charges at 18.00%.
     * Each account is in group DEFAULT, has one card and starts with a cycle credit of $10.00 and a
     * cycle debit of -$5.00.
     */
    static IntcalcDay inactiveThenActive() {
        return empty()
                .categoryBalance(1, "PU", 1, "1000.00")
                .categoryBalance(2, "PU", 1, "500.00")
                .card("4000000000000001", 101, 1)
                .card("4000000000000002", 102, 2)
                .interestRate("DEFAULT", "PU", 1, "18.00")
                .account(Account.number(1).inactive().balance("1000.00").cycle("10.00", "-5.00"))
                .account(Account.number(2).cycle("10.00", "-5.00"));
    }

    /**
     * Account 1, group DEFAULT, at $1,000.00 with a cycle credit of $10.00 and a cycle debit of
     * -$5.00, its card and DEFAULT's 18.00% on type PU, category 1, but no category balance at all.
     */
    static IntcalcDay accountWithNoBalances() {
        return empty()
                .card("4000000000000001", 101, 1)
                .interestRate("DEFAULT", "PU", 1, "18.00")
                .account(Account.number(1).balance("1000.00").cycle("10.00", "-5.00"));
    }

    /** A balance of {@code amount} owed on one transaction type and category of an account. */
    IntcalcDay categoryBalance(long account, String type, int category, String amount) {
        CategoryBalanceLayout record = new CategoryBalanceLayout();
        record.key().accountNumber().set(BigInteger.valueOf(account));
        record.key().typeCode().set(type);
        record.key().categoryCode().set(BigInteger.valueOf(category));
        record.amount().set(new BigDecimal(amount));
        categoryBalances.add(record.getBytes());
        return this;
    }

    /** A card of a customer, issued on an account. */
    IntcalcDay card(String cardNumber, long customer, long account) {
        CardCrossReferenceLayout record = new CardCrossReferenceLayout();
        record.cardNumber().set(cardNumber);
        record.customerNumber().set(BigInteger.valueOf(customer));
        record.accountNumber().set(BigInteger.valueOf(account));
        cards.add(record.getBytes());
        return this;
    }

    /** The annual interest rate, in percent, of a disclosure group for a transaction type and category. */
    IntcalcDay interestRate(String group, String type, int category, String percent) {
        DisclosureGroupLayout record = new DisclosureGroupLayout();
        record.key().disclosureGroup().set(group);
        record.key().typeCode().set(type);
        record.key().categoryCode().set(BigInteger.valueOf(category));
        record.interestRate().set(new BigDecimal(percent));
        interestRates.add(record.getBytes());
        return this;
    }

    IntcalcDay account(Account account) {
        accounts.add(account);
        return this;
    }

    /** Leaves an input file out of the day altogether. */
    IntcalcDay without(InputFile file) {
        missing.add(file);
        return this;
    }

    /** The run date the person launching the job passes, in place of the job definition's. */
    IntcalcDay runDate(String date) {
        runDate = date;
        return this;
    }

    /** The date and time of the run, as YYYYMMDDHHMMSS. */
    IntcalcDay runTime(String dateTime) {
        runTime = dateTime;
        return this;
    }

    /** The launcher passes no date and time of the run, so the program reads the machine's clock. */
    IntcalcDay runTimeFromTheClock() {
        runTime = null;
        return this;
    }

    List<byte[]> categoryBalances() {
        return List.copyOf(categoryBalances);
    }

    List<byte[]> cards() {
        return List.copyOf(cards);
    }

    List<byte[]> interestRates() {
        return List.copyOf(interestRates);
    }

    List<byte[]> accounts() {
        return accounts.stream().map(Account::record).toList();
    }

    /** The account record as the day starts with it. */
    byte[] accountAsGiven(long number) {
        return accounts.stream()
                .filter(account -> account.number == number)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no account " + number + " in the day"))
                .record();
    }

    boolean has(InputFile file) {
        return !missing.contains(file);
    }

    /** The run date the launcher passes, or null when the job definition's applies. */
    String launcherRunDate() {
        return runDate;
    }

    String runTime() {
        return runTime;
    }

    /**
     * An account as the account file holds it. It starts as an active account with a zero balance
     * and zero cycle amounts, a credit limit of $5,000.00 and a cash credit limit of $1,000.00,
     * opened on 2020-01-01, expiring on 2025-01-01 and reissued on 2023-01-01, at zip code 12345,
     * in the disclosure group DEFAULT.
     */
    static final class Account {
        private final long number;
        private String status = "Y";
        private String group = "DEFAULT";
        private String balance = "0.00";
        private String creditLimit = "5000.00";
        private String cashCreditLimit = "1000.00";
        private String opened = "2020-01-01";
        private String expires = "2025-01-01";
        private String reissued = "2023-01-01";
        private String cycleCredit = "0.00";
        private String cycleDebit = "0.00";
        private String zip = "12345";

        private Account(long number) {
            this.number = number;
        }

        static Account number(long number) {
            return new Account(number);
        }

        Account inGroup(String group) {
            this.group = group;
            return this;
        }

        Account balance(String balance) {
            this.balance = balance;
            return this;
        }

        Account creditLimits(String credit, String cash) {
            this.creditLimit = credit;
            this.cashCreditLimit = cash;
            return this;
        }

        Account dates(String opened, String expires, String reissued) {
            this.opened = opened;
            this.expires = expires;
            this.reissued = reissued;
            return this;
        }

        Account cycle(String credit, String debit) {
            this.cycleCredit = credit;
            this.cycleDebit = debit;
            return this;
        }

        Account zip(String zip) {
            this.zip = zip;
            return this;
        }

        /** The account is not active. */
        Account inactive() {
            this.status = "N";
            return this;
        }

        byte[] record() {
            AccountLayout record = new AccountLayout();
            record.accountNumber().set(BigInteger.valueOf(number));
            record.activeStatus().set(status);
            record.currentBalance().set(new BigDecimal(balance));
            record.creditLimit().set(new BigDecimal(creditLimit));
            record.cashCreditLimit().set(new BigDecimal(cashCreditLimit));
            record.openDate().set(opened);
            record.expirationDate().set(expires);
            record.reissueDate().set(reissued);
            record.cycleCredit().set(new BigDecimal(cycleCredit));
            record.cycleDebit().set(new BigDecimal(cycleDebit));
            record.zipCode().set(zip);
            record.disclosureGroup().set(group);
            return record.getBytes();
        }
    }
}
