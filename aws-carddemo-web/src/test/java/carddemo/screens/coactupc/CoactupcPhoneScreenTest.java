package carddemo.screens.coactupc;

import carddemo.harness.HarnessConfig;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import org.junit.jupiter.api.TestTemplate;

/**
 * The two phone numbers, each typed as an area code, a prefix and a line number (COACTUPC
 * 1260-EDIT-US-PHONE-NUM with the area codes of copybook CSLKPCDY). A phone number may be left
 * out as a whole; once a part is filled, the area code must be a code of the table and the
 * other two parts digits that are not all zero. Every rule is checked for both numbers.
 */
@ScreenTest(config = HarnessConfig.class)
class CoactupcPhoneScreenTest extends CoactupcConversation {

    /** One phone number of the screen: the name its messages begin with and its three fields. */
    record Phone(String name, String area, String prefix, String line) {}

    static final List<Phone> PHONES = List.of(
            new Phone("Phone Number 1", "ACSPH1A", "ACSPH1B", "ACSPH1C"),
            new Phone("Phone Number 2", "ACSPH2A", "ACSPH2B", "ACSPH2C"));

    /**
     * A phone number with all three parts emptied is accepted: it is optional. Each number on its
     * own and both at once.
     */
    @TestTemplate
    void aPhoneNumberMayBeLeftOutAsAWhole(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSPH1A", "", "ACSPH1B", "", "ACSPH1C", "");
        accepted(screen, "ACSPH2A", "", "ACSPH2B", "", "ACSPH2C", "");
        accepted(screen, "ACSPH1A", "", "ACSPH1B", "", "ACSPH1C", "", "ACSPH2A", "", "ACSPH2B", "", "ACSPH2C", "");
    }

    /**
     * An area code left empty beside a prefix or a line number is refused with '<phone>: Area code
     * must be supplied.' and shows '*'; with the prefix emptied too, both show '*' and the message
     * is the area code's.
     *
     * <p>Left empty: overtyped with spaces, and with '*' typed with two blanks behind it, to the
     * end of the field, which is received as typed. Typed alone into the emptied field the '*'
     * arrives as '00*', which is no area code
     * (CoactupcWebTest#shortDatesAndPhonePartsArriveRightJustifiedAndZeroFilled).
     */
    @TestTemplate
    void anAreaCodeLeftEmptyBesideTheOtherPartsIsRefused(ScreenTestContext screen) {
        openAccount1(screen);
        for (Phone phone : PHONES) {
            refused(screen, phone.name() + ": Area code must be supplied.", phone.area(), "");
            refused(screen, phone.name() + ": Area code must be supplied.", phone.area(), "*");
            refused(screen, phone.name() + ": Area code must be supplied.", phone.area(), "", phone.prefix(), "");
        }
    }

