package carddemo.web.accountview;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the account view page besides those every page has: the account number, the one
 * field the user types into, ten fields of the account, eighteen of its customer, and the
 * information line.
 */
public final class AccountViewForm {

    public final Field accountNumber = Field.input("ACCTSID", 11).initialCursor();

    public final Field activeStatus = Field.output("ACSTTUS", 1);
    public final Field openDate = Field.output("ADTOPEN", 10);
    public final Field creditLimit = Field.output("ACRDLIM", 15).rightJustified();
    public final Field expirationDate = Field.output("AEXPDT", 10);
    public final Field cashCreditLimit = Field.output("ACSHLIM", 15).rightJustified();
    public final Field reissueDate = Field.output("AREISDT", 10);
    public final Field currentBalance = Field.output("ACURBAL", 15).rightJustified();
    public final Field currentCycleCredit = Field.output("ACRCYCR", 15).rightJustified();
    public final Field groupId = Field.output("AADDGRP", 10);
    public final Field currentCycleDebit = Field.output("ACRCYDB", 15).rightJustified();

    public final Field customerNumber = Field.output("ACSTNUM", 9);
    public final Field socialSecurityNumber = Field.output("ACSTSSN", 12);
    public final Field dateOfBirth = Field.output("ACSTDOB", 10);
    public final Field ficoScore = Field.output("ACSTFCO", 3);
    public final Field firstName = Field.output("ACSFNAM", 25);
    public final Field middleName = Field.output("ACSMNAM", 25);
    public final Field lastName = Field.output("ACSLNAM", 25);
    public final Field addressLine1 = Field.output("ACSADL1", 50);
    public final Field state = Field.output("ACSSTTE", 2);
    public final Field addressLine2 = Field.output("ACSADL2", 50);
    public final Field zip = Field.output("ACSZIPC", 5).rightJustified();
    public final Field city = Field.output("ACSCITY", 50);
    public final Field country = Field.output("ACSCTRY", 3);
    public final Field phone1 = Field.output("ACSPHN1", 13);
    public final Field governmentId = Field.output("ACSGOVT", 20);
    public final Field phone2 = Field.output("ACSPHN2", 13);
    public final Field eftAccountId = Field.output("ACSEFTC", 10);
    public final Field primaryCardHolder = Field.output("ACSPFLG", 1);

    public final Field infoMessage = Field.output("INFOMSG", 45);

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        return List.of(accountNumber, activeStatus, openDate, creditLimit, expirationDate, cashCreditLimit, reissueDate,
                currentBalance, currentCycleCredit, groupId, currentCycleDebit, customerNumber, socialSecurityNumber,
                dateOfBirth, ficoScore, firstName, middleName, lastName, addressLine1, state, addressLine2, zip, city,
                country, phone1, governmentId, phone2, eftAccountId, primaryCardHolder, infoMessage);
    }
}
