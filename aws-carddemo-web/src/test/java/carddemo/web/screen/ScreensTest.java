package carddemo.web.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.web.access.SignedOnUser;
import carddemo.web.access.UserType;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Routes;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pages and fields: the header every page gets, the state of its fields, and each field read as
 * the original program receives it from the terminal, whatever a browser sends.
 */
class ScreensTest {

    /** What a demonstration conversation remembers. */
    record Remembered(String cardNumber, int step) {}

    /** A form with fields of every kind, as a screen declares them. */
    static final class Form {
        final Field account = Field.output("ACCTSID", 11).initialCursor();
        final Field card = Field.input("CARDSID", 16);
        final Field name = Field.input("CRDNAME", 50);
        final Field month = Field.input("EXPMON", 2).rightJustified();
        final Field year = Field.input("EXPYEAR", 4).rightJustified();
        final Field password = Field.input("PASSWD", 8).dark();
        final Field legend = Field.output("FKEYSC", 18).initial("F5=Save F12=Cancel").dark();
        final Field keys = Field.output("FKEYS", 27).initial("ENTER=Search Cards  F3=Exit");

        List<Field> fields() {
            return List.of(account, card, name, month, year, password, legend, keys);
        }
    }

    private Screens screens;

    @BeforeEach
    void create() {
        screens = screensAt(Clock.fixed(Instant.parse("2024-01-15T08:30:00Z"), ZoneOffset.UTC));
    }

    private static Screens screensAt(Clock clock) {
        JsonMapper json = JsonMapper.builder().build();
        Routes routes = new Routes(json);
        PageSeal seal = new PageSeal();
        return new Screens(routes, clock, seal, json, new Navigation(routes, seal, json));
    }

    /** A clock that stands where the test last moved it. */
    private static final class MovedClock extends Clock {
        private Instant now;

        void moveTo(String moment) {
            now = Instant.parse(moment);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static MockHttpServletRequest post(String... namesAndValues) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/any");
        for (int i = 0; i < namesAndValues.length; i += 2) {
            request.addParameter(namesAndValues[i], namesAndValues[i + 1]);
        }
        return request;
    }

    /** The state of a first page of the screen, as a browser would send it back. */
    private String firstPageState(String program) {
        return screens.page(program, new MockHttpServletRequest("GET", "/any"), new Form().fields()).getState();
    }

    /** A form that received a POST of a first page with these values typed in. */
    private Form received(String... namesAndValues) {
        Form form = new Form();
        MockHttpServletRequest request = post(namesAndValues);
        request.addParameter("state", firstPageState("COCRDUPC"));
        assertTrue(screens.page("COCRDUPC", request, form.fields()).isReceived());
        return form;
    }

    /** The header shows the two titles, the transaction, the program and the clock's date and time. */
    @Test
    void aPageHasTheHeaderOfEveryScreen() {
        ScreenPage page = screens.page("COUSR01C", new MockHttpServletRequest("GET", "/admin/users/add"), List.of());
        assertEquals("AWS Mainframe Modernization", page.getTitleLine1());
        assertEquals("CardDemo", page.getTitleLine2());
        assertEquals("CU01", page.getTransaction());
        assertEquals("COUSR01C", page.getProgram());
        assertEquals("01/15/24", page.getDate());
        assertEquals("08:30:00", page.getTime());
        assertEquals("/admin/users/add", page.getUrl());
        assertEquals(List.of("Tran:", "Date:", "Prog:", "Time:"), page.getCaptions());
        assertEquals("ENTER=Add User  F3=Back  F4=Clear  F12=Exit", page.getLegend());
        assertEquals(List.of(FunctionKey.ENTER, FunctionKey.F3, FunctionKey.F4),
                page.getKeys().stream().map(k -> k.key()).toList());
        assertEquals(22, page.getOtherKeys().size());
        assertEquals(FunctionKey.F1, page.getOtherKeys().get(0));
        assertEquals(FunctionKey.F24, page.getOtherKeys().get(21));
        assertFalse(page.getOtherKeys().contains(FunctionKey.F3));
        assertNull(page.getMessage());
        assertFalse(page.isReceived());
    }

    /**
     * The header shows the moment the page is sent, not the moment its request arrived: a
     * request that arrives in the last second of 2024 and whose screen is done two seconds
     * into 2025 is answered under 01/01/25 and 00:00:02, as a program that takes the current
     * date in the paragraph its send performs, behind its file reads and writes.
     */
    @Test
    void theHeaderShowsTheMomentThePageIsSentNotTheMomentItsRequestArrived() {
        MovedClock clock = new MovedClock();
        Screens moving = screensAt(clock);
        clock.moveTo("2024-12-31T23:59:57Z");
        String shown = moving.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), new Form().fields()).getState();

        clock.moveTo("2024-12-31T23:59:59Z");
        Form form = new Form();
        ScreenPage page = moving.page("COCRDUPC", post("CARDSID", "4000000000000001", "state", shown), form.fields());
        assertTrue(page.isReceived());
        assertEquals("4000000000000001", form.card.typed());