    /**
     * An area code with a character that is no digit is refused with '<phone>: Area code must be A
     * 3 digit number.' and shown as typed; three zeros with '<phone>: Area code cannot be zero'.
     */
    @TestTemplate
    void anAreaCodeMustBeDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);
        for (Phone phone : PHONES) {
            refused(screen, phone.name() + ": Area code must be A 3 digit number.", phone.area(), "9A8");
            refused(screen, phone.name() + ": Area code must be A 3 digit number.", phone.area(), "9 8");
            refused(screen, phone.name() + ": Area code cannot be zero", phone.area(), "000");
        }
    }

    /**
     * An area code of three digits that is no code of the table is refused with '<phone>: Not
     * valid North America general purpose area code': 373, 800, 888, 555, 911, 123 and 012. Codes
     * of the table are accepted: 201, 212, 646 and 989.
     */
    @TestTemplate
    void anAreaCodeMustBeACodeOfTheTable(ScreenTestContext screen) {
        openAccount1(screen);
        for (Phone phone : PHONES) {
            for (String code : List.of("373", "800", "888", "555", "911", "123", "012")) {
                refused(screen, phone.name() + ": Not valid North America general purpose area code", phone.area(),
                        code);
            }
        }
        accepted(screen, "ACSPH1A", "201", "ACSPH2A", "989");
        accepted(screen, "ACSPH1A", "646", "ACSPH2A", "212");
    }

    /**
     * A prefix: emptied beside a filled area code '<phone>: Prefix code must be supplied.' with
     * '*'; with a letter '<phone>: Prefix code must be A 3 digit number.'; three zeros '<phone>:
     * Prefix code cannot be zero'.
     */
    @TestTemplate
    void aPrefixMustBeSuppliedDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);
        for (Phone phone : PHONES) {
            refused(screen, phone.name() + ": Prefix code must be supplied.", phone.prefix(), "");
            refused(screen, phone.name() + ": Prefix code must be A 3 digit number.", phone.prefix(), "11A");
            refused(screen, phone.name() + ": Prefix code cannot be zero", phone.prefix(), "000");
        }
    }

    /**
     * A line number: emptied beside a filled area code '<phone>: Line number code must be
     * supplied.' with '*'; with a letter '<phone>: Line number code must be A 4 digit number.';
     * four zeros '<phone>: Line number code cannot be zero'.
     */
    @TestTemplate
    void aLineNumberMustBeSuppliedDigitsAndNotZero(ScreenTestContext screen) {
        openAccount1(screen);
        for (Phone phone : PHONES) {
            refused(screen, phone.name() + ": Line number code must be supplied.", phone.line(), "");
            refused(screen, phone.name() + ": Line number code must be A 4 digit number.", phone.line(), "83A0");
            refused(screen, phone.name() + ": Line number code cannot be zero", phone.line(), "0000");
        }
    }

    /**
     * A prefix and a line number need only be digits that are not all zero: 005 and 0077 behind
     * the area code 212 are accepted for both numbers, and so are 999 and 9999.
     */
    @TestTemplate
    void aPrefixAndALineNumberOfAnyDigitsButZerosAreAccepted(ScreenTestContext screen) {
        openAccount1(screen);

        accepted(screen, "ACSPH1A", "212", "ACSPH1B", "005", "ACSPH1C", "0077");
        accepted(screen, "ACSPH2A", "212", "ACSPH2B", "005", "ACSPH2C", "0077");
        accepted(screen, "ACSPH1B", "999", "ACSPH1C", "9999", "ACSPH2B", "001", "ACSPH2C", "0001");
    }

    /**
     * The three parts of a phone number are each edited whatever the others hold, and the first
     * phone comes before the second: with a letter in the first area code, zeros in its prefix,
     * its line number emptied, the second area code emptied, a letter in its prefix and zeros in
     * its line number, the message is the first area code's, every part is shown as received and
     * the two emptied parts show '*'. With the first phone put right the message is the second
     * area code's.
     */
    @TestTemplate
    void everyPartOfBothPhoneNumbersIsEditedInOneAnswer(ScreenTestContext screen) {
        openAccount1(screen);
        blankOut(screen, "ACSPH1C", "ACSPH2A");
        enter(screen, "ACSPH1A", "9A8", "ACSPH1B", "000", "ACSPH2B", "11A", "ACSPH2C", "0000");
        Shown now = ACCOUNT_1_SHOWN.with("ACSPH1A", "9A8", "ACSPH1B", "000", "ACSPH1C", "*", "ACSPH2A", "*",
                "ACSPH2B", "11A", "ACSPH2C", "0000");
        assertPage(screen, Page.REFUSED, now, "Phone Number 1: Area code must be A 3 digit number.");

        enter(screen, "ACSPH1A", "908", "ACSPH1B", "119", "ACSPH1C", "8310");
        assertPage(screen, Page.REFUSED, now.with("ACSPH1A", "908", "ACSPH1B", "119", "ACSPH1C", "8310"),
                "Phone Number 2: Area code must be supplied.");
    }
}
