package carddemo.web.records;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.web.records.AccountRecord;
import carddemo.web.records.CardCrossReferenceRecord;
import carddemo.web.records.CardRecord;
import carddemo.web.records.CustomerRecord;
import carddemo.web.records.RecordCodec;
import carddemo.web.records.StoredDate;
import carddemo.web.records.TransactionRecord;
import carddemo.web.records.UserRecord;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The record codec: character fields, digits, and the mainframe sign form of signed fields. */
class RecordCodecTest {

    private static String written(BigDecimal value, int digits, int scale) {
        return new String(RecordCodec.writer(digits).signed(value, digits, scale).bytes(), StandardCharsets.ISO_8859_1);
    }

    private static BigDecimal read(String stored, int scale) {
        return RecordCodec.reader(stored.getBytes(StandardCharsets.ISO_8859_1), stored.length())
                .signed(stored.length(), scale);
    }

    /** +123.45 in S9(9)V99 ends in E and -123.45 in N, which on the mainframe are the bytes C5 and D5. */
    @Test
    void signedAmountsEndInTheMainframeOverpunch() {
        assertEquals("0000001234E", written(new BigDecimal("123.45"), 11, 2));
        assertEquals("0000001234N", written(new BigDecimal("-123.45"), 11, 2));
        Charset ebcdic = Charset.forName("IBM037");
        assertArrayEquals(new byte[] {(byte) 0xC5}, "E".getBytes(ebcdic));
        assertArrayEquals(new byte[] {(byte) 0xD5}, "N".getBytes(ebcdic));
    }

    /** Every last digit 0 to 9 is written as { A to I when positive and as } J to R when negative. */
    @Test
    void everySignNibbleIsWrittenInTheMainframeForm() {
        String positive = "{ABCDEFGHI";
        String negative = "}JKLMNOPQR";
        for (int digit = 0; digit <= 9; digit++) {
            BigDecimal value = new BigDecimal("1.0" + digit);
            assertEquals("10" + positive.charAt(digit), written(value, 3, 2), "+1.0" + digit);
            assertEquals("10" + negative.charAt(digit), written(value.negate(), 3, 2), "-1.0" + digit);
        }
    }

    /** Every sign overpunch reads back as its digit with its sign; a plain digit reads as positive. */
    @Test
    void everySignNibbleIsRead() {
        String positive = "{ABCDEFGHI";
        String negative = "}JKLMNOPQR";
        for (int digit = 0; digit <= 9; digit++) {
            assertEquals(new BigDecimal("12.3" + digit), read("123" + positive.charAt(digit), 2));
            assertEquals(new BigDecimal("-12.3" + digit), read("123" + negative.charAt(digit), 2));
            assertEquals(new BigDecimal("12.3" + digit), read("123" + digit, 2));
        }
    }

    /** What is written is what is read, for negative values, zero and the largest value of the field. */
    @Test
    void signedValuesRoundTrip() {
        for (String text : new String[] {"0.00", "0.01", "-0.01", "-1.00", "50.05", "-50.05", "9999999999.99",
            "-9999999999.99"}) {
            BigDecimal value = new BigDecimal(text);
            assertEquals(value, read(written(value, 12, 2), 2), text);
        }
        assertEquals("00000000000{", written(BigDecimal.ZERO, 12, 2));
        assertEquals("99999999999R", written(new BigDecimal("-9999999999.99"), 12, 2));
    }

    /** Decimals beyond the scale and digits beyond the size are dropped, as a MOVE drops them. */
    @Test
    void signedValuesAreTruncatedNotRounded() {
        assertEquals("12C", written(new BigDecimal("1.239"), 3, 2));
        assertEquals("12L", written(new BigDecimal("-91.234"), 3, 2));
        assertEquals("00{", written(new BigDecimal("-0.001"), 3, 2));
        assertEquals("00{", written(null, 3, 2));
    }

