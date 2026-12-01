package carddemo.screens.coactvwc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * What a send of Account View looks like (COACTVWC 1100-SCREEN-INIT, 1200-SETUP-SCREEN-VARS,
 * 1300-SETUP-SCREEN-ATTRS): which fields can be typed into, what the account number shows,
 * which detail fields an answer fills, and how amounts, the SSN, the ZIP, the phone numbers and
 * text are put on the screen.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactvwcPageScreenTest extends CoactvwcConversation {

    /**
     * Protection is the same in every state: the account number can be typed into and the other
     * 36 fields cannot, on the first display, with an account shown, after a refusal, after a
     * number not found, with only the account or only the customer shown. Showing an account
     * opens none of its fields, and no field is hidden.
     */
    @TestTemplate
    void onlyTheAccountNumberCanBeTypedIntoInEveryState(ScreenTestContext screen) {
        openAccountView(screen);
        prompt().on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);

        lookUp(screen, ACCOUNT_72.id());
        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72)).on(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD);
        prompt().number(ACCOUNT_WITHOUT_RECORD).account(ACCOUNT_NOT_READ).customer(CUSTOMER_70)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD)).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * The account number stays open for the next lookup after every answer: straight after the
     * first display, an account shown, a refusal and a not-found message, a number typed is
     * taken and answered. The SSN, the government id and the EFT account id are shown in full.
     */
    @TestTemplate
    void theAccountNumberTakesTheNextLookupAfterEveryAnswer(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
        assertEquals("020-97-3888", shown(screen, "ACSTSSN"), "ACSTSSN");
        assertEquals("00000000000049368437", shown(screen, "ACSGOVT"), "ACSGOVT");
        assertEquals("0053581756", shown(screen, "ACSEFTC"), "ACSEFTC");

        lookUp(screen, "12");
        prompt().number("12").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);

        lookUp(screen, ACCOUNT_50.id());
        showing(ACCOUNT_50, CUSTOMER_50).on(screen);
    }

    /**
     * An account number in error gets no detail and its message, and the answers that do not
     * mark the number are told from them by what they show: a customer that is not found leaves
     * the account fields on the screen under the number as entered; a number refused, not found
     * in the cross-reference or missing from the account file is shown again with its message.
     */
    @TestTemplate
    void theAnswersThatMarkTheNumberAndTheOnesThatDoNot(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_72.id());
        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72)).on(screen);

        lookUp(screen, "00000000000");
        prompt().number("00000000000").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, ACCOUNT_73.id());
        prompt().number(ACCOUNT_73.id()).message(notInCrossReference(ACCOUNT_73.id())).on(screen);

        lookUp(screen, ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER);
        prompt().number(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)
                .message(notInAccountMaster(ACCOUNT_WITHOUT_RECORD_OR_CUSTOMER)).on(screen);

        lookUp(screen, ACCOUNT_3.id());
        showing(ACCOUNT_3, CUSTOMER_3).on(screen);
    }

    /**
     * The account number shows exactly what the program received: '35' as '35', 'abc' in small
     * letters, '**', eleven zeros, a number that is not found and the number of the account
     * shown; nothing is padded, moved to the right, put in upper case or replaced.
     */
    @TestTemplate
    void theAccountNumberShowsWhatWasReceived(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, "35");
        assertEquals("35", typed(screen, "ACCTSID"), "ACCTSID");
        prompt().number("35").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, "abc");
        assertEquals("abc", typed(screen, "ACCTSID"), "ACCTSID");
        prompt().number("abc").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, "**");
        assertEquals("**", typed(screen, "ACCTSID"), "ACCTSID");

        lookUp(screen, "00000000000");
        assertEquals("00000000000", typed(screen, "ACCTSID"), "ACCTSID");

        lookUp(screen, "00000000099");
        assertEquals("00000000099", typed(screen, "ACCTSID"), "ACCTSID");

        lookUp(screen, "00000000001");
        assertEquals("00000000001", typed(screen, "ACCTSID"), "ACCTSID");
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);
    }

    /**
     * The '*' in an empty account number appears only in the conversation: the first display
     * shows the field empty; Enter with nothing typed shows '*'; an account looked up shows its
     * number; the field blanked shows '*' again.
     */
    @TestTemplate
    void theAsteriskAppearsOnlyAfterTheFirstDisplay(ScreenTestContext screen) {
        openAccountView(screen);
        assertEquals("", typed(screen, "ACCTSID"), "ACCTSID");
        prompt().on(screen);

        screen.pressEnter();
        assertEquals("*", typed(screen, "ACCTSID"), "ACCTSID");
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        assertEquals("*", typed(screen, "ACCTSID"), "ACCTSID");
        prompt().number("*").message(NO_INPUT).on(screen);
    }

    /**
     * The information line shows 'Enter or update id of account to display' on every send: on
     * the first display, with an account shown (never 'Displaying details of given Account'),
     * after 'No input received' and after a not-found message.
     */
    @TestTemplate
    void theInformationLineIsTheSameOnEverySend(ScreenTestContext screen) {
        openAccountView(screen);
        assertEquals("Enter or update id of account to display", shown(screen, "INFOMSG"), "INFOMSG");

        lookUp(screen, ACCOUNT_1.id());
        assertEquals("Enter or update id of account to display", shown(screen, "INFOMSG"), "INFOMSG");
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        assertEquals("Enter or update id of account to display", shown(screen, "INFOMSG"), "INFOMSG");
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        assertEquals("Enter or update id of account to display", shown(screen, "INFOMSG"), "INFOMSG");
        prompt().number(NO_SUCH_ACCOUNT).message(notInCrossReference(NO_SUCH_ACCOUNT)).on(screen);
    }

    /**
     * A message lasts for one answer: the number message of 'ABC' is gone when the next Enter
     * shows an account, the not-found message is gone likewise, and each answer in error holds
     * exactly its own message.
     */
    @TestTemplate
    void aMessageLastsForOneAnswer(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, "ABC");
        screen.assertMessage("Account Filter must  be a non-zero 11 digit number");

        lookUp(screen, ACCOUNT_1.id());
        screen.assertNoMessage();
        showing(ACCOUNT_1, CUSTOMER_1).on(screen);

        lookUp(screen, NO_SUCH_ACCOUNT);
        screen.assertMessage("Account:00000000099 not found in Cross ref file.  Resp:000000013  Reas:0000");

        lookUp(screen, ACCOUNT_72.id());
        screen.assertMessage("CustId:000000072 not found in customer master.Resp: 000000013  REAS:0000000");

        lookUp(screen, ACCOUNT_2.id());
        screen.assertNoMessage();
        showing(ACCOUNT_2, CUSTOMER_2).on(screen);
    }

    /**
     * Which detail fields an answer shows: all 28 after the three reads; none after a refusal
     * that follows; the ten account fields alone when the customer is missing; none when
     * nothing is supplied; all again for the next account. A field shows a value only when this
     * very answer read its record.
     */
    @TestTemplate
    void aDetailFieldIsShownOnlyWhenThisAnswerReadItsRecord(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_61.id());
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);

        lookUp(screen, "ABC");
        prompt().number("ABC").message(NOT_A_NUMBER).on(screen);

        lookUp(screen, ACCOUNT_61.id());
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);

        lookUp(screen, ACCOUNT_72.id());
        prompt().number(ACCOUNT_72.id()).account(ACCOUNT_72).message(notInCustomerMaster(CUSTOMER_OF_72)).on(screen);

        screen.clearField("ACCTSID");
        screen.pressEnter();
        prompt().number("*").message(NO_INPUT).on(screen);

        lookUp(screen, ACCOUNT_60.id());
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);
    }

    /**
     * Amounts are shown through +ZZZ,ZZZ,ZZZ.99: a sign always, leading zeros and their commas
     * blank, two decimals always. A negative balance of 194.00 shows '-        194.00', a
     * limit of 999999999.99 '+999,999,999.99', 0.05 '+           .05', a cycle credit of -0.01
     * '-           .01' and a cycle debit of -50.25 '-         50.25'.
     */
    @TestTemplate
    void negativeAndSmallAmountsAreShownWithTheirSign(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_60.id());

        assertEquals("-        194.00", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("+999,999,999.99", shown(screen, "ACRDLIM"), "ACRDLIM");
        assertEquals("+           .05", shown(screen, "ACSHLIM"), "ACSHLIM");
        assertEquals("-           .01", shown(screen, "ACRCYCR"), "ACRCYCR");
        assertEquals("-         50.25", shown(screen, "ACRCYDB"), "ACRCYDB");
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);
    }

    /**
     * The picture has nine integer digits and the record ten: the highest digit is dropped. A
     * balance of 1234567890.12 shows '+234,567,890.12', the largest limit 9999999999.99
     * '+999,999,999.99', a cash limit of 1000000000.00 '+           .00', the smallest cycle
     * credit -9999999999.99 '-999,999,999.99'; a cycle debit of 100.50 shows '+        100.50'.
     */
    @TestTemplate
    void theTenthIntegerDigitOfAnAmountIsNotShown(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_61.id());

        assertEquals("+234,567,890.12", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("+999,999,999.99", shown(screen, "ACRDLIM"), "ACRDLIM");
        assertEquals("+           .00", shown(screen, "ACSHLIM"), "ACSHLIM");
        assertEquals("-999,999,999.99", shown(screen, "ACRCYCR"), "ACRCYCR");
        assertEquals("+        100.50", shown(screen, "ACRCYDB"), "ACRCYDB");
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);
    }

    /**
     * Amounts of zero show '+           .00' in each of the five fields; amounts of the sample
     * show their thousands comma: 2,020.00, 1,020.00 and 194.00.
     */
    @TestTemplate
    void zeroAndOrdinaryAmountsAreShownThroughThePicture(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_62.id());
        for (String amount : new String[] {"ACURBAL", "ACRDLIM", "ACSHLIM", "ACRCYCR", "ACRCYDB"}) {
            assertEquals("+           .00", shown(screen, amount), amount);
        }
        showing(ACCOUNT_62, CUSTOMER_62).on(screen);

        lookUp(screen, ACCOUNT_1.id());
        assertEquals("+        194.00", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("+      2,020.00", shown(screen, "ACRDLIM"), "ACRDLIM");
        assertEquals("+      1,020.00", shown(screen, "ACSHLIM"), "ACSHLIM");

        lookUp(screen, ACCOUNT_72.id());
        assertEquals("+         72.72", shown(screen, "ACURBAL"), "ACURBAL");
        assertEquals("+      7,200.00", shown(screen, "ACRDLIM"), "ACRDLIM");
        assertEquals("+        720.00", shown(screen, "ACSHLIM"), "ACSHLIM");
        assertEquals("+          7.20", shown(screen, "ACRCYCR"), "ACRCYCR");
        assertEquals("+           .72", shown(screen, "ACRCYDB"), "ACRCYDB");
    }

    /**
     * The customer id is shown with its nine digits, the SSN cut 3-2-4 with two hyphens, the
     * FICO score with its three digits: 020973888 as '020-97-3888' with 274; 000000001 as
     * '000-00-0001' with 005; 999999999 as '999-99-9999' with 850; 000000000 as '000-00-0000'
     * with 000.
     */
    @TestTemplate
    void theSsnIsShownWithHyphensAndTheScoreWithItsZeros(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_1.id());
        assertEquals("000000001", shown(screen, "ACSTNUM"), "ACSTNUM");
        assertEquals("020-97-3888", shown(screen, "ACSTSSN"), "ACSTSSN");
        assertEquals("274", shown(screen, "ACSTFCO"), "ACSTFCO");

        lookUp(screen, ACCOUNT_60.id());
        assertEquals("000000060", shown(screen, "ACSTNUM"), "ACSTNUM");
        assertEquals("000-00-0001", shown(screen, "ACSTSSN"), "ACSTSSN");
        assertEquals("005", shown(screen, "ACSTFCO"), "ACSTFCO");

        lookUp(screen, ACCOUNT_61.id());
        assertEquals("999-99-9999", shown(screen, "ACSTSSN"), "ACSTSSN");
        assertEquals("850", shown(screen, "ACSTFCO"), "ACSTFCO");

        lookUp(screen, ACCOUNT_62.id());
        assertEquals("000-00-0000", shown(screen, "ACSTSSN"), "ACSTSSN");
        assertEquals("000", shown(screen, "ACSTFCO"), "ACSTFCO");
        showing(ACCOUNT_62, CUSTOMER_62).on(screen);
    }

    /**
     * The ZIP shows the first five of its ten characters and each phone number the first
     * thirteen of its fifteen; address line 3 is shown under City. '12546-1234' shows '12546',
     * '19852-6716' shows '19852', '9876543210' shows '98765'; '+1(908)119-8310' shows
     * '+1(908)119-83' and '123456789012345' shows '1234567890123'.
     */
    @TestTemplate
    void theZipAndThePhoneNumbersAreCutToTheirFields(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_60.id());
        assertEquals("12546", shown(screen, "ACSZIPC"), "ACSZIPC");
        assertEquals("+1(908)119-83", shown(screen, "ACSPHN1"), "ACSPHN1");
        assertEquals("001 908 119 8", shown(screen, "ACSPHN2"), "ACSPHN2");
        assertEquals("saint-Jean-sur-Richelieu", shown(screen, "ACSCITY"), "ACSCITY");

        lookUp(screen, ACCOUNT_3.id());
        assertEquals("19852", shown(screen, "ACSZIPC"), "ACSZIPC");
        assertEquals("(950)396-9024", shown(screen, "ACSPHN1"), "ACSPHN1");
        assertEquals("New Gladys", shown(screen, "ACSCITY"), "ACSCITY");
        showing(ACCOUNT_3, CUSTOMER_3).on(screen);

        lookUp(screen, ACCOUNT_61.id());
        assertEquals("98765", shown(screen, "ACSZIPC"), "ACSZIPC");
        assertEquals("(999)999-9999", shown(screen, "ACSPHN1"), "ACSPHN1");
        assertEquals("1234567890123", shown(screen, "ACSPHN2"), "ACSPHN2");
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);
    }

    /**
     * Text is shown as stored, in its own case and with every character: names with a hyphen
     * and apostrophes, an address with punctuation, a state and a country in small letters, a
     * government id with marks, a status of N and a holder flag of N, a group of four letters.
     */
    @TestTemplate
    void textIsShownAsStored(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_60.id());

        assertEquals("N", shown(screen, "ACSTTUS"), "ACSTTUS");
        assertEquals("GOLD", shown(screen, "AADDGRP"), "AADDGRP");
        assertEquals("mary-Ann", shown(screen, "ACSFNAM"), "ACSFNAM");
        assertEquals("d'Arcy", shown(screen, "ACSMNAM"), "ACSMNAM");
        assertEquals("O'Neil", shown(screen, "ACSLNAM"), "ACSLNAM");
        assertEquals("1 a Street; unit #2 (rear)", shown(screen, "ACSADL1"), "ACSADL1");
        assertEquals("c/o Mr. & Mrs. Smith", shown(screen, "ACSADL2"), "ACSADL2");
        assertEquals("qc", shown(screen, "ACSSTTE"), "ACSSTTE");
        assertEquals("can", shown(screen, "ACSCTRY"), "ACSCTRY");
        assertEquals("a-1/b.2", shown(screen, "ACSGOVT"), "ACSGOVT");
        assertEquals("A1B2C3D4E5", shown(screen, "ACSEFTC"), "ACSEFTC");
        assertEquals("N", shown(screen, "ACSPFLG"), "ACSPFLG");
        showing(ACCOUNT_60, CUSTOMER_60).on(screen);
    }

    /**
     * Dates are the ten characters of the record, a date of the calendar or not: '0000-00-00',
     * '9999-12-31', 'not a date', the 29th of February of a leap year, a 30th of February and a
     * month 13 are shown as they are stored, for the account's three dates and the date of
     * birth.
     */
    @TestTemplate
    void datesAreShownAsStoredWhetherTheyAreDatesOrNot(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_60.id());
        assertEquals("0000-00-00", shown(screen, "ADTOPEN"), "ADTOPEN");
        assertEquals("9999-12-31", shown(screen, "AEXPDT"), "AEXPDT");
        assertEquals("not a date", shown(screen, "AREISDT"), "AREISDT");
        assertEquals("0000-00-00", shown(screen, "ACSTDOB"), "ACSTDOB");

        lookUp(screen, ACCOUNT_61.id());
        assertEquals("2024-02-29", shown(screen, "ADTOPEN"), "ADTOPEN");
        assertEquals("2023-02-30", shown(screen, "AEXPDT"), "AEXPDT");
        assertEquals("1999-13-01", shown(screen, "AREISDT"), "AREISDT");
        assertEquals("not a date", shown(screen, "ACSTDOB"), "ACSTDOB");
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);
    }

    /**
     * A field filled to its last position in the record is shown in full: 25 characters of each
     * name, 50 of each address line, 10 of the group, 20 of the government id, 10 of the EFT
     * account id. A status and a holder flag that are a blank or another letter are shown as
     * they are.
     */
    @TestTemplate
    void fieldsFilledToTheirLastPositionAreShownInFull(ScreenTestContext screen) {
        openAccountView(screen);

        lookUp(screen, ACCOUNT_61.id());
        assertEquals("", shown(screen, "ACSTTUS"), "ACSTTUS");
        assertEquals("GOLDMEMBER", shown(screen, "AADDGRP"), "AADDGRP");
        assertEquals("Maximiliana-Alexandrina-Q", shown(screen, "ACSFNAM"), "ACSFNAM");
        assertEquals("Bartholomew-Christopher-J", shown(screen, "ACSMNAM"), "ACSMNAM");
        assertEquals("Featherstonehaugh-Cholmon", shown(screen, "ACSLNAM"), "ACSLNAM");
        assertEquals("Flat 1234, Building 56, 7890 The Long Winding Road", shown(screen, "ACSADL1"), "ACSADL1");
        assertEquals("Second Floor West Wing behind the Blue Door, no 9", shown(screen, "ACSADL2"), "ACSADL2");
        assertEquals("Llanfairpwllgwyngyllgogerychwyrndrobwllllantysilio", shown(screen, "ACSCITY"), "ACSCITY");
        assertEquals("ZZ", shown(screen, "ACSSTTE"), "ACSSTTE");
        assertEquals("ZZZ", shown(screen, "ACSCTRY"), "ACSCTRY");
        assertEquals("GOVT-ID-0123456789-Z", shown(screen, "ACSGOVT"), "ACSGOVT");
        assertEquals("9999999999", shown(screen, "ACSEFTC"), "ACSEFTC");
        assertEquals("", shown(screen, "ACSPFLG"), "ACSPFLG");
        showing(ACCOUNT_61, CUSTOMER_61).on(screen);

        lookUp(screen, ACCOUNT_62.id());
        assertEquals("x", shown(screen, "ACSTTUS"), "ACSTTUS");
        assertEquals("x", shown(screen, "ACSPFLG"), "ACSPFLG");
        showing(ACCOUNT_62, CUSTOMER_62).on(screen);
    }
}