        clock.moveTo("2025-01-01T00:00:02Z");
        assertEquals("01/01/25", page.getDate());
        assertEquals("00:00:02", page.getTime());
    }

    /**
     * Date and time of one page are one reading of the clock, whichever is asked for first and
     * however often: a page whose date was taken in the last second of the year keeps that
     * second for its time, and a page whose time was taken then keeps that day for its date.
     */
    @Test
    void theDateAndTheTimeOfAHeaderAreOneMoment() {
        MovedClock clock = new MovedClock();
        Screens moving = screensAt(clock);
        clock.moveTo("2024-12-31T23:59:59Z");
        ScreenPage dateFirst = moving.page("COUSR01C", new MockHttpServletRequest("GET", "/admin/users/add"), List.of());
        ScreenPage timeFirst = moving.page("COUSR01C", new MockHttpServletRequest("GET", "/admin/users/add"), List.of());
        assertEquals("12/31/24", dateFirst.getDate());
        assertEquals("23:59:59", timeFirst.getTime());

        clock.moveTo("2025-01-01T00:00:00Z");
        assertEquals("23:59:59", dateFirst.getTime());
        assertEquals("12/31/24", dateFirst.getDate());
        assertEquals("12/31/24", timeFirst.getDate());
        assertEquals("23:59:59", timeFirst.getTime());

        ScreenPage next = moving.page("COUSR01C", new MockHttpServletRequest("GET", "/admin/users/add"), List.of());
        assertEquals("01/01/25", next.getDate());
        assertEquals("00:00:00", next.getTime());
    }

    /** Fields start as their declaration says: protection, hidden content, initial value. */
    @Test
    void fieldsStartAsDeclared() {
        Form form = new Form();
        screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), form.fields());
        assertTrue(form.account.isProtected());
        assertFalse(form.card.isProtected());
        assertTrue(form.password.isHidden());
        assertFalse(form.month.isHidden());
        assertEquals("ENTER=Search Cards  F3=Exit", form.keys.getValue());
        assertEquals(16, form.card.getLength());
        assertEquals("f-CARDSID", form.card.getId());
        assertEquals("CARDSID", form.card.getName());
        assertEquals("", form.card.getValue());
    }

    /** The mark a page puts in a hidden field of eight characters that holds something. */
    private static final String MARK = "_________";

    /**
     * A hidden field never gives its content to the page, whatever the program put in it. One
     * that can be typed into gets the same mark for any content, and nothing when it holds
     * nothing; one that cannot be typed into gets nothing at all.
     */
    @Test
    void hiddenContentIsNeverRendered() {
        Form form = new Form();
        assertEquals("", form.password.getValue(), "a hidden input that holds nothing");
        form.password.show("SECRET01");
        assertEquals(MARK, form.password.getValue());
        assertEquals(MARK, form.password.show("AB").getValue(), "the mark says nothing about the length");
        assertEquals(MARK, form.password.show("________").getValue());
        assertEquals(MARK, form.password.show("        ").getValue(), "spaces are content the field holds");
        assertEquals(MARK, form.password.show("").getValue(), "and so is no text, which blanks the field");
        assertEquals("", form.password.show("\u0000".repeat(8)).getValue(), "LOW-VALUES put nothing in the field");
        assertEquals("", form.password.show(null).getValue());
        assertEquals("", form.password.show("SECRET01").protect().getValue(), "a protected field sends nothing back");
        form.password.unprotect().hidden(false);
        assertEquals("SECRET01", form.password.getValue());
        assertEquals("", form.legend.getValue());
        form.legend.hidden(false);
        assertEquals("F5=Save F12=Cancel", form.legend.getValue());
        form.name.show("Visible").hidden(true);
        assertEquals("_".repeat(51), form.name.getValue(), "one character more than the field takes");
        Field underscores = Field.input("PASSWD", 8).dark().initial("________");
        assertEquals(MARK, underscores.getValue(), "the map's initial content is content the field holds");
        assertEquals(MARK, underscores.show("\u0000".repeat(8)).getValue());
    }

    /** A page of COCRDUPC with the hidden field holding what the program showed in it, and its state. */
    private String stateOfAPageHolding(String shown) {
        Form form = new Form();
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), form.fields());
        form.password.show(shown);
        return page.getState();
    }

    /** What the hidden field receives when a page with this state comes back with these values. */
    private String passwordReceived(String state, String... namesAndValues) {
        Form form = new Form();
        MockHttpServletRequest request = post(namesAndValues);
        request.addParameter("state", state);
        assertTrue(screens.page("COCRDUPC", request, form.fields()).isReceived());
        return form.password.typed();
    }

    /**
     * A hidden field that can be typed into is read as the terminal field nobody sees: sent
     * back with the page's mark, or not at all, it was not touched and delivers what it held;
     * sent back empty it was erased; anything else was typed, eight underscores too.
     */
    @Test
    void anUntouchedHiddenFieldDeliversWhatItHeld() {
        String state = stateOfAPageHolding("SECRET01");
        assertFalse(state.contains("SECRET01"), "what the field holds is not readable in the page");
        assertEquals("SECRET01", passwordReceived(state, "PASSWD", MARK));
        assertEquals("SECRET01", passwordReceived(state, "CARDSID", "1"), "a field the request does not name");
        assertEquals("SECRET01", passwordReceived(state), "a request that names no field");
        assertEquals("\u0000".repeat(8), passwordReceived(state, "PASSWD", ""), "erased");
        assertEquals("________", passwordReceived(state, "PASSWD", "________"), "eight underscores are typed");
        assertEquals("XY      ", passwordReceived(state, "PASSWD", "XY"));
        assertEquals("        ", passwordReceived(state, "PASSWD", "   "));
        assertEquals("________", passwordReceived(state, "PASSWD", "__________"), "ten underscores are typed and cut");
        assertEquals("SECRET01", passwordReceived(state, "PASSWD", MARK), "a page may be sent more than once");

        assertEquals("AB      ", passwordReceived(stateOfAPageHolding("AB"), "PASSWD", MARK), "held at the field's length");
        assertEquals("        ", passwordReceived(stateOfAPageHolding("        "), "PASSWD", MARK), "spaces stay spaces");
        assertEquals("        ", passwordReceived(stateOfAPageHolding(""), "PASSWD", MARK));
        assertEquals("SECRET01", passwordReceived(stateOfAPageHolding("SECRET0123"), "PASSWD", MARK), "held cut to the field");
        assertEquals("a\u0007\u00e9     ", passwordReceived(stateOfAPageHolding("a\u0007\u00e9"), "PASSWD", MARK), "any content");

        String nothing = stateOfAPageHolding(null);
        assertEquals("\u0000".repeat(8), passwordReceived(nothing), "a field that held nothing delivers nothing");
        assertEquals("\u0000".repeat(8), passwordReceived(nothing, "PASSWD", ""));
        assertEquals("\u0000".repeat(8), passwordReceived(nothing, "PASSWD", MARK), "the mark always says: not touched");
        assertEquals("NEWPASS ", passwordReceived(nothing, "PASSWD", "NEWPASS"));
    }

    /** Without a value from the program the hidden field holds the map's initial content, and LOW-VALUES leave it there. */
    @Test
    void anUntouchedHiddenFieldDeliversTheInitialContentOfTheMap() {
        for (String shown : new String[] {null, "\u0000".repeat(8)}) {
            Field password = Field.input("PASSWD", 8).dark().initial("________");
            ScreenPage page = screens.page("COSGN00C", new MockHttpServletRequest("GET", "/any"), List.of(password));
            password.show(shown);
            String state = page.getState();
            for (String[] sent : new String[][] {{"PASSWD", MARK}, {}}) {
                Field back = Field.input("PASSWD", 8).dark().initial("________");
                MockHttpServletRequest request = post(sent);
                request.addParameter("state", state);
                screens.page("COSGN00C", request, List.of(back));
                assertEquals("________", back.typed());
            }
            Field erased = Field.input("PASSWD", 8).dark().initial("________");
            screens.page("COSGN00C", post("state", state, "PASSWD", ""), List.of(erased));
            assertEquals("\u0000".repeat(8), erased.typed());
        }
    }

    /**
     * What a hidden field held belongs to the page that was made with it: two pages of one
     * screen deliver each their own, a field the page protected or showed openly delivers
     * nothing it was not sent, and without the page's state nothing is delivered at all.
     */
    @Test
    void whatAHiddenFieldHeldComesBackWithItsPageOnly() {
        String first = stateOfAPageHolding("FIRST001");
        String second = stateOfAPageHolding("SECOND02");
        assertEquals("FIRST001", passwordReceived(first, "PASSWD", MARK));
        assertEquals("SECOND02", passwordReceived(second, "PASSWD", MARK));
        assertEquals("FIRST001", passwordReceived(first));

        Form shownProtected = new Form();
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), shownProtected.fields());
        shownProtected.password.show("SECRET01").protect();
        String protectedState = page.getState();
        assertEquals("\u0000".repeat(8), passwordReceived(protectedState, "PASSWD", MARK));
        assertEquals("\u0000".repeat(8), passwordReceived(protectedState, "PASSWD", "TYPED"));
        assertEquals("\u0000".repeat(8), passwordReceived(protectedState));

        Form shownOpenly = new Form();
        page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), shownOpenly.fields());
        shownOpenly.password.show("VISIBLE1").hidden(false);
        String openState = page.getState();
        assertEquals("VISIBLE1", passwordReceived(openState, "PASSWD", "VISIBLE1"), "sent back as the page showed it");
        assertEquals("\u0000".repeat(8), passwordReceived(openState), "a visible field the request does not name");
        assertEquals("________", passwordReceived(openState, "PASSWD", MARK), "nine underscores typed into a visible field");

        for (String state : new String[] {null, "", first.substring(0, first.length() - 2)}) {
            Form form = new Form();
            MockHttpServletRequest request = post("PASSWD", MARK);
            if (state != null) {
                request.addParameter("state", state);
            }
            assertFalse(screens.page("COCRDUPC", request, form.fields()).isReceived());
            assertEquals("\u0000".repeat(8), form.password.typed());
        }
        MockHttpServletRequest opened = new MockHttpServletRequest("GET", "/any");
        opened.addParameter("state", first);
        Form form = new Form();
        screens.page("COCRDUPC", opened, form.fields());
        assertEquals("\u0000".repeat(8), form.password.typed(), "only a POST brings a page back");
    }

    /** A value is shown at most at the field's length, without trailing blanks, unprintable characters as blanks. */
    @Test
    void valuesAreShownAsATerminalShowsThem() {
        Field name = Field.input("FNAME", 20);
        assertEquals("  Ann", name.show("  Ann  ").getValue());
        assertEquals("A B C", name.show("A\u0000B\u0007C" + "\u0000".repeat(15)).getValue());
        assertEquals("ABCDEFGHIJKLMNOPQRST", name.show("ABCDEFGHIJKLMNOPQRSTUVWXYZ").getValue());
        assertEquals("", name.show(null).getValue());
    }

    /** LOW-VALUES moved to a field leaves its initial content on the page; spaces or no text blank it. */
    @Test
    void lowValuesLeaveTheInitialContent() {
        Field keys = new Form().keys;
        assertEquals("ENTER=Search Cards  F3=Exit", keys.show("\u0000".repeat(27)).getValue());
        assertEquals("F3=Exit", keys.show("F3=Exit").getValue());
        assertEquals("ENTER=Search Cards  F3=Exit", keys.show(null).getValue());
        assertEquals("", keys.show(" ".repeat(27)).getValue());
        assertEquals("", keys.show("F3=Exit").show("").getValue());
    }

    /** The cursor is on the field the program names, else on the initial-cursor field, else on the first input. */
    @Test
    void exactlyOneFieldHasTheCursor() {
        Field first = Field.input("FNAME", 20);
        Field byMap = Field.input("LNAME", 20).initialCursor();
        Field third = Field.input("USERID", 8);
        Field shown = Field.output("INFO", 10);
        ScreenPage page = screens.page("COUSR01C", new MockHttpServletRequest("GET", "/any"), List.of(first, byMap, third, shown));
        assertTrue(byMap.isFocus(), "the map places the cursor");
        assertFalse(first.isFocus());
        page.cursor(third);
        assertTrue(third.isFocus());
        assertFalse(byMap.isFocus());
        third.protect();
        assertTrue(byMap.isFocus(), "a protected field cannot hold the cursor");
        byMap.protect();
        assertTrue(first.isFocus(), "the first field that can be typed into");
        page.cursor(shown);
        assertTrue(first.isFocus(), "a display-only field cannot hold the cursor");
        first.protect();
        for (Field f : List.of(first, byMap, third, shown)) {
            assertFalse(f.isFocus());
        }
        shown.unprotect();
        assertTrue(shown.isFocus(), "a field the program opened can");
        assertFalse(Field.input("ALONE", 1).isFocus(), "a field of no page");
    }

    /** Protection, error marks and the message are what the program sets for this page. */
    @Test
    void theProgramSetsFieldStatesAndTheMessage() {
        Form form = new Form();
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), form.fields());
        form.account.unprotect();
        form.name.protect();
        form.month.inError();
        page.message(Message.error("Card expiry month must be between 1 and 12"));
        assertFalse(form.account.isProtected());
        assertTrue(form.name.isProtected());
        assertTrue(form.month.isError());
        assertFalse(form.year.isError());
        assertEquals("Card expiry month must be between 1 and 12", page.getMessage().text());
        assertEquals("error", page.getMessage().kind().attribute());
        assertEquals("success", Message.success("x").kind().attribute());
        assertEquals("info", Message.info("x").kind().attribute());
        assertNull(page.message(Message.info("   ")).getMessage(), "a blank message line shows no message");
    }

    /**
     * A message line without a text has no kind, whether no message was set or a blank error or
     * information; a success without a text keeps its kind, for the save a program confirms in
     * another field of its map.
     */
    @Test
    void onlyASuccessIsAMessageWithoutAText() {
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), new Form().fields());
        assertNull(page.getMessage());
        assertNull(page.message(Message.error("")).getMessage());
        assertNull(page.message(Message.error("  ")).getMessage());
        assertNull(page.message(Message.info("")).getMessage());
        assertEquals("success", page.message(Message.success("")).getMessage().kind().attribute());
        assertEquals("", page.getMessage().text());
        assertEquals("success", page.message(Message.success("Changes committed to database")).getMessage().kind().attribute());
        assertNull(page.message(null).getMessage());
    }

    /** A form that names a field twice, or a program without a route, is a mistake reported at once. */
    @Test
    void mistakesInAFormAreRefused() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/any");
        assertThrows(IllegalArgumentException.class, () -> screens.page("COSGN00C", request,
                List.of(Field.input("USERID", 8), Field.output("USERID", 8))));
        assertThrows(IllegalArgumentException.class, () -> screens.page("COPAUS0C", request, List.of()));
    }

    /** Nothing typed arrives as LOW-VALUES; a blank typed arrives as spaces. */
    @Test
    void untouchedBlankAndTypedAreToldApart() {
        Form form = received("CARDSID", "", "PASSWD", " ");
        assertEquals("\u0000".repeat(16), form.card.typed());
        assertEquals("        ", form.password.typed());
        assertEquals("\u0000".repeat(50), form.name.typed(), "a field the request does not name");
        assertTrue(Field.isBlank(form.card.typed()));
        assertTrue(Field.isBlank(form.password.typed()));
    }

    /** A field without JUSTIFY is padded on the right with spaces and nothing else is done to it. */
    @Test
    void aFieldWithoutJustifyIsPaddedOnTheRight() {
        Form form = received("CARDSID", "1", "CRDNAME", " ann Lee ", "PASSWD", "Pass");
        assertEquals("1               ", form.card.typed());
        assertFalse(Field.isNumeric(form.card.typed()));
        assertEquals(" ann Lee " + " ".repeat(41), form.name.typed());
        assertEquals("Pass    ", form.password.typed());
    }

    /** JUSTIFY=(RIGHT) moves short input to the right and fills with zeros: 9 arrives as 09. */
    @Test
    void aRightJustifiedFieldIsZeroFilled() {
        Form form = received("EXPMON", "9", "EXPYEAR", "25");
        assertEquals("09", form.month.typed());
        assertTrue(Field.isNumeric(form.month.typed()));
        assertEquals("0025", form.year.typed());
        assertEquals("11", received("EXPMON", "11").month.typed());
        assertEquals("0x", received("EXPMON", "x").month.typed());
        assertEquals("0 ", received("EXPMON", " ").month.typed());
        assertEquals("\u0000\u0000", received("EXPMON", "").month.typed());
    }

    /** The state of a page of COCRDUPC whose expiry month and year hold what the program showed in them. */
    private String stateOfAPageShowing(String month, String year) {
        Form form = new Form();
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), form.fields());
        form.month.show(month);
        form.year.show(year);
        return page.getState();
    }

    /** The form that receives a page with this state sent back with these values. */
    private Form sentBack(String state, String... namesAndValues) {
        Form form = new Form();
        MockHttpServletRequest request = post(namesAndValues);
        request.addParameter("state", state);
        assertTrue(screens.page("COCRDUPC", request, form.fields()).isReceived());
        return form;
    }

    /**
     * A right-justified field sent back exactly as the page showed it was not touched: the
     * terminal sends what the field holds, the blanks behind the content too, and nothing is
     * moved or filled. The asterisk COCRDUPC puts into a month or a year it did not receive
     * (3300-SETUP-SCREEN-ATTRS, MOVE '*' TO EXPMONO and EXPYEARO) comes back as the asterisk
     * and spaces, and a month a record holds as 5 and a space comes back as that. Anything else
     * that comes back was typed and is filled; an emptied field holds nothing, and so does one
     * the request does not name.
     */
    @Test
    void aRightJustifiedFieldSentBackAsShownDeliversWhatItHeld() {
        Form shown = new Form();
        shown.month.show("*");
        shown.year.show("*");
        assertEquals("*", shown.month.getValue(), "the page shows the content without the blanks behind it");
        assertEquals("*", shown.year.getValue());

        String asterisks = stateOfAPageShowing("*", "*");
        Form untouched = sentBack(asterisks, "EXPMON", "*", "EXPYEAR", "*");
        assertEquals("* ", untouched.month.typed());
        assertEquals("*   ", untouched.year.typed());
        assertEquals("* ", sentBack(asterisks, "EXPMON", "*").month.typed(), "a page may be sent more than once");

        Form typed = sentBack(asterisks, "EXPMON", "A", "EXPYEAR", "25");
        assertEquals("0A", typed.month.typed());
        assertEquals("0025", typed.year.typed());
        assertEquals("0 ", sentBack(asterisks, "EXPMON", " ").month.typed(), "a blank typed");
        assertEquals("* ", sentBack(asterisks, "EXPMON", "* ").month.typed(), "typed at the field's length");
        assertEquals("**", sentBack(asterisks, "EXPMON", "**").month.typed());
        assertEquals("00 *", sentBack(asterisks, "EXPYEAR", " *").year.typed());
        Form erased = sentBack(asterisks, "EXPMON", "", "EXPYEAR", "");
        assertEquals("\u0000\u0000", erased.month.typed());
        assertEquals("\u0000".repeat(4), erased.year.typed());
        Form notNamed = sentBack(asterisks, "CARDSID", "1");
        assertEquals("\u0000\u0000", notNamed.month.typed(), "a field the request does not name");
        assertEquals("\u0000".repeat(4), notNamed.year.typed());

        String stored = stateOfAPageShowing("5 ", "12");
        Form asStored = sentBack(stored, "EXPMON", "5", "EXPYEAR", "12");
        assertEquals("5 ", asStored.month.typed());
        assertEquals("12  ", asStored.year.typed(), "content shorter than the field is held with blanks behind it");
        assertEquals("05", sentBack(stored, "EXPMON", "05").month.typed());
        assertEquals("0*", sentBack(stored, "EXPMON", "*").month.typed(), "what another page showed is typed on this one");
    }

    /**
     * Where the text of a right-justified field is all the terminal sends, it is read as
     * before: content that fills the field arrives as it is, and content that ends in a
     * position holding nothing is sent short and filled. A position that holds nothing is not
     * sent, so content with a blank before one arrives filled by one zero only.
     */
    @Test
    void aRightJustifiedFieldThatSendsItsTextIsReadAsTyped() {
        String full = stateOfAPageShowing("05", "2025");
        Form back = sentBack(full, "EXPMON", "05", "EXPYEAR", "2025");
        assertEquals("05", back.month.typed());
        assertEquals("2025", back.year.typed());
        Form over = sentBack(full, "EXPMON", "*", "EXPYEAR", "A");
        assertEquals("0*", over.month.typed());
        assertEquals("000A", over.year.typed());

        String shortOfOne = stateOfAPageShowing("5\u0000", "12 \u0000");
        Form sentShort = sentBack(shortOfOne, "EXPMON", "5", "EXPYEAR", "12");
        assertEquals("05", sentShort.month.typed());
        assertEquals("012 ", sentShort.year.typed());

        String inside = stateOfAPageShowing(" 5", "1\u00002 ");
        Form shownWithABlank = sentBack(inside, "EXPMON", " 5", "EXPYEAR", "1 2");
        assertEquals(" 5", shownWithABlank.month.typed());
        assertEquals("01 2", shownWithABlank.year.typed(), "a position inside that holds nothing is read as the blank shown");
        assertEquals("0012", sentBack(inside, "EXPYEAR", "12").year.typed());

        String blank = stateOfAPageShowing("  ", null);
        Form nothingShown = sentBack(blank, "EXPMON", "", "EXPYEAR", "");
        assertEquals("\u0000\u0000", nothingShown.month.typed(), "a field that shows no text and comes back empty holds nothing");
        assertEquals("\u0000".repeat(4), nothingShown.year.typed());
    }

    /**
     * What an untouched right-justified field delivers belongs to the page that was made with
     * it: a field the page protected or hid delivers nothing of it, Clear brings no field, a
     * field without JUSTIFY is padded as ever, and without the page's state the text is typed.
     */
    @Test
    void whatARightJustifiedFieldHeldComesBackWithItsPageOnly() {
        Form form = new Form();
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), form.fields());
        form.month.show("*").protect();
        form.year.show("*").hidden(true);
        form.card.show("4111 ");
        String state = page.getState();
        assertFalse(state.contains("*"), "what a page carries is not readable in it");
        Form back = sentBack(state, "EXPMON", "*", "EXPYEAR", "*", "CARDSID", "4111");
        assertEquals("\u0000\u0000", back.month.typed(), "protected on the page that was sent");
        assertEquals("000*", back.year.typed(), "an asterisk typed into a hidden field");
        assertEquals("4111            ", back.card.typed());
        assertEquals("*   ", sentBack(state, "EXPYEAR", "_____").year.typed(), "the hidden field with the page's mark");

        String asterisks = stateOfAPageShowing("*", "*");
        Form cleared = sentBack(asterisks, "key", "CLEAR", "EXPMON", "*", "EXPYEAR", "*");
        assertEquals("\u0000\u0000", cleared.month.typed());
        assertEquals("\u0000".repeat(4), cleared.year.typed());

        Form other = new Form();
        MockHttpServletRequest request = post("EXPMON", "*", "state", firstPageState("COCRDSLC"));
        assertFalse(screens.page("COCRDUPC", request, other.fields()).isReceived());
        assertEquals("\u0000\u0000", other.month.typed());
        assertEquals("0*", sentBack(firstPageState("COCRDUPC"), "EXPMON", "*").month.typed(), "a page that showed nothing in the field");
    }

    /**
     * A numeric field without JUSTIFY is read as typed over what the field held: padded on the
     * right with spaces, never moved, whatever the text. Only text that marks positions as
     * holding nothing, with a null character in each, is the field sent short: the marks are
     * left out and what remains arrives moved to the right and filled with zeros, 1 as 01 and 24
     * in a year as 0024, a space as a zero and a space; when nothing remains the field holds
     * nothing. Text that fills the field without its marks is not moved, and longer text is cut.
     */
    @Test
    void aNumericFieldWithoutJustifyIsZeroFilledOnlyWhenSentShort() {
        assertEquals("1 ", numericReceived(2, "1"));
        assertEquals(" 1", numericReceived(2, " 1"));
        assertEquals("  ", numericReceived(2, " "));
        assertEquals("24  ", numericReceived(4, "24"));
        assertEquals("    ", numericReceived(4, "  "));
        assertEquals("x   ", numericReceived(4, "x"));
        assertEquals("12", numericReceived(2, "123"));
        assertEquals("\u0000\u0000", numericReceived(2, ""));

        assertEquals("01", numericReceived(2, "1\u0000"));
        assertEquals("07", numericReceived(2, "\u00007"));
        assertEquals("0024", numericReceived(4, "24\u0000\u0000"));
        assertEquals("0024", numericReceived(4, "\u000024\u0000"));
        assertEquals("0005", numericReceived(4, "5\u0000\u0000\u0000"));
        assertEquals("0999", numericReceived(4, "999\u0000"));
        assertEquals("0 ", numericReceived(2, " \u0000"));
        assertEquals("000 ", numericReceived(4, " \u0000\u0000\u0000"));
        assertEquals("0?", numericReceived(2, "日\u0000"));
        assertEquals("\u0000\u0000", numericReceived(2, "\u0000\u0000"));
        assertEquals("\u0000\u0000\u0000\u0000", numericReceived(4, "\u0000\u0000\u0000\u0000"));
        assertTrue(Field.isBlank(numericReceived(4, "\u0000")));

        assertEquals("12", numericReceived(2, "1\u00002"));
        assertEquals("12", numericReceived(2, "12\u0000\u0000\u0000"));
        assertEquals("12", numericReceived(2, "\u0000123"));
        assertEquals("01", numericReceived(2, "1" + "\u0000".repeat(5000)));

        assertEquals("1\u0000", received("EXPMON", "1\u0000").month.typed(), "JUSTIFY=(RIGHT) reads no mark");
        assertEquals("1\u0000" + " ".repeat(14), received("CARDSID", "1\u0000").card.typed(), "no justification reads no mark");
    }

    /** What a numeric field without JUSTIFY, of this length and blank on the page, receives for this text. */
    private String numericReceived(int length, String typed) {
        String name = length == 2 ? "SDTMM" : "SDTYYYY";
        String state = screens.page("CORPT00C", new MockHttpServletRequest("GET", "/any"),
                List.of(Field.input(name, length).numeric().initial(" ".repeat(length)))).getState();
        Field field = Field.input(name, length).numeric().initial(" ".repeat(length));
        assertTrue(screens.page("CORPT00C", post(name, typed, "state", state), List.of(field)).isReceived());
        return field.typed();
    }

    /** Input longer than the field is cut to the field; characters outside ISO 8859-1 arrive as question marks. */
    @Test
    void hostileInputNeverFails() {
        Form form = received("CARDSID", "9".repeat(5000), "PASSWD", "日本語 Ω € 😀",
                "CRDNAME", "a\u0000b\u0007\r\n", "EXPMON", "-1.5", "NOSUCHFIELD", "x");
        assertEquals("9999999999999999", form.card.typed());
        assertEquals("??? ? ? ", form.password.typed());
        assertEquals("a\u0000b\u0007\r\n" + " ".repeat(44), form.name.typed());
        assertEquals("-1", form.month.typed());
        assertEquals("éüñ     ", received("PASSWD", "éüñ").password.typed());
        Form twice = new Form();
        MockHttpServletRequest request = post("CARDSID", "FIRST", "CARDSID", "SECOND", "state", firstPageState("COCRDUPC"));
        screens.page("COCRDUPC", request, twice.fields());
        assertEquals("FIRST           ", twice.card.typed());
    }

    /** The checks the programs make on character fields, for any content. */
    @Test
    void blankAndNumericChecks() {
        assertTrue(Field.isBlank("   "));
        assertTrue(Field.isBlank("\u0000\u0000"));
        assertTrue(Field.isBlank(""));
        assertFalse(Field.isBlank(" \u0000"));
        assertFalse(Field.isBlank(" a "));
        assertTrue(Field.isNumeric("00042"));
        assertFalse(Field.isNumeric("42 "));
        assertFalse(Field.isNumeric(" 42"));
        assertFalse(Field.isNumeric("-1"));
        assertFalse(Field.isNumeric("1.5"));
        assertFalse(Field.isNumeric("١٢"));
        assertFalse(Field.isNumeric(""));
        assertFalse(Field.isNumeric("\u0000\u0000"));
    }

    /**
     * The key field names the key as the buttons of a page do, and Clear, PA1 and PA2 by their
     * names; anything else is an unknown key: a name in another case or with blanks around it,
     * a name that is no key, a missing key and a blank one.
     */
    @Test
    void theKeyOfARequest() {
        assertEquals(FunctionKey.ENTER, FunctionKey.parse("ENTER"));
        assertEquals(FunctionKey.F1, FunctionKey.parse("F1"));
        assertEquals(FunctionKey.F3, FunctionKey.parse("F3"));
        assertEquals(FunctionKey.F24, FunctionKey.parse("F24"));
        assertEquals(FunctionKey.CLEAR, FunctionKey.parse("CLEAR"));
        assertEquals(FunctionKey.PA1, FunctionKey.parse("PA1"));
        assertEquals(FunctionKey.PA2, FunctionKey.parse("PA2"));
        for (String other : List.of("enter", "Enter", " ENTER", "ENTER ", " enter ", "ENTER\n", "f3", "f24", " F3", "F3 ",
                "F03", "F25", "ENTER,F3", "clear", "Clear", " CLEAR", "CLEAR ", "pa1", "PA01", "PA0", "PA3", "PA", "PA1,PA2")) {
            assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse(other), "'" + other + "'");
        }
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse("F99"));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse("F0"));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse("<script>"));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse("UNKNOWN"));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse(null));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse(""));
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.parse("   "));
        MockHttpServletRequest request = post("key", "F5", "state", firstPageState("COCRDUPC"));
        assertEquals(FunctionKey.F5, screens.page("COCRDUPC", request, new Form().fields()).key());
        MockHttpServletRequest lowerCase = post("key", "f5", "state", firstPageState("COCRDUPC"));
        assertEquals(FunctionKey.UNKNOWN, screens.page("COCRDUPC", lowerCase, new Form().fields()).key());
    }

    /**
     * A page sent back without a key, or with a blank one, has not pressed Enter: its key is
     * unknown, although the page is received. Only a POST presses a key; a request that opens
     * the address counts as Enter whatever it carries.
     */
    @Test
    void aPageSentBackWithoutAKeyHasNotPressedEnter() {
        for (String[] sent : new String[][] {{}, {"key", ""}, {"key", "   "}}) {
            MockHttpServletRequest request = post(sent);
            request.addParameter("state", firstPageState("COCRDUPC"));
            request.addParameter("CARDSID", "4000000000000001");
            Form form = new Form();
            ScreenPage page = screens.page("COCRDUPC", request, form.fields());
            assertTrue(page.isReceived());
            assertEquals(FunctionKey.UNKNOWN, page.key());
            assertEquals("4000000000000001", form.card.typed());
        }
        assertEquals(FunctionKey.UNKNOWN, FunctionKey.of(post()), "a POST without a page and without a key");
        assertEquals(FunctionKey.F3, FunctionKey.of(post("key", "F3")), "a POST without a page starts the program with its key");
        MockHttpServletRequest opened = new MockHttpServletRequest("GET", "/any");
        assertEquals(FunctionKey.ENTER, FunctionKey.of(opened));
        assertEquals(FunctionKey.ENTER, screens.page("COCRDUPC", opened, new Form().fields()).key());
        opened.addParameter("key", "F5");
        assertEquals(FunctionKey.ENTER, FunctionKey.of(opened), "an address cannot press a key");
        for (String method : List.of("PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) {
            MockHttpServletRequest other = new MockHttpServletRequest(method, "/any");
            other.addParameter("key", "F5");
            assertEquals(FunctionKey.ENTER, FunctionKey.of(other), method);
        }
    }

    /**
     * Clear, PA1 and PA2 send the key alone. A page that comes back with one of them is received
     * with its state, and every field is LOW-VALUES: a field the request names all the same, and
     * a hidden field nobody touched, which delivers what it held with every other key. Enter, a
     * function key and a key that is no key bring the fields back.
     */
    @Test
    void aPageSentBackWithClearOrAnAttentionKeyBringsNoField() {
        Form shown = new Form();
        ScreenPage first = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), shown.fields());
        shown.password.show("SECRET01");
        first.keep(new Remembered("4000000000000001", 2));
        String state = first.getState();

        for (FunctionKey key : List.of(FunctionKey.CLEAR, FunctionKey.PA1, FunctionKey.PA2)) {
            assertTrue(key.bringsBackNoFields(), key.name());
            for (String[] sent : new String[][] {{}, {"PASSWD", MARK},
                    {"CARDSID", "4000000000000002", "CRDNAME", "Mallory", "EXPMON", "9", "PASSWD", "TYPED"}}) {
                String what = key + " with " + sent.length / 2 + " fields";
                MockHttpServletRequest request = post(sent);
                request.addParameter("key", key.name());
                request.addParameter("state", state);
                Form form = new Form();
                ScreenPage page = screens.page("COCRDUPC", request, form.fields());
                assertTrue(page.isReceived(), what);
                assertEquals(key, page.key(), what);
                assertEquals(Optional.of(new Remembered("4000000000000001", 2)), page.state(Remembered.class), what);
                for (Field field : form.fields()) {
                    assertEquals("\u0000".repeat(field.getLength()), field.typed(), what + ": " + field.getName());
                }
            }
        }

        for (String key : List.of("ENTER", "F3", "F9", "F24", "F25", "clear", "")) {
            assertFalse(FunctionKey.parse(key).bringsBackNoFields(), key);
            Form form = new Form();
            ScreenPage page = screens.page("COCRDUPC",
                    post("key", key, "state", state, "CARDSID", "4000000000000002", "EXPMON", "9"), form.fields());
            assertTrue(page.isReceived(), key);
            assertEquals("4000000000000002", form.card.typed(), key);
            assertEquals("09", form.month.typed(), key);
            assertEquals("SECRET01", form.password.typed(), key);
        }
        assertFalse(FunctionKey.UNKNOWN.bringsBackNoFields());
    }

    /** No page has a button for Clear, PA1 or PA2, nor for a key that is no key: the other keys are Enter and F1 to F24 less those the program handles. */
    @Test
    void clearAndTheAttentionKeysHaveNoButton() {
        ScreenPage page = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), new Form().fields());
        List<FunctionKey> withButton = new ArrayList<>(page.getOtherKeys());
        page.getKeys().forEach(k -> withButton.add(k.key()));
        assertEquals(25, withButton.size());
        assertEquals(EnumSet.range(FunctionKey.ENTER, FunctionKey.F24), EnumSet.copyOf(withButton));
    }

    /** A value posted for a field that was protected on the page that was sent is ignored. */
    @Test
    void protectionOfThePageThatWasSentDecidesWhatIsRead() {
        Form shown = new Form();
        ScreenPage sent = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), shown.fields());
        shown.name.protect();
        shown.account.unprotect();
        Form form = new Form();
        MockHttpServletRequest request = post("state", sent.getState(), "CRDNAME", "ZZ9", "ACCTSID", "00000000042",
                "CARDSID", "4000000000000001", "FKEYS", "ZZ9");
        assertTrue(screens.page("COCRDUPC", request, form.fields()).isReceived());
        assertEquals("\u0000".repeat(50), form.name.typed(), "protected for that page by the program");
        assertEquals("00000000042", form.account.typed(), "opened for that page by the program");
        assertEquals("4000000000000001", form.card.typed());
        assertEquals("\u0000".repeat(27), form.keys.typed(), "protected by the map");
    }

    /**
     * A request that does not bring back a page of this screen receives nothing: no state, no
     * field, whatever it carries. That is so for a GET, for a POST without state, with altered
     * state, with the state of another screen and with the state of another user.
     */
    @Test
    void aRequestWithoutAValidPageReceivesNothing() {
        String state = screens.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), new Form().fields())
                .keep(new Remembered("4000000000000001", 1)).getState();
        int middle = state.length() / 2;
        String altered = state.substring(0, middle) + (state.charAt(middle) == 'A' ? 'B' : 'A') + state.substring(middle + 1);
        MockHttpServletRequest get = new MockHttpServletRequest("GET", "/any");
        get.addParameter("state", state);
        get.addParameter("CARDSID", "4000000000000001");
        MockHttpServletRequest otherUser = post("state", state, "CARDSID", "4000000000000001");
        SignedOnUser.signOn(otherUser, new SignedOnUser("USER0001", UserType.USER));
        List<MockHttpServletRequest> requests = List.of(get, post("CARDSID", "4000000000000001"),
                post("state", "", "CARDSID", "4000000000000001"), post("state", "not a state", "CARDSID", "4000000000000001"),
                post("state", "A".repeat(5000), "CARDSID", "4000000000000001"),
                post("state", altered, "CARDSID", "4000000000000001"), otherUser);
        for (MockHttpServletRequest request : requests) {
            Form form = new Form();
            ScreenPage page = screens.page("COCRDUPC", request, form.fields());
            assertFalse(page.isReceived());
            assertEquals(Optional.empty(), page.state(Remembered.class));
            assertEquals("\u0000".repeat(16), form.card.typed());
        }
        Form other = new Form();
        ScreenPage otherScreen = screens.page("COCRDSLC", post("state", state, "CARDSID", "4000000000000001"), other.fields());
        assertFalse(otherScreen.isReceived(), "the state of another screen");
        assertEquals("\u0000".repeat(16), other.card.typed());
    }

    /** What a page keeps comes back with that page, also when another page of the same screen was made since. */
    @Test
    void statePutInAPageComesBackWithThatPage() {
        MockHttpServletRequest shown = new MockHttpServletRequest("GET", "/any");
        String first = screens.page("COCRDUPC", shown, new Form().fields()).keep(new Remembered("4000000000000001", 1)).getState();
        String second = screens.page("COCRDUPC", shown, new Form().fields()).keep(new Remembered("4000000000000002", 2)).getState();
        ScreenPage backFirst = screens.page("COCRDUPC", post("state", first), new Form().fields());
        assertTrue(backFirst.isReceived());
        assertEquals(Optional.of(new Remembered("4000000000000001", 1)), backFirst.state(Remembered.class));
        assertEquals(Optional.of(new Remembered("4000000000000002", 2)),
                screens.page("COCRDUPC", post("state", second), new Form().fields()).state(Remembered.class));
        assertEquals(Optional.of(new Remembered("4000000000000001", 1)),
                screens.page("COCRDUPC", post("state", first), new Form().fields()).state(Remembered.class),
                "a page may be sent more than once");
        assertFalse(first.contains("4000000000000001"), "the state is not readable in the page");
        assertEquals(Optional.empty(), backFirst.state(String[].class), "state of another shape is no state");
        ScreenPage noState = screens.page("COCRDUPC", post("state", firstPageState("COCRDUPC")), new Form().fields());
        assertTrue(noState.isReceived());
        assertEquals(Optional.empty(), noState.state(Remembered.class), "a page that kept nothing");
    }

    /** State made by another running application is no state: nothing is kept on the server to look it up. */
    @Test
    void stateIsCarriedByThePageAlone() {
        JsonMapper json = JsonMapper.builder().build();
        Routes routes = new Routes(json);
        PageSeal otherSeal = new PageSeal();
        Screens other = new Screens(routes, Clock.systemUTC(), otherSeal, json, new Navigation(routes, otherSeal, json));
        String state = other.page("COCRDUPC", new MockHttpServletRequest("GET", "/any"), new Form().fields())
                .keep(new Remembered("4000000000000001", 1)).getState();
        assertFalse(screens.page("COCRDUPC", post("state", state), new Form().fields()).isReceived());
        assertTrue(other.page("COCRDUPC", post("state", state), new Form().fields()).isReceived());
        PageSeal seal = new PageSeal();
        String sealed = seal.seal("{\"card\":\"4859452612877065\"}");
        assertFalse(sealed.contains("4859452612877065"));
        assertEquals(Optional.of("{\"card\":\"4859452612877065\"}"), seal.open(sealed));
        assertEquals(Optional.empty(), seal.open(sealed.substring(0, sealed.length() - 2)));
        assertEquals(Optional.empty(), seal.open(null));
        assertEquals(Optional.empty(), seal.open("AAAA"));
        assertEquals(Optional.empty(), new PageSeal().open(sealed));
    }

    /**
     * A sealed value opens as the very characters that were made and as no others. Whatever the
     * length of the text, and so whether or not the last character of the value carries bits that
     * stand for nothing, the value with any other last character does not open, nor with any
     * other first character, nor with padding behind it.
     */
    @Test
    void aSealedValueWithAnyCharacterChangedDoesNotOpen() {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
        PageSeal seal = new PageSeal();
        for (int length = 0; length <= 90; length++) {
            String text = "x".repeat(length);
            String sealed = seal.seal(text);
            assertEquals(Optional.of(text), seal.open(sealed), "length " + length);
            String start = sealed.substring(0, sealed.length() - 1);
            char last = sealed.charAt(sealed.length() - 1);
            for (char other : alphabet.toCharArray()) {
                if (other != last) {
                    assertEquals(Optional.empty(), seal.open(start + other),
                            "length " + length + ", last character " + last + " changed to " + other);
                }
                if (other != sealed.charAt(0)) {
                    assertEquals(Optional.empty(), seal.open(other + sealed.substring(1)),
                            "length " + length + ", first character changed to " + other);
                }
            }
            for (String added : List.of("=", "==", "A", " ", "\n")) {
                assertEquals(Optional.empty(), seal.open(sealed + added), "length " + length + ", followed by '" + added + "'");
            }
        }
    }

    /**
     * A selection on a list is resolved against the rows the submitted page showed: the keys
     * that page kept, not what the request says about the rows.
     */
    @Test
    void aSelectionIsResolvedAgainstTheRowsOfTheSubmittedPage() {
        List<Field> selections = List.of(Field.input("SEL0001", 1), Field.input("SEL0002", 1), Field.input("SEL0003", 1));
        List<Field> ids = List.of(Field.output("USRID01", 8), Field.output("USRID02", 8), Field.output("USRID03", 8));
        List<Field> all = new java.util.ArrayList<>(selections);
        all.addAll(ids);
        MockHttpServletRequest shown = new MockHttpServletRequest("GET", "/admin/users");
        String tabOne = screens.page("COUSR00C", shown, all).keep(new ShownRows(List.of("USER0001", "USER0002"))).getState();
        String tabTwo = screens.page("COUSR00C", shown, all).keep(new ShownRows(List.of("USER0005", "USER0006", "USER0007"))).getState();

        ScreenPage back = screens.page("COUSR00C", post("state", tabOne, "SEL0002", "U", "USRID02", "ADMIN001"), all);
        List<ShownRows.Selected> marked = back.state(ShownRows.class).orElseThrow().selected(selections);
        assertEquals(List.of(new ShownRows.Selected(2, "U", "USER0002")), marked);

        ScreenPage other = screens.page("COUSR00C", post("state", tabTwo, "SEL0002", "D", "SEL0003", "x", "SEL0001", " "), all);
        assertEquals(List.of(new ShownRows.Selected(2, "D", "USER0006"), new ShownRows.Selected(3, "x", "USER0007")),
                other.state(ShownRows.class).orElseThrow().selected(selections));

        ScreenPage emptyRow = screens.page("COUSR00C", post("state", tabOne, "SEL0003", "U"), all);
        assertEquals(List.of(new ShownRows.Selected(3, "U", "")),
                emptyRow.state(ShownRows.class).orElseThrow().selected(selections), "a row that showed nothing");

        ScreenPage noState = screens.page("COUSR00C", post("SEL0001", "U", "USRID01", "ADMIN001"), all);
        assertEquals(Optional.empty(), noState.state(ShownRows.class), "without the page there are no rows to select from");
    }

    /** The file-error message of the account and card programs and the two common messages. */
    @Test
    void commonMessages() {
        assertEquals("Invalid key pressed. Please see below...", Message.INVALID_KEY.text());
        assertEquals(Message.Kind.ERROR, Message.INVALID_KEY.kind());
        assertEquals("Thank you for using CardDemo application...", Message.THANK_YOU);
    }
}