    /** Content that is neither digits nor a sign reads by the low four bits and never fails. */
    @Test
    void damagedSignedFieldsStillRead() {
        assertEquals(new BigDecimal("0.00"), read("   ", 2));
        assertEquals(new BigDecimal("1.23"), read("ABC", 2));
        assertEquals(new BigDecimal("-0.01"), read("\u0000\u0000J", 2));
    }

    /** Whether the signed fields read from a record held numbers, asked after the fields were read. */
    private static boolean numbers(String... storedFields) {
        String record = String.join("", storedFields);
        RecordCodec.Reader in = RecordCodec.reader(record.getBytes(StandardCharsets.ISO_8859_1), record.length());
        for (String field : storedFields) {
            in.signed(field.length(), 2);
        }
        return in.signedFieldsAreNumbers();
    }

    /**
     * A signed field holds a number when every position is a digit and the last is a digit alone
     * or with its sign. Anything else in any position is no number: an asterisk, a space, a
     * letter that is no sign, a sign that is not in the last position, LOW-VALUES.
     */
    @Test
    void aSignedFieldHoldsANumberOrNot() {
        for (String number : new String[] {"000000000000", "999999999999", "00000001234E", "00000001234N", "00000000000{",
            "00000000000}", "12345678901A", "12345678901I", "12345678901J", "12345678901R", "5", "{", "R"}) {
            assertTrue(numbers(number), number);
        }
        for (String other : new String[] {"************", "            ", "00000000000*", "*00000000000", "00000*000000",
            "00000000000 ", " 00000000000", "00000000000S", "00000000000Z", "00000000000a", "00000000000j",
            "0000000000E0", "E00000000000", "-00000001234", "0000000012.5", "00000001234+", "00000001234-",
            "\u0000\u0000\u0000\u0000", "000\u00FF", "*", " "}) {
            assertFalse(numbers(other), "'" + other + "'");
        }
    }

    /** One field that holds no number is enough, wherever it stands among the signed fields of a record. */
    @Test
    void everySignedFieldOfARecordIsLookedAt() {
        assertTrue(numbers("0000001234E", "0000001234N", "00000000000"));
        assertFalse(numbers("***********", "0000001234N", "00000000000"));
        assertFalse(numbers("0000001234E", "***********", "00000000000"));
        assertFalse(numbers("0000001234E", "0000001234N", "***********"));
        RecordCodec.Reader in = RecordCodec.reader("AB***".getBytes(StandardCharsets.ISO_8859_1), 5);
        assertTrue(in.signedFieldsAreNumbers(), "before any signed field is read");
        in.text(2);
        assertTrue(in.signedFieldsAreNumbers(), "a character field is not looked at");
        in.signed(3, 2);
        assertFalse(in.signedFieldsAreNumbers());
    }

    /**
     * An account record tells whether its five amounts held numbers when it was read: the balance
     * at position 13, the credit limit at 25, the cash credit limit at 37, the cycle credit at 79
     * and the cycle debit at 91 of the record, twelve characters each. The amounts of a damaged
     * record are still read, and nothing else in the record is looked at.
     */
    @Test
    void anAccountRecordTellsWhetherItsAmountsAreNumbers() {
        AccountRecord account = new AccountRecord();
        assertTrue(account.amountsAreNumbers(), "a new record");
        account.setId("00000000001");
        account.setCurrentBalance(new BigDecimal("-194.00"));
        account.setCreditLimit(new BigDecimal("2020.00"));
        account.setCurrentCycleDebit(new BigDecimal("0.01"));
        byte[] stored = account.encode();
        assertTrue(AccountRecord.decode(stored).amountsAreNumbers());

        for (int at : new int[] {12, 24, 36, 78, 90}) {
            for (String content : new String[] {"************", "            ", "00000000000*", "0000000 000{"}) {
                byte[] damaged = stored.clone();
                System.arraycopy(content.getBytes(StandardCharsets.ISO_8859_1), 0, damaged, at, 12);
                AccountRecord read = AccountRecord.decode(damaged);
                assertFalse(read.amountsAreNumbers(), "'" + content + "' at position " + (at + 1));
                assertEquals("00000000001", read.getId());
                read.setCurrentBalance(BigDecimal.ONE);
                read.setCreditLimit(BigDecimal.ONE);
                read.setCashCreditLimit(BigDecimal.ONE);
                read.setCurrentCycleCredit(BigDecimal.ONE);
                read.setCurrentCycleDebit(BigDecimal.ONE);
                assertFalse(read.amountsAreNumbers(), "the answer is about the record as it was read");
            }
        }

        byte[] otherFields = stored.clone();
        for (int at = 0; at < stored.length; at++) {
            boolean amount = at >= 12 && at < 48 || at >= 78 && at < 102;
            if (!amount) {
                otherFields[at] = '*';
            }
        }
        assertTrue(AccountRecord.decode(otherFields).amountsAreNumbers(), "only the amounts are looked at");
        assertEquals(new BigDecimal("-194.00"), AccountRecord.decode(otherFields).getCurrentBalance());
    }

