package carddemo.screens.cotrn02c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import carddemo.harness.HarnessConfig;
import carddemo.harness.SampleData;
import carddemo.harness.ScreenData;
import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * The file requests of Transaction Add and what the program makes of each answer: the
 * cross-reference read by account or by card (READ-CXACAIX-FILE, READ-CCXREF-FILE), the highest
 * transaction id read backward for the next id and for the copy of F5 (STARTBR-, READPREV-,
 * ENDBR-TRANSACT-FILE), and the new record written (WRITE-TRANSACT-FILE). Every answer is a
 * message on the form, and the conversation goes on.
 */
@ScreenTest(config = HarnessConfig.class)
class Cotrn02cFileScreenTest extends Cotrn02cConversation {

    /**
     * A cross-reference that cannot be read: by account 'Unable to lookup Acct in XREF AIX
     * file...' with no card filled in, by card 'Unable to lookup Card # in XREF file...' with
     * no account filled in; the complete transaction and the Y stay, nothing is added, and the
     * message carries no response number. F4 and F3 work as ever.
     */
    @TestTemplate
    void aCrossReferenceThatCannotBeReadIsAnsweredWithItsMessage(ScreenTestContext screen) throws Exception {
        openForm(screen);
        takeAway(ScreenData.File.CCXREF);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        completeForm().with("CONFIRM", "Y").message(ACCOUNT_LOOKUP_FAILED).on(screen);

        screen.clearField("ACTIDIN");
        enter(screen, "CARDNIN", CARD_1);
        completeForm().with("ACTIDIN", "").with("CARDNIN", CARD_1).with("CONFIRM", "Y").message(CARD_LOOKUP_FAILED)
                .on(screen);
        assertNothingAdded();

        screen.pressFunctionKey("F5");
        completeForm().with("ACTIDIN", "").with("CARDNIN", CARD_1).with("CONFIRM", "Y").message(CARD_LOOKUP_FAILED)
                .on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertNothingAdded();
    }

    /**
     * An account with two cards is reached by the number of either card: the card read is the
     * one typed, and with the rest of the form and a Y the transaction is added for it.
     */
    @TestTemplate
    void aCardOfAnAccountWithTwoCardsIsReadByItsOwnNumber(ScreenTestContext screen) {
        reseed(data -> {
            SampleData.load(data);
            data.add(ScreenData.File.CCXREF, crossReference("4000000000000001", "000000001", ACCOUNT_1));
        });
        openForm(screen);

        typeTransaction(screen);
        enter(screen, "CARDNIN", "4000000000000001", "CONFIRM", "Y");

        addedPage(FIRST_NEW_ID).on(screen);
        written().with("CARDNIN", "4000000000000001").under(FIRST_NEW_ID);
    }

    /**
     * The cross-reference alone decides whether an account or a card exists; the account file
     * and the card file are never read. An account that is closed with a card that is inactive
     * and expired, and then an account and a card whose records are gone, still get their
     * transaction; an account and a card that are on their files but on no cross-reference are
     * not found.
     */
    @TestTemplate
    void onlyTheCrossReferenceIsAskedAboutAnAccountOrACard(ScreenTestContext screen) throws Exception {
        openForm(screen);
        rewrite(ScreenData.File.ACCTDAT, ACCOUNT_1, bytes -> {
            AccountRecord account = AccountRecord.decode(bytes);
            account.setActiveStatus("N");
            account.setExpirationDate(new StoredDate("2000-01-01"));
            return account.encode();
        });
        rewrite(ScreenData.File.CARDDAT, CARD_1, bytes -> {
            CardRecord card = CardRecord.decode(bytes);
            card.setActiveStatus("N");
            card.setExpirationDate(new StoredDate("2000-01-01"));
            return card.encode();
        });
        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage(FIRST_NEW_ID).on(screen);
        written().under(FIRST_NEW_ID);

        delete(ScreenData.File.ACCTDAT, ACCOUNT_1);
        delete(ScreenData.File.CARDDAT, CARD_1);
        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage(SECOND_NEW_ID).on(screen);
        written().under(SECOND_NEW_ID);

        deleteCrossReference(CARD_2, ACCOUNT_2);
        typeTransaction(screen);
        enter(screen, "ACTIDIN", ACCOUNT_2, "CONFIRM", "Y");
        completeForm().with("ACTIDIN", ACCOUNT_2).with("CONFIRM", "Y").message(ACCOUNT_NOT_FOUND).on(screen);

        screen.clearField("ACTIDIN");
        enter(screen, "CARDNIN", CARD_2);
        completeForm().with("ACTIDIN", "").with("CARDNIN", CARD_2).with("CONFIRM", "Y").message(CARD_NOT_FOUND)
                .on(screen);
        assertEquals(302, transactions(), "records on TRANSACT");
    }

