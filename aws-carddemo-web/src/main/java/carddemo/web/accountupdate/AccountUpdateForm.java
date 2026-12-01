package carddemo.web.accountupdate;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the Account Update page: the account number, sixteen fields of the account,
 * twenty-six of its customer, the information line and the three parts of the key legend. The
 * names in quotes are the field names of the original screen, which the tests address them by.
 *
 * <p>The screen decides with every page which fields can be typed into. The parts of the four
 * dates and of the two phone numbers are filled from the right. The three parts of the social
 * security number show {@code 999}, {@code 99} and {@code 9999} whenever the screen puts nothing
 * there.
 */
public final class AccountUpdateForm {

    public final Field accountNumber = Field.input("ACCTSID", 11).initialCursor();

    public final Field activeStatus = Field.input("ACSTTUS", 1);
    public final Field openYear = Field.input("OPNYEAR", 4).rightJustified();
    public final Field openMonth = Field.input("OPNMON", 2).rightJustified();
    public final Field openDay = Field.input("OPNDAY", 2).rightJustified();
    public final Field creditLimit = Field.input("ACRDLIM", 15);
    public final Field expiryYear = Field.input("EXPYEAR", 4).rightJustified();
    public final Field expiryMonth = Field.input("EXPMON", 2).rightJustified();
    public final Field expiryDay = Field.input("EXPDAY", 2).rightJustified();
    public final Field cashCreditLimit = Field.input("ACSHLIM", 15);
    public final Field reissueYear = Field.input("RISYEAR", 4).rightJustified();
    public final Field reissueMonth = Field.input("RISMON", 2).rightJustified();
    public final Field reissueDay = Field.input("RISDAY", 2).rightJustified();
    public final Field currentBalance = Field.input("ACURBAL", 15);
    public final Field currentCycleCredit = Field.input("ACRCYCR", 15);
    public final Field groupId = Field.input("AADDGRP", 10);
    public final Field currentCycleDebit = Field.input("ACRCYDB", 15);

    public final Field customerNumber = Field.input("ACSTNUM", 9);
    public final Field ssnPart1 = Field.input("ACTSSN1", 3).initial("999");
    public final Field ssnPart2 = Field.input("ACTSSN2", 2).initial("99");
    public final Field ssnPart3 = Field.input("ACTSSN3", 4).initial("9999");
    public final Field birthYear = Field.input("DOBYEAR", 4).rightJustified();
    public final Field birthMonth = Field.input("DOBMON", 2).rightJustified();
    public final Field birthDay = Field.input("DOBDAY", 2).rightJustified();
    public final Field ficoScore = Field.input("ACSTFCO", 3);
    public final Field firstName = Field.input("ACSFNAM", 25);
    public final Field middleName = Field.input("ACSMNAM", 25);
    public final Field lastName = Field.input("ACSLNAM", 25);
    public final Field addressLine1 = Field.input("ACSADL1", 50);
    public final Field state = Field.input("ACSSTTE", 2);
    public final Field addressLine2 = Field.input("ACSADL2", 50);
    public final Field zip = Field.input("ACSZIPC", 5);
    public final Field city = Field.input("ACSCITY", 50);
    public final Field country = Field.input("ACSCTRY", 3);
    public final Field phone1Area = Field.input("ACSPH1A", 3).rightJustified();
    public final Field phone1Prefix = Field.input("ACSPH1B", 3).rightJustified();
    public final Field phone1Line = Field.input("ACSPH1C", 4).rightJustified();
    public final Field governmentId = Field.input("ACSGOVT", 20);
    public final Field phone2Area = Field.input("ACSPH2A", 3).rightJustified();
    public final Field phone2Prefix = Field.input("ACSPH2B", 3).rightJustified();
    public final Field phone2Line = Field.input("ACSPH2C", 4).rightJustified();
    public final Field eftAccountId = Field.input("ACSEFTC", 10);
    public final Field primaryCardHolder = Field.input("ACSPFLG", 1);

    public final Field informationLine = Field.output("INFOMSG", 45);

    /** The key legend is three fields; the last two are hidden until the screen shows them. */
    public final Field keyLegend = Field.output("FKEYS", 21).initial("ENTER=Process F3=Exit");
    public final Field saveKeyLegend = Field.output("FKEY05", 7).dark().initial("F5=Save");
    public final Field cancelKeyLegend = Field.output("FKEY12", 10).dark().initial("F12=Cancel");

    /** The three fields of a date, with the name its messages give it. */
    record DateParts(String name, Field year, Field month, Field day) {}

    /** The three fields of a phone number, with the name its messages give it. */
    record PhoneParts(String name, Field areaCode, Field prefix, Field lineNumber) {}

    final DateParts openDate = new DateParts("Open Date", openYear, openMonth, openDay);
    final DateParts expiryDate = new DateParts("Expiry Date", expiryYear, expiryMonth, expiryDay);
    final DateParts reissueDate = new DateParts("Reissue Date", reissueYear, reissueMonth, reissueDay);
    final DateParts dateOfBirth = new DateParts("Date of Birth", birthYear, birthMonth, birthDay);
    final PhoneParts phone1 = new PhoneParts("Phone Number 1", phone1Area, phone1Prefix, phone1Line);
    final PhoneParts phone2 = new PhoneParts("Phone Number 2", phone2Area, phone2Prefix, phone2Line);

    /** The five amounts. */
    List<Field> amounts() {
        return List.of(creditLimit, cashCreditLimit, currentBalance, currentCycleCredit, currentCycleDebit);
    }

    /**
     * The fields a check can reject, in the order of the checks, which is also the order in which
     * the screen looks for the first rejected field to put the cursor in: every detail but the
     * group, the customer number, the second address line and the government id.
     */
    List<Field> checked() {
        return List.of(activeStatus, openYear, openMonth, openDay, creditLimit,
                expiryYear, expiryMonth, expiryDay, cashCreditLimit, reissueYear,
                reissueMonth, reissueDay, currentBalance, currentCycleCredit,
                currentCycleDebit, ssnPart1, ssnPart2, ssnPart3, birthYear,
                birthMonth, birthDay, ficoScore, firstName, middleName, lastName,
                addressLine1, state, zip, city, country, phone1Area,
                phone1Prefix, phone1Line, phone2Area, phone2Prefix, phone2Line,
                eftAccountId, primaryCardHolder);
    }

    /** The 42 fields below the account number, in the order of the page. */
    public List<Field> details() {
        return List.of(activeStatus, openYear, openMonth, openDay, creditLimit, expiryYear, expiryMonth, expiryDay,
                cashCreditLimit, reissueYear, reissueMonth, reissueDay, currentBalance, currentCycleCredit, groupId,
                currentCycleDebit, customerNumber, ssnPart1, ssnPart2, ssnPart3, birthYear, birthMonth, birthDay,
                ficoScore, firstName, middleName, lastName, addressLine1, state, addressLine2, zip, city, country,
                phone1Area, phone1Prefix, phone1Line, governmentId, phone2Area, phone2Prefix, phone2Line,
                eftAccountId, primaryCardHolder);
    }

    /** The 43 fields that come back from the page: the account number and the details. */
    public List<Field> accountNumberAndDetails() {
        List<Field> all = new java.util.ArrayList<>();
        all.add(accountNumber);
        all.addAll(details());
        return List.copyOf(all);
    }

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        List<Field> all = new java.util.ArrayList<>(accountNumberAndDetails());
        all.addAll(List.of(informationLine, keyLegend, saveKeyLegend, cancelKeyLegend));
        return List.copyOf(all);
    }
}