    /** A character field is cut or padded with spaces; a numeric field keeps its last digits, zero filled. */
    @Test
    void textAndDigitsFitTheirField() {
        assertEquals("AB  ", RecordCodec.text("AB", 4));
        assertEquals("ABCD", RecordCodec.text("ABCDEF", 4));
        assertEquals("    ", RecordCodec.text(null, 4));
        assertEquals("0042", RecordCodec.digits("42", 4));
        assertEquals("3456", RecordCodec.digits("123456", 4));
        assertEquals("0000", RecordCodec.digits(null, 4));
        assertEquals("\u0000\u0000", RecordCodec.neverFilled(2));
        assertEquals("ÿÿ", RecordCodec.highestKey(2));
    }

    /**
     * A character has the code it has in code page 037: a space X'40', the marks between, the
     * lower-case letters from X'81', the upper-case letters from X'C1', the digits X'F0' to X'F9'.
     */
    @Test
    void aCharacterHasItsCodeInTheOriginalsCharacterSet() {
        assertEquals(0x40, RecordCodec.code(' '));
        assertEquals(0x4B, RecordCodec.code('.'));
        assertEquals(0x4E, RecordCodec.code('+'));
        assertEquals(0x5B, RecordCodec.code('$'));
        assertEquals(0x5C, RecordCodec.code('*'));
        assertEquals(0x60, RecordCodec.code('-'));
        assertEquals(0x6B, RecordCodec.code(','));
        assertEquals(0x81, RecordCodec.code('a'));
        assertEquals(0x91, RecordCodec.code('j'));
        assertEquals(0xA2, RecordCodec.code('s'));
        assertEquals(0xA9, RecordCodec.code('z'));
        assertEquals(0xC0, RecordCodec.code('{'));
        assertEquals(0xC1, RecordCodec.code('A'));
        assertEquals(0xC9, RecordCodec.code('I'));
        assertEquals(0xD0, RecordCodec.code('}'));
        assertEquals(0xD1, RecordCodec.code('J'));
        assertEquals(0xD9, RecordCodec.code('R'));
        assertEquals(0xE2, RecordCodec.code('S'));
        assertEquals(0xE7, RecordCodec.code('X'));
        assertEquals(0xE9, RecordCodec.code('Z'));
        assertEquals(0xF0, RecordCodec.code('0'));
        assertEquals(0xF9, RecordCodec.code('9'));
        assertEquals(0xFB, RecordCodec.code('Û'));
        assertEquals(0xFC, RecordCodec.code('Ü'));
        assertEquals(0x25, RecordCodec.code('\n'));
    }