    /**
     * A transaction file that cannot be opened: Enter with a complete form and Y answers
     * 'Unable to lookup Transaction...' with the fields as they were judged and the Y; F5 with
     * an account number answers the same and copies nothing. The message carries no response
     * number, and the conversation goes on: F4 blanks the form and F3 leads to the menu.
     */
    @TestTemplate
    void aTransactionFileThatCannotBeOpenedIsAnsweredWithItsMessage(ScreenTestContext screen) throws Exception {
        openForm(screen);
        takeAway(ScreenData.File.TRANSACT);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        refused(TRANSACTION_LOOKUP_FAILED).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        type(screen, "ACTIDIN", ACCOUNT_2, "TDESC", "kept");
        screen.pressFunctionKey("F5");
        emptyForm().with("ACTIDIN", ACCOUNT_2).with("CARDNIN", CARD_2).with("TDESC", "kept")
                .message(TRANSACTION_LOOKUP_FAILED).on(screen);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
    }

    /**
     * A transaction file with no record. F5 finds nothing to copy: the account typed and its
     * card, the Y and 'Type CD can NOT be empty...', and nothing is written; what the amount
     * field shows there is not asserted, because the program moves to it an amount that no
     * record supplied. The complete form with Y then adds the first transaction under the id
     * 0000000000000001 and the next under 0000000000000002, each with the fields of the form.
     */
    @TestTemplate
    void onAnEmptyTransactionFileF5CopiesNothingAndTheFirstIdIsOne(ScreenTestContext screen) throws Exception {
        openForm(screen);
        emptyTheTransactionFile();

        type(screen, "ACTIDIN", ACCOUNT_1, "CONFIRM", "Y");
        screen.pressFunctionKey("F5");
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).with("TRNAMT", null).with("CONFIRM", "Y")
                .message(TYPE_EMPTY).on(screen);
        assertEquals(0, transactions(), "records on TRANSACT");

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("0000000000000001").on(screen);
        written().unusedEnd(null).under("0000000000000001");
        assertEquals(1, transactions(), "records on TRANSACT");

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("0000000000000002").on(screen);
        written().unusedEnd(null).under("0000000000000002");
        assertEquals(2, transactions(), "records on TRANSACT");
    }

    /**
     * After the id 9999999999999999 the next id is 0000000000000000: the seventeenth digit is
     * dropped, and the new record is the first of the file. The add after that works out the
     * same id again and is refused with 'Tran ID already exist...': the fields and the Y stay,
     * the file is as it was, and Enter again gives the same answer.
     */
    @TestTemplate
    void afterTheHighestIdThereIsTheIdOfZerosAndThenNoFreeId(ScreenTestContext screen) {
        withTransactions(transaction("9999999999999999"));
        openForm(screen);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("0000000000000000").on(screen);
        written().under("0000000000000000");
        Map<String, Map<String, String>> afterTheAdd = allRecords();
        assertEquals("30".repeat(16), afterTheAdd.get("TRANSACT").keySet().iterator().next(),
                "the first transaction of the file");

        typeCompleteFormWithY(screen);
        enter(screen, "TDESC", "Second purchase");
        refused(ID_ALREADY_EXISTS).with("TDESC", "Second purchase").on(screen);
        assertNothingWritten(afterTheAdd);

        screen.pressEnter();
        refused(ID_ALREADY_EXISTS).with("TDESC", "Second purchase").on(screen);
        assertNothingWritten(afterTheAdd);

        screen.pressFunctionKey("F4");
        emptyForm().on(screen);
    }

    /**
     * A highest id whose last character is no digit is read as the digit that character
     * stands for before one is added. Fifteen nines and the letter A: read as ending in 1, the
     * transaction is added under 9999999999999992 and the record with the letter stays as it
     * is. Fifteen nines and the letter I: read as ending in 9, and the seventeenth digit of the
     * sum is dropped: 0000000000000000. Fifteen nines and a space: read as ending in 0, added
     * under 9999999999999991.
     */
    @TestTemplate
    void aLastCharacterThatIsNoDigitInTheHighestIdIsReadAsItsDigit(ScreenTestContext screen) throws Exception {
        withTransactions(transaction("999999999999999A"));
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);

        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("9999999999999992").on(screen);
        written().under("9999999999999992");
        assertOnlyAdded(before, "9999999999999992");

        delete(ScreenData.File.TRANSACT, "999999999999999A");
        delete(ScreenData.File.TRANSACT, "9999999999999992");
        addTransaction(transaction("999999999999999I").encode());
        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("0000000000000000").on(screen);
        written().under("0000000000000000");
        assertEquals(302, transactions(), "records on TRANSACT");

        delete(ScreenData.File.TRANSACT, "999999999999999I");
        delete(ScreenData.File.TRANSACT, "0000000000000000");
        addTransaction(transaction("999999999999999 ").encode());
        typeCompleteFormWithY(screen);
        screen.pressEnter();
        addedPage("9999999999999991").on(screen);
        written().under("9999999999999991");
        assertEquals(302, transactions(), "records on TRANSACT");
    }

    /**
     * F5 puts the copy on the page and judges it like typed input, so a last transaction the
     * form itself would not accept is refused by the test it fails: complete with a time of
     * day in both timestamps it asks for the confirmation; a type that is no number, a
     * description of spaces, an origination timestamp that begins with the month, a city of
     * spaces and a processing timestamp of spaces each get their own message, with the copied
     * fields on the page.
     */
    @TestTemplate
    void f5JudgesTheCopyOfTheLastTransactionLikeTypedInput(ScreenTestContext screen) throws Exception {
        withTransactions(transaction("0000000996722790"));
        Map<String, Map<String, String>> before = allRecords();
        openForm(screen);
        Shown copy = emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).with("TTYPCD", "03")
                .with("TCATCD", "0005").with("TRNSRC", "OPERATOR").with("TDESC", "Refund at Harbour Books")
                .with("TRNAMT", "-00000050.00").with("TORIGDT", "2022-06-10").with("TPROCDT", "2022-06-11")
                .with("MID", "800000001").with("MNAME", "Harbour Books").with("MCITY", "Tacoma")
                .with("MZIP", "98402-1234");

        type(screen, "ACTIDIN", ACCOUNT_1);
        screen.pressFunctionKey("F5");
        copy.message(CONFIRM_REQUEST).on(screen);
        assertNothingWritten(before);

        TransactionRecord letters = transaction("0000000996722791");
        letters.setTypeCode("DB");
        addTransaction(letters.encode());
        screen.pressFunctionKey("F5");
        copy.with("TTYPCD", "DB").message(TYPE_NOT_NUMERIC).on(screen);

        TransactionRecord noDescription = transaction("0000000996722792");
        noDescription.setDescription("");
        addTransaction(noDescription.encode());
        screen.pressFunctionKey("F5");
        copy.with("TTYPCD", "03").with("TDESC", "").message(DESCRIPTION_EMPTY).on(screen);

        TransactionRecord monthFirst = transaction("0000000996722793");
        monthFirst.setOriginTimestamp("06/10/2022 19:27:53");
        addTransaction(monthFirst.encode());
        screen.pressFunctionKey("F5");
        copy.with("TDESC", "Refund at Harbour Books").with("TORIGDT", "06/10/2022").message(ORIG_DATE_FORMAT)
                .on(screen);

        TransactionRecord noCity = transaction("0000000996722794");
        noCity.setMerchantCity("");
        addTransaction(noCity.encode());
        screen.pressFunctionKey("F5");
        copy.with("TORIGDT", "2022-06-10").with("MCITY", "").message(MERCHANT_CITY_EMPTY).on(screen);

        TransactionRecord notProcessed = transaction("0000000996722795");
        notProcessed.setProcessingTimestamp("");
        addTransaction(notProcessed.encode());
        screen.pressFunctionKey("F5");
        copy.with("MCITY", "Tacoma").with("TPROCDT", "").message(PROC_DATE_EMPTY).on(screen);
        assertEquals(306, transactions(), "records on TRANSACT");
        assertNull(stored(ScreenData.File.TRANSACT, "0000000996722796"), "a transaction was written");
    }

    /**
     * How F5 shows a record: the amount through the form's picture, so that an amount of nine
     * digits before the point loses its first; the first 60 characters of the description, the
     * first 30 of the merchant name, the first 25 of the city; the first ten characters of
     * each timestamp. With Y the copy is added from the page: the new record holds the
     * shortened texts, the amount shown and timestamps of the date alone. The 20 bytes behind
     * the last field of a record are not set by the program: the new record carries those of
     * the transaction that was the highest on file, here the letters A to T, where the sample
     * file has spaces.
     */
    @TestTemplate
    void f5ShowsARecordAsFarAsTheFieldsOfTheFormHoldIt(ScreenTestContext screen) {
        TransactionRecord large = transaction("0000000996722790");
        large.setAmount(new BigDecimal("123456789.01"));
        large.setDescription("D".repeat(59) + "E" + "F".repeat(40));
        large.setMerchantName("N".repeat(29) + "O" + "P".repeat(20));
        large.setMerchantCity("C".repeat(24) + "D" + "E".repeat(25));
        byte[] highest = large.encode();
        System.arraycopy("ABCDEFGHIJKLMNOPQRST".getBytes(StandardCharsets.ISO_8859_1), 0, highest, 330, 20);
        withTransactionRecords(highest);
        openForm(screen);

        type(screen, "ACTIDIN", ACCOUNT_1);
        screen.pressFunctionKey("F5");
        emptyForm().with("ACTIDIN", ACCOUNT_1).with("CARDNIN", CARD_1).with("TTYPCD", "03").with("TCATCD", "0005")
                .with("TRNSRC", "OPERATOR").with("TDESC", "D".repeat(59) + "E").with("TRNAMT", "+23456789.01")
                .with("TORIGDT", "2022-06-10").with("TPROCDT", "2022-06-11").with("MID", "800000001")
                .with("MNAME", "N".repeat(29) + "O").with("MCITY", "C".repeat(24) + "D").with("MZIP", "98402-1234")
                .message(CONFIRM_REQUEST).on(screen);

        confirm(screen);
        addedPage("0000000996722791").on(screen);
        written().with("TTYPCD", "03").with("TCATCD", "0005").with("TRNSRC", "OPERATOR")
                .with("TDESC", "D".repeat(59) + "E").amountDigits("0234567890").with("MID", "800000001")
                .with("MNAME", "N".repeat(29) + "O").with("MCITY", "C".repeat(24) + "D").with("MZIP", "98402-1234")
                .with("TORIGDT", "2022-06-10").with("TPROCDT", "2022-06-11").unusedEnd("ABCDEFGHIJKLMNOPQRST")
                .under("0000000996722791");
    }
}
