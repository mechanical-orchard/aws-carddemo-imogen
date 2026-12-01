package carddemo.web.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import carddemo.web.demo.DemoForm;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The check of a form and of a page against the BMS map finds what is wrong, and nothing when nothing is. */
class MapConformanceTest {

    /** A form that declares every field as the map defines it has no problems. */
    @Test
    void aFormThatFollowsItsMap() {
        MapConformance.assertForm("COCRDUPC", new DemoForm().fields());
        MapConformance.assertForm("COSGN00C", List.of(Field.output("APPLID", 8), Field.output("SYSID", 8),
                Field.input("USERID", 8).initialCursor(), Field.input("PASSWD", 8).dark().initial("________")));
        MapConformance.assertForm("CORPT00C", List.of(Field.input("MONTHLY", 1).initialCursor(), Field.input("YEARLY", 1),
                Field.input("CUSTOM", 1), Field.input("SDTMM", 2).numeric(), Field.input("SDTDD", 2).numeric(),
                Field.input("SDTYYYY", 4).numeric(), Field.input("EDTMM", 2).numeric(),
                Field.input("EDTDD", 2).numeric(), Field.input("EDTYYYY", 4).numeric(), Field.input("CONFIRM", 1)));
    }

    /**
     * A numeric field of the map that names no JUSTIFY is declared numeric and nothing else: a
     * declaration as right-justified, or none, is named, and so is a numeric declaration of a
     * field the map justifies or does not make numeric.
     */
    @Test
    void aNumericFieldWithoutJustifyIsDeclaredNumeric() {
        assertEquals(List.of(
                "CUSTOM: numeric without JUSTIFY is false in the map, true in the form",
                "SDTMM: right-justified is false in the map, true in the form",
                "SDTMM: numeric without JUSTIFY is true in the map, false in the form",
                "SDTDD: numeric without JUSTIFY is true in the map, false in the form",
                "SDTYYYY: right-justified is false in the map, true in the form"),
                MapConformance.formProblems("CORPT00C", List.of(Field.input("MONTHLY", 1).initialCursor(),
                        Field.input("YEARLY", 1), Field.input("CUSTOM", 1).numeric(), Field.input("SDTMM", 2).rightJustified(),
                        Field.input("SDTDD", 2), Field.input("SDTYYYY", 4).numeric().rightJustified(),
                        Field.input("EDTMM", 2).numeric(), Field.input("EDTDD", 2).numeric(),
                        Field.input("EDTYYYY", 4).numeric(), Field.input("CONFIRM", 1))));
        List<Field> menu = new ArrayList<>();
        for (int line = 1; line <= 12; line++) {
            menu.add(Field.output(String.format("OPTN%03d", line), 40));
        }
        menu.add(Field.input("OPTION", 2).rightJustified().initialCursor().numeric());
        assertEquals(List.of("OPTION: numeric without JUSTIFY is false in the map, true in the form"),
                MapConformance.formProblems("COMEN01C", menu));
    }

    /** Every way a declaration can differ from the map is named. */
    @Test
    void differencesFromTheMapAreNamed() {
        List<Field> form = new ArrayList<>(List.of(
                Field.input("ACCTSID", 11).initialCursor(),
                Field.input("CARDSID", 15),
                Field.input("CRDNAME", 50).dark(),
                Field.input("CRDSTCD", 1).initialCursor(),
                Field.input("EXPMON", 2),
                Field.input("EXPYEAR", 4).rightJustified(),
                Field.output("INFOMSG", 40),
                Field.output("FKEYS", 21),
                Field.output("FKEYSC", 18).initial("F5=Save F12=Cancel").dark(),
                Field.output("ERRMSG", 80),
                Field.output("EXTRA", 1)));
        assertEquals(List.of(
                "ACCTSID: protected is true in the map, false in the form",
                "CARDSID: length is 16 in the map, 15 in the form",
                "CRDNAME: dark is false in the map, true in the form",
                "CRDSTCD: initial cursor is false in the map, true in the form",
                "EXPMON: right-justified is true in the map, false in the form",
                "EXPDAY of the map is not declared",
                "ERRMSG belongs to the shared layout and is not declared in a form",
                "FKEYS: initial content is ENTER=Process F3=Exit in the map,  in the form",
                "EXTRA is declared but is not a field of the map"),
                MapConformance.formProblems("COCRDUPC", form));
        assertThrows(IllegalArgumentException.class, () -> MapConformance.formProblems("COPAUS0C", List.of()));
    }

    /** A page is checked for every field once and every literal of the map. */
    @Test
    void whatAPageLacksIsNamed() {
        String html = "<html><head><title>Update Credit Card Details</title></head><body>"
                + "<span data-field=\"TRNNAME\">CCUP</span><span data-field=\"TRNNAME\">CCUP</span>"
                + "<span data-field=\"NOSUCH\"></span><p>Tran: Date: Prog: Time: Account   Number : Card Number :"
                + " Name on card : Card Active Y/N : / </p></body></html>";
        List<String> problems = MapConformance.pageProblems("COCRDUPC", html);
        assertEquals(List.of(
                "field TRNNAME is on the page 2 times",
                "field TITLE01 is not on the page", "field CURDATE is not on the page", "field PGMNAME is not on the page",
                "field TITLE02 is not on the page", "field CURTIME is not on the page", "field ACCTSID is not on the page",
                "field CARDSID is not on the page", "field CRDNAME is not on the page", "field CRDSTCD is not on the page",
                "field EXPMON is not on the page", "field EXPYEAR is not on the page", "field EXPDAY is not on the page",
                "field INFOMSG is not on the page", "field ERRMSG is not on the page", "field FKEYS is not on the page",
                "field FKEYSC is not on the page",
                "field NOSUCH on the page is not a field of the map",
                "literal 'Update Credit Card Details' of the map is not on the page",
                "literal 'Expiry Date       : ' of the map is not on the page"), problems);
    }
}