    /** LOW-VALUES is code X'00' and HIGH-VALUES X'FF'; a character outside ISO 8859-1 has the code of the question mark, X'6F'. */
    @Test
    void lowValuesHighValuesAndForeignCharactersHaveACode() {
        assertEquals(0x00, RecordCodec.code(RecordCodec.neverFilled(1).charAt(0)));
        assertEquals(0xFF, RecordCodec.code(RecordCodec.highestKey(1).charAt(0)));
        assertEquals(0x6F, RecordCodec.code('?'));
        assertEquals(0x6F, RecordCodec.code('€'));
        assertEquals(0x6F, RecordCodec.code('\u4E2D'));
    }

    /** No two characters of ISO 8859-1 have the same code. */
    @Test
    void everyCharacterHasACodeOfItsOwn() {
        boolean[] taken = new boolean[256];
        for (char c = 0; c <= 0xFF; c++) {
            int code = RecordCodec.code(c);
            assertFalse(taken[code], "code " + Integer.toHexString(code) + " twice, at character " + (int) c);
            taken[code] = true;
        }
    }

    /**
     * The digit half of a digit is the digit; of a letter it is the place of the letter in its
     * group of the character set: A to I and J to R are 1 to 9, S to Z are 2 to 9, in either case.
     */
    @Test
    void theDigitHalfOfDigitsAndLetters() {
        String[] characters = {"0", "1AJaj", "2BKSbks", "3CLTclt", "4DMUdmu", "5ENVenv", "6FOWfow", "7GPXgpx",
            "8HQYhqy", "9IRZirz"};
        for (int digit = 0; digit <= 9; digit++) {
            assertEquals(digit, RecordCodec.digitHalf((char) ('0' + digit)));
            for (char c : characters[digit].toCharArray()) {
                assertEquals(digit, RecordCodec.digitHalf(c), "digit half of '" + c + "'");
            }
        }
    }

    /**
     * A space, a hyphen, the two braces and LOW-VALUES have the digit half 0. A point, a dollar
     * sign and a comma have 11, an asterisk 12, a plus sign 14, a question mark and HIGH-VALUES
     * 15: none of them a digit.
     */
    @Test
    void theDigitHalfOfMarks() {
        for (char zero : new char[] {' ', '-', '{', '}', '&', '\u0000'}) {
            assertEquals(0, RecordCodec.digitHalf(zero), "digit half of character " + (int) zero);
        }
        assertEquals(1, RecordCodec.digitHalf('/'));
        assertEquals(11, RecordCodec.digitHalf('.'));
        assertEquals(11, RecordCodec.digitHalf('$'));
        assertEquals(11, RecordCodec.digitHalf(','));
        assertEquals(12, RecordCodec.digitHalf('*'));
        assertEquals(12, RecordCodec.digitHalf('%'));
        assertEquals(13, RecordCodec.digitHalf('_'));
        assertEquals(14, RecordCodec.digitHalf('+'));
        assertEquals(15, RecordCodec.digitHalf('?'));
        assertEquals(15, RecordCodec.digitHalf('€'));
        assertEquals(15, RecordCodec.digitHalf('ÿ'));
    }

    /**
     * Characters moved to an unsigned numeric field of their length keep every character but the
     * last, which becomes the digit its code ends in: A is 1, I is 9, J is 1, R is 9, S is 2, X is
     * 7, Z is 9, in either case; a space, a hyphen and the braces are 0. Digits stay as they are.
     */
    @Test
    void theLastCharacterOfAnUnsignedNumberIsCompletedToADigit() {
        assertEquals("4000000000000001", RecordCodec.readAsDigits("4000000000000001"));
        assertEquals("4000000000000001", RecordCodec.readAsDigits("400000000000000A"));
        assertEquals("4000000000000009", RecordCodec.readAsDigits("400000000000000I"));
        assertEquals("4000000000000001", RecordCodec.readAsDigits("400000000000000J"));
        assertEquals("4000000000000008", RecordCodec.readAsDigits("400000000000000Q"));
        assertEquals("4000000000000009", RecordCodec.readAsDigits("400000000000000R"));
        assertEquals("4000000000000002", RecordCodec.readAsDigits("400000000000000S"));
        assertEquals("4000000000000007", RecordCodec.readAsDigits("400000000000000X"));
        assertEquals("4000000000000009", RecordCodec.readAsDigits("400000000000000Z"));
        assertEquals("4000000000000005", RecordCodec.readAsDigits("400000000000000e"));
        assertEquals("4000000000000001", RecordCodec.readAsDigits("400000000000000j"));
        assertEquals("4000000000000009", RecordCodec.readAsDigits("400000000000000z"));
        assertEquals("00000000070", RecordCodec.readAsDigits("0000000007 "));
        assertEquals("00000000000", RecordCodec.readAsDigits("0000000000-"));
        assertEquals("00000000070", RecordCodec.readAsDigits("0000000007{"));
        assertEquals("00000000070", RecordCodec.readAsDigits("0000000007}"));
        assertEquals("1", RecordCodec.readAsDigits("A"));
        assertEquals("7", RecordCodec.readAsDigits("X"));
        assertEquals("0", RecordCodec.readAsDigits("\u0000"));
    }

    /** Only the last character is completed: a letter, a mark or a space before it stays as it is. */
    @Test
    void charactersBeforeTheLastAreKept() {
        assertEquals("J0000000001", RecordCodec.readAsDigits("J0000000001"));
        assertEquals("X9", RecordCodec.readAsDigits("X9"));
        assertEquals("0000 000001", RecordCodec.readAsDigits("0000 00000A"));
        assertEquals("4000*00000000001", RecordCodec.readAsDigits("4000*00000000001"));
        assertEquals("AB3", RecordCodec.readAsDigits("ABC"));
        assertEquals("€0", RecordCodec.readAsDigits("€ "));
    }

    /**
     * A last character whose code ends in no digit becomes the character of the completed code,
     * which is no digit either: an asterisk (X'5C') becomes Ü (X'FC'), a dollar sign, a point and
     * a comma (X'5B', X'4B', X'6B') become Û (X'FB'), a plus sign (X'4E') becomes Ú (X'FE').
     */
    @Test
    void aLastCharacterWithNoDigitInItsCodeBecomesNoDigit() {
        assertEquals("400000000000000\u00DC", RecordCodec.readAsDigits("400000000000000*"));
        assertEquals("400000000000000\u00DB", RecordCodec.readAsDigits("400000000000000$"));
        assertEquals("0000000007\u00DC", RecordCodec.readAsDigits("0000000007*"));
        assertEquals("1\u00DB", RecordCodec.readAsDigits("1."));
        assertEquals("1\u00DB", RecordCodec.readAsDigits("1,"));
        assertEquals("1\u00DA", RecordCodec.readAsDigits("1+"));
        assertEquals("1\u00FF", RecordCodec.readAsDigits("1?"));
    }

    /** Nothing moved is nothing: null and the empty text give the empty text. */
    @Test
    void noCharactersGiveNoNumber() {
        assertEquals("", RecordCodec.readAsDigits(""));
        assertEquals("", RecordCodec.readAsDigits(null));
    }

    /** A character outside ISO 8859-1 is written as a question mark; accented Latin-1 letters keep their byte. */
    @Test
    void textIsWrittenAsLatin1() {
        assertArrayEquals(new byte[] {(byte) 0xE9, '?', ' '}, RecordCodec.writer(3).text("é€", 3).bytes());
    }

    /** A new record holds spaces in character fields and zeros in numeric ones, at the copybook's length. */
    @Test
    void newRecordsAreInitialized() {
        assertEquals(80, new UserRecord().encode().length);
        assertEquals(300, new AccountRecord().encode().length);
        assertEquals(150, new CardRecord().encode().length);
        assertEquals(50, new CardCrossReferenceRecord().encode().length);
        assertEquals(500, new CustomerRecord().encode().length);
        assertEquals(350, new TransactionRecord().encode().length);
        String account = new String(new AccountRecord().encode(), StandardCharsets.ISO_8859_1);
        assertEquals("00000000000 00000000000{00000000000{00000000000{", account.substring(0, 48));
        assertEquals(" ".repeat(30), account.substring(48, 78));
    }

    /** A stored date that is a date of the calendar is offered as one; its parts are the stored characters. */
    @Test
    void aValidStoredDateIsADate() {
        StoredDate stored = new StoredDate("2024-02-29");
        assertEquals(Optional.of(LocalDate.of(2024, 2, 29)), stored.date());
        assertEquals("2024", stored.year());
        assertEquals("02", stored.month());
        assertEquals("29", stored.day());
        assertEquals("2023-09-09", StoredDate.of(LocalDate.of(2023, 9, 9)).text());
        assertEquals("0987-01-05", StoredDate.of(LocalDate.of(987, 1, 5)).text());
        assertEquals(new StoredDate("2023-09-09"), StoredDate.ofParts("2023", "09", "09"));
    }

    /** Stored or typed text that is no date is kept as it is and offered as no date; nothing fails. */
    @Test
    void malformedDatesAreKeptAndAreNoDate() {
        for (String text : new String[] {"2023-02-30", "2023-13-01", "2023-00-10", "2023/01/01", "          ", "20230101  ",
            "2023-1 -01", "ABCD-EF-GH", "\u0000".repeat(10), "2023-02-29"}) {
            StoredDate stored = new StoredDate(text);
            assertEquals(Optional.empty(), stored.date(), text);
            assertEquals(text, stored.text());
        }
        assertEquals("          ", new StoredDate(null).text());
        assertEquals("2023-01-01", new StoredDate("2023-01-01 and more").text());
        assertEquals("2023-9 -31", StoredDate.ofParts("2023", "9", "31").text());
        assertEquals(Optional.empty(), StoredDate.ofParts("2023", "9", "31").date());
        assertEquals(Optional.empty(), StoredDate.ofParts(null, "\u65e5", "-1").date());
    }

    /** A record with a malformed date is read, shows the date as stored, and is written back unchanged. */
    @Test
    void aMalformedStoredDateSurvivesReadAndWrite() {
        CardRecord card = new CardRecord();
        card.setNumber("4000000000000001");
        card.setExpirationDate(new StoredDate("2023-02-31"));
        byte[] stored = card.encode();
        assertEquals("2023-02-31", new String(stored, 80, 10, StandardCharsets.ISO_8859_1));
        CardRecord read = CardRecord.decode(stored);
        assertEquals("2023-02-31", read.getExpirationDate().text());
        assertEquals(Optional.empty(), read.getExpirationDate().date());
        assertArrayEquals(stored, read.encode());
        read.setExpirationDate(null);
        assertEquals("          ", read.getExpirationDate().text());
        AccountRecord account = new AccountRecord();
        assertEquals(Optional.empty(), account.getOpenDate().date());
        account.setOpenDate(StoredDate.of(LocalDate.of(2014, 11, 20)));
        account.setExpirationDate(new StoredDate("2025-05-20"));
        AccountRecord back = AccountRecord.decode(account.encode());
        assertEquals(Optional.of(LocalDate.of(2014, 11, 20)), back.getOpenDate().date());
        assertEquals(Optional.of(LocalDate.of(2025, 5, 20)), back.getExpirationDate().date());
        assertEquals("          ", back.getReissueDate().text());
        CustomerRecord customer = new CustomerRecord();
        customer.setDateOfBirth(new StoredDate("1961-06-08"));
        assertEquals(Optional.of(LocalDate.of(1961, 6, 8)), CustomerRecord.decode(customer.encode()).getDateOfBirth().date());
    }

    /** Fields are at the offsets the copybook CVTRA05Y gives them, the signed amount included. */
    @Test
    void transactionFieldsAreAtTheirCopybookOffsets() {
        TransactionRecord t = new TransactionRecord();
        t.setId("0000000000000042");
        t.setTypeCode("01");
        t.setCategoryCode("5");
        t.setSource("POS TERM");
        t.setDescription("Refund");
        t.setAmount(new BigDecimal("-504.78"));
        t.setMerchantId("800000000");
        t.setMerchantName("Acme");
        t.setMerchantCity("Springfield");
        t.setMerchantZip("12345");
        t.setCardNumber("4859452612877065");
        t.setOriginTimestamp("2024-01-15 08:30:00.000000");
        t.setProcessingTimestamp("2024-01-15 08:30:01.000000");
        String s = new String(t.encode(), StandardCharsets.ISO_8859_1);
        assertEquals("0000000000000042", s.substring(0, 16));
        assertEquals("01", s.substring(16, 18));
        assertEquals("0005", s.substring(18, 22));
        assertEquals("POS TERM  ", s.substring(22, 32));
        assertEquals("Refund", s.substring(32, 132).stripTrailing());
        assertEquals("0000005047Q", s.substring(132, 143));
        assertEquals("800000000", s.substring(143, 152));
        assertEquals("Acme", s.substring(152, 202).stripTrailing());
        assertEquals("Springfield", s.substring(202, 252).stripTrailing());
        assertEquals("12345     ", s.substring(252, 262));
        assertEquals("4859452612877065", s.substring(262, 278));
        assertEquals("2024-01-15 08:30:00.000000", s.substring(278, 304));
        assertEquals("2024-01-15 08:30:01.000000", s.substring(304, 330));
        assertEquals(" ".repeat(20), s.substring(330));
        assertEquals(new BigDecimal("-504.78"), TransactionRecord.decode(t.encode()).getAmount());
    }

    /**
     * An account as a file can hold it: a balance of +123.45, a credit limit that is a negative
     * zero, a cash credit limit of digits without a sign, a cycle credit of spaces, a cycle debit
     * that is no number, and something in the unused bytes at the end.
     */
    private static String storedAccount() {
        return "00000000001" + "Y" + "00000001234E" + "00000000000}" + "000000012345"
                + "2014-11-20" + "2025-05-20" + "2025-05-20" + "            " + "ABCDEFGH*JKL"
                + "12345     " + "GROUP     " + RecordCodec.text("leftover bytes \u0001\u00FF", 178);
    }

    private static String written(AccountRecord account) {
        return new String(account.encode(), StandardCharsets.ISO_8859_1);
    }

    /**
     * An account that is read and written back with only its balance set holds every other byte
     * as it was read, as the REWRITE of COBIL00C UPDATE-ACCTDAT-FILE after its one COMPUTE: the
     * four other amounts keep their characters, whether they are a negative zero, digits without
     * a sign, spaces or no number at all. The balance is written in the sign form of the codec.
     */
    @Test
    void anAmountThatWasNotSetIsWrittenBackAsItWasRead() {
        String stored = storedAccount();
        assertEquals(300, stored.length());
        AccountRecord untouched = AccountRecord.decode(stored.getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(stored, written(untouched));

        AccountRecord paid = AccountRecord.decode(stored.getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(new BigDecimal("123.45"), paid.getCurrentBalance());
        assertEquals(new BigDecimal("0.00"), paid.getCreditLimit());
        assertEquals(new BigDecimal("123.45"), paid.getCashCreditLimit());
        paid.setCurrentBalance(new BigDecimal("-10.00"));
        String after = written(paid);
        assertEquals("00000000001Y", after.substring(0, 12));
        assertEquals("00000000100}", after.substring(12, 24));
        assertEquals("00000000000}", after.substring(24, 36));
        assertEquals("000000012345", after.substring(36, 48));
        assertEquals("2014-11-202025-05-202025-05-20", after.substring(48, 78));
        assertEquals("            ", after.substring(78, 90));
        assertEquals("ABCDEFGH*JKL", after.substring(90, 102));
        assertEquals(stored.substring(102), after.substring(102));
        assertEquals(stored, written(AccountRecord.decode(stored.getBytes(StandardCharsets.ISO_8859_1))),
                "reading the record again changes nothing");
    }

    /**
     * An amount that was set is written in the sign form of the codec, also when it is set to
     * the value it had: a negative zero becomes a positive one, digits without a sign get their
     * sign, and the amounts that were not set stay as they were read.
     */
    @Test
    void anAmountThatWasSetIsWrittenInTheSignFormOfTheCodec() {
        String stored = storedAccount();
        AccountRecord account = AccountRecord.decode(stored.getBytes(StandardCharsets.ISO_8859_1));
        account.setCreditLimit(new BigDecimal("0.00"));
        account.setCashCreditLimit(new BigDecimal("123.45"));
        String after = written(account);
        assertEquals("00000001234E", after.substring(12, 24), "the balance, not set");
        assertEquals("00000000000{", after.substring(24, 36));
        assertEquals("00000001234E", after.substring(36, 48));
        assertEquals("            ", after.substring(78, 90), "the cycle credit, not set");
        assertEquals("ABCDEFGH*JKL", after.substring(90, 102), "the cycle debit, not set");

        account.setCurrentBalance(new BigDecimal("123.45"));
        account.setCurrentCycleCredit(new BigDecimal("0.00"));
        account.setCurrentCycleDebit(new BigDecimal("-5.00"));
        after = written(account);
        assertEquals("00000001234E", after.substring(12, 24));
        assertEquals("00000000000{", after.substring(78, 90));
        assertEquals("00000000050}", after.substring(90, 102));
        assertEquals(stored.substring(0, 12), after.substring(0, 12));
        assertEquals(stored.substring(48, 78), after.substring(48, 78));
        assertEquals(stored.substring(102), after.substring(102));
    }

    /** A record shorter than its length is read as padded with spaces, and an amount in the padding is written back as spaces. */
    @Test
    void anAccountShorterThanItsLengthKeepsTheSpacesItWasReadWith() {
        AccountRecord account = AccountRecord.decode("00000000001Y00000001234E".getBytes(StandardCharsets.ISO_8859_1));
        assertFalse(account.amountsAreNumbers());
        assertEquals("00000000001Y00000001234E" + " ".repeat(276), written(account));
    }

    /** The reader hands out the characters of the field it read last, as stored. */
    @Test
    void theFieldReadLastIsOfferedAsStored() {
        RecordCodec.Reader in = RecordCodec.reader("AB0000}  *".getBytes(StandardCharsets.ISO_8859_1), 10);
        assertEquals("AB", in.text(2));
        assertEquals("AB", in.stored(2));
        assertEquals(new BigDecimal("0.00"), in.signed(5, 2));
        assertEquals("0000}", in.stored(5));
        in.signed(3, 2);
        assertEquals("  *", in.stored(3));
    }

    /**
     * A record that is read and written back is unchanged byte for byte, also where a numeric
     * field holds blanks and the unused bytes at the end hold something.
     */
    @Test
    void recordsRoundTripByteForByte() {
        byte[] card = ("4859452612877065" + "00000000005" + "  0" + RecordCodec.text("Aniya Von", 50) + "2025-03-09" + "Y"
                + "leftover bytes \u0001ÿ").getBytes(StandardCharsets.ISO_8859_1);
        byte[] full = RecordCodec.writer(150).text(new String(card, StandardCharsets.ISO_8859_1), 150).bytes();
        assertArrayEquals(full, CardRecord.decode(full).encode());
        CardRecord read = CardRecord.decode(full);
        assertEquals("  0", read.getCvvCode());
        assertEquals("00000000005", read.getAccountId());
        assertEquals("Y", read.getActiveStatus());
    }
}
