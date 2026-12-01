package carddemo.web.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.web.access.SignedOnUser;
import carddemo.web.access.UserType;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.PageSeal;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import tools.jackson.databind.json.JsonMapper;

/** Moving between screens: transfer with a hand-over, arrival, and the return to the caller. */
class NavigationTest {

    private static final String ACCOUNT = "00000000001";
    private static final String CUSTOMER = "000000001";
    private static final String CARD = "9680294154603697";

    private final JsonMapper json = JsonMapper.builder().build();
    private final Routes routes = new Routes(json);
    private final PageSeal seal = new PageSeal();
    private final Navigation navigation = new Navigation(routes, seal, json);
    private final Screens screens = new Screens(routes, Clock.systemUTC(), seal, json, navigation);

    /** A hand-over as it arrives when its program set no number, no position and no mapset name and was handed none. */
    private static Handover arrived(String program, FunctionKey key) {
        return new Handover(program, key, "", "", "", "", null, "");
    }

    /** The first page of a program's screen for a request, as its controller asks for it; the answer is the page's state. */
    private String shown(String program, MockHttpServletRequest request) {
        return screens.page(program, request, List.of(Field.input("OPTION", 2))).getState();
    }

    /** The request that sends a page of a program's screen back, in the session of an earlier request. */
    private MockHttpServletRequest sentBack(MockHttpServletRequest previous, String program, String state) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", routes.of(program).url());
        request.setSession(previous.getSession(false));
        request.addParameter("state", state);
        request.addParameter("key", "ENTER");
        return request;
    }

    /** A request of USER0001, signed on. */
    private static MockHttpServletRequest signedOn() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        SignedOnUser.signOn(request, new SignedOnUser("USER0001", UserType.USER));
        return request;
    }

    /** A request of the administrator ADMIN001, signed on. */
    private static MockHttpServletRequest administrator() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        SignedOnUser.signOn(request, new SignedOnUser("ADMIN001", UserType.ADMIN));
        return request;
    }

    /** The request the browser makes when it follows a redirect, in the same session. */
    private static MockHttpServletRequest follow(MockHttpServletRequest previous, String redirect) {
        String url = redirect.substring("redirect:".length());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", url.split("\\?")[0]);
        if (url.contains("?")) {
            for (String pair : url.substring(url.indexOf('?') + 1).split("&")) {
                request.addParameter(pair.split("=", 2)[0], pair.split("=", 2)[1]);
            }
        }
        HttpSession session = previous.getSession(false);
        if (session != null && !((MockHttpSession) session).isInvalid()) {
            request.setSession(session);
        }
        return request;
    }

    /** A transfer redirects to the target's URL from the route table and the target reads the hand-over. */
    @Test
    void transferCarriesTheHandoverToTheTarget() {
        MockHttpServletRequest list = new MockHttpServletRequest();
        String view = navigation.transfer(list, "COCRDSLC",
                Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("00000000005", "4859452612877065"));
        assertTrue(view.startsWith("redirect:/cards/view?from="), view);
        assertFalse(view.contains("4859452612877065"), "what is handed over is not readable in the URL");
        Handover handover = navigation.arrival(follow(list, view), "COCRDSLC").orElseThrow();
        assertEquals("COCRDLIC", handover.fromProgram());
        assertEquals(FunctionKey.ENTER, handover.key());
        assertEquals("00000000005", handover.accountId());
        assertEquals("4859452612877065", handover.cardNumber());
        assertEquals("", handover.customerId(), "the card list set no customer number and was handed none");
        assertEquals("", handover.selected());
        assertNull(list.getSession(false), "a hand-over needs no session");
    }

    /** Two tabs transfer to the same screen one after the other: each arrives with its own hand-over. */
    @Test
    void interleavedTransfersToTheSameTargetDoNotMix() {
        MockHttpServletRequest tabA = new MockHttpServletRequest();
        MockHttpServletRequest tabB = new MockHttpServletRequest();
        tabB.setSession(tabA.getSession(true));
        String toCard1 = navigation.transfer(tabA, "COCRDSLC",
                Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("00000000001", "4000000000000001"));
        String toCard2 = navigation.transfer(tabB, "COCRDSLC",
                Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("00000000002", "4000000000000002"));
        assertEquals("4000000000000001", navigation.arrival(follow(tabA, toCard1), "COCRDSLC").orElseThrow().cardNumber());
        assertEquals("4000000000000002", navigation.arrival(follow(tabB, toCard2), "COCRDSLC").orElseThrow().cardNumber());
        assertEquals("4000000000000001", navigation.arrival(follow(tabA, toCard1), "COCRDSLC").orElseThrow().cardNumber(),
                "reloading the page a redirect led to shows the same arrival");
    }

    /** A transfer that hands over nothing arrives with nothing, also when an earlier hand-over was never read. */
    @Test
    void aTransferWithoutHandoverArrivesWithNone() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        navigation.transfer(request, "COCRDSLC", Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("1", "2"));
        String bare = navigation.transfer(request, "COCRDSLC", null);
        assertEquals("redirect:/cards/view", bare);
        assertEquals(Optional.empty(), navigation.arrival(follow(request, bare), "COCRDSLC"));
        assertNull(request.getSession(false), "a transfer creates no session");
    }

    /** A hand-over is for its target program and for the user it was made for; any other request has none. */
    @Test
    void aHandoverIsForItsTargetAndItsUserOnly() {
        MockHttpServletRequest list = new MockHttpServletRequest();
        SignedOnUser.signOn(list, new SignedOnUser("ADMIN001", UserType.ADMIN));
        String view = navigation.transfer(list, "COUSR02C", Handover.from("COUSR00C", FunctionKey.ENTER).withSelected("USER0002"));
        assertEquals("USER0002", navigation.arrival(follow(list, view), "COUSR02C").orElseThrow().selected());
        assertEquals(arrived("COADM01C", FunctionKey.ENTER), navigation.arrival(follow(list, view), "COUSR03C").orElseThrow(),
                "another program does not take it");
        MockHttpServletRequest other = follow(new MockHttpServletRequest(), view);
        SignedOnUser.signOn(other, new SignedOnUser("ADMIN002", UserType.ADMIN));
        assertEquals("", navigation.arrival(other, "COUSR02C").orElseThrow().selected(), "another user does not get it");
        MockHttpServletRequest forged = new MockHttpServletRequest();
        forged.addParameter(Navigation.PARAMETER, "COUSR00C");
        assertEquals(Optional.empty(), navigation.arrival(forged, "COUSR02C"));
        MockHttpServletRequest altered = new MockHttpServletRequest();
        String token = follow(list, view).getParameter(Navigation.PARAMETER);
        altered.setSession(list.getSession(false));
        altered.addParameter(Navigation.PARAMETER, (token.charAt(0) == 'A' ? 'B' : 'A') + token.substring(1));
        assertEquals("", navigation.arrival(altered, "COUSR02C").orElseThrow().selected(), "an altered hand-over is none");
    }

    /** With nobody signed on and nothing handed over, a program starts without a communication area. */
    @Test
    void arrivalWithoutSessionIsAStartWithoutContext() {
        assertEquals(Optional.empty(), navigation.arrival(new MockHttpServletRequest(), "COCRDLIC"));
    }

    /**
     * A signed-on user who opens a screen directly arrives as from the menu that offers the
     * screen, with Enter: the menu for administrators for the screens only administrators
     * reach, the main menu for every other, also when the user is an administrator.
     */
    @Test
    void arrivalOfASignedOnUserIsFromTheMenuThatOffersTheScreen() {
        MockHttpServletRequest user = new MockHttpServletRequest();
        SignedOnUser.signOn(user, new SignedOnUser("USER0001", UserType.USER));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), navigation.arrival(user, "COTRN00C").orElseThrow());
        MockHttpServletRequest admin = new MockHttpServletRequest();
        SignedOnUser.signOn(admin, new SignedOnUser("ADMIN001", UserType.ADMIN));
        for (String administration : new String[] {"COADM01C", "COUSR00C", "COUSR01C", "COUSR02C", "COUSR03C"}) {
            assertEquals(arrived("COADM01C", FunctionKey.ENTER), navigation.arrival(admin, administration).orElseThrow(),
                    administration);
        }
        for (String offeredByTheMainMenu : new String[] {"COMEN01C", "COACTVWC", "COACTUPC", "COCRDLIC", "COCRDSLC",
                "COCRDUPC", "COTRN00C", "COTRN01C", "COTRN02C", "CORPT00C", "COBIL00C"}) {
            assertEquals(arrived("COMEN01C", FunctionKey.ENTER),
                    navigation.arrival(admin, offeredByTheMainMenu).orElseThrow(), offeredByTheMainMenu);
        }
        assertEquals(Optional.empty(), navigation.arrival(admin, "COSGN00C"), "no menu leads to the sign-on screen");
    }

    /**
     * The numbers a program was handed go on with its own transfer when it sets none, as the
     * original passes its whole communication area on: what Account View hands the main menu
     * on F3 comes back with the option taken on the menu, also after the menu was sent again,
     * and goes on from there through a program that only names a selection.
     */
    @Test
    void theNumbersAProgramWasHandedGoOnWhenItSetsNone() {
        MockHttpServletRequest view = signedOn();
        String toMenu = navigation.transfer(view, "COMEN01C",
                Handover.from("COACTVWC", FunctionKey.F3).withNumbers(ACCOUNT, CUSTOMER, CARD));
        MockHttpServletRequest arrival = follow(view, toMenu);
        assertEquals(new Handover("COACTVWC", FunctionKey.F3, ACCOUNT, CUSTOMER, CARD, "", null, "COACTVW"),
                navigation.arrival(arrival, "COMEN01C").orElseThrow());
        String menuPage = shown("COMEN01C", arrival);

        MockHttpServletRequest option = sentBack(view, "COMEN01C", menuPage);
        String menuAgain = shown("COMEN01C", option);
        String back = navigation.transfer(option, "COACTVWC", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "", null, "COACTVW"),
                navigation.arrival(follow(option, back), "COACTVWC").orElseThrow(), "with the option taken at once");

        MockHttpServletRequest later = sentBack(view, "COMEN01C", menuAgain);
        shown("COMEN01C", later);
        String toList = navigation.transfer(later, "COTRN00C", Handover.from("COMEN01C", FunctionKey.ENTER));
        MockHttpServletRequest listArrival = follow(later, toList);
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "", null, "COACTVW"),
                navigation.arrival(listArrival, "COTRN00C").orElseThrow(), "after the menu was sent again");

        MockHttpServletRequest selection = sentBack(view, "COTRN00C", shown("COTRN00C", listArrival));
        shown("COTRN00C", selection);
        String toView = navigation.transfer(selection, "COTRN01C",
                Handover.from("COTRN00C", FunctionKey.ENTER).withSelected("0000000000000001"));
        assertEquals(new Handover("COTRN00C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "0000000000000001", null, "COACTVW"),
                navigation.arrival(follow(selection, toView), "COTRN01C").orElseThrow(), "through a program that names a selection");
    }

    /**
     * A number the program sets is the one handed over, an empty one included, and only the
     * numbers it does not set go on as they came.
     */
    @Test
    void aNumberTheProgramSetsReplacesTheOneItWasHanded() {
        MockHttpServletRequest menu = signedOn();
        String toList = navigation.transfer(menu, "COCRDLIC",
                Handover.from("COMEN01C", FunctionKey.ENTER).withNumbers(ACCOUNT, CUSTOMER, CARD));
        String listPage = shown("COCRDLIC", follow(menu, toList));

        MockHttpServletRequest f3 = sentBack(menu, "COCRDLIC", listPage);
        shown("COCRDLIC", f3);
        String cleared = navigation.transfer(f3, "COMEN01C", Handover.from("COCRDLIC", FunctionKey.F3).withCard("", ""));
        assertEquals(new Handover("COCRDLIC", FunctionKey.F3, "", CUSTOMER, "", "", null, "COCRDLI"),
                navigation.arrival(follow(f3, cleared), "COMEN01C").orElseThrow(),
                "the account and the card are set to none, the customer goes on");

        String other = navigation.transfer(f3, "COCRDSLC",
                Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("00000000002", "4000000000000002"));
        assertEquals(new Handover("COCRDLIC", FunctionKey.ENTER, "00000000002", CUSTOMER, "4000000000000002", "", null, "COCRDLI"),
                navigation.arrival(follow(f3, other), "COCRDSLC").orElseThrow());

        String none = navigation.transfer(f3, "COMEN01C", Handover.from("COCRDLIC", FunctionKey.F3).withNumbers("", "", ""));
        assertEquals(new Handover("COCRDLIC", FunctionKey.F3, "", "", "", "", null, "COCRDLI"),
                navigation.arrival(follow(f3, none), "COMEN01C").orElseThrow(), "all three set to none");

        String all = navigation.transfer(f3, "COMEN01C",
                Handover.from("COCRDLIC", FunctionKey.F3).withNumbers("00000000003", "000000003", "4000000000000003"));
        assertEquals(new Handover("COCRDLIC", FunctionKey.F3, "00000000003", "000000003", "4000000000000003", "", null, "COCRDLI"),
                navigation.arrival(follow(f3, all), "COMEN01C").orElseThrow());
    }

    /**
     * The numbers go on from the page that was sent back and from nowhere else: each of two tabs
     * hands on its own, a conversation that was handed none hands on none, and a page of another
     * program, of another user or with an altered state brings none.
     */
    @Test
    void theNumbersGoOnWithThePageThatWasHandedThem() {
        MockHttpServletRequest view = signedOn();
        String withOne = shown("COMEN01C", follow(view, navigation.transfer(view, "COMEN01C",
                Handover.from("COACTVWC", FunctionKey.F3).withNumbers(ACCOUNT, CUSTOMER, CARD))));
        String withTwo = shown("COMEN01C", follow(view, navigation.transfer(view, "COMEN01C",
                Handover.from("COACTVWC", FunctionKey.F3).withNumbers("00000000002", "000000002", "4000000000000002"))));
        String withNone = shown("COMEN01C", follow(view, navigation.transfer(view, "COMEN01C",
                Handover.from("COSGN00C", FunctionKey.ENTER))));
        String opened = shown("COMEN01C", follow(view, "redirect:/menu"));
        assertFalse(withOne.contains(CARD), "what a page carries is not readable in it");

        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "", null, "COACTVW"), optionTakenOn(view, withOne));
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, "00000000002", "000000002", "4000000000000002", "", null, "COACTVW"),
                optionTakenOn(view, withTwo));
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "", null, "COACTVW"), optionTakenOn(view, withOne),
                "the first tab again");
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), optionTakenOn(view, withNone));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), optionTakenOn(view, opened));

        assertEquals(arrived("COMEN01C", FunctionKey.ENTER),
                optionTakenOn(view, (withOne.charAt(0) == 'A' ? 'B' : 'A') + withOne.substring(1)), "an altered state");
        MockHttpServletRequest other = new MockHttpServletRequest();
        SignedOnUser.signOn(other, new SignedOnUser("USER0002", UserType.USER));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), optionTakenOn(other, withOne), "another user's page");

        MockHttpServletRequest elsewhere = sentBack(view, "COTRN00C", withOne);
        shown("COTRN00C", elsewhere);
        String fromElsewhere = navigation.transfer(elsewhere, "COMEN01C", Handover.from("COTRN00C", FunctionKey.F3));
        assertEquals(arrived("COTRN00C", FunctionKey.F3), navigation.arrival(follow(elsewhere, fromElsewhere), "COMEN01C").orElseThrow(),
                "a page of another program");

        MockHttpServletRequest noPage = signedOn();
        String bare = navigation.transfer(noPage, "COACTVWC", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), navigation.arrival(follow(noPage, bare), "COACTVWC").orElseThrow(),
                "a transfer made with no page asked for");
    }

    /**
     * The mapset name the card list moves to the communication area before it transfers
     * (CDEMO-LAST-MAPSET, COCRDLIC 390) goes on through programs that set none: the main menu
     * hands it to Card Update with option 5, at once, after the menu was sent again and after a
     * visit to the transaction list, although the list handed the menu no number at all. Card
     * Update moves its own name there when it leaves (COCRDUPC 466), and that is the name it
     * is handed the next time.
     */
    @Test
    void theMapsetNameAProgramLeftGoesOnUntilAnotherProgramNamesItsOwn() {
        MockHttpServletRequest list = signedOn();
        String toMenu = navigation.transfer(list, "COMEN01C", Handover.from("COCRDLIC", FunctionKey.F3).withCard("", ""));
        MockHttpServletRequest atMenu = follow(list, toMenu);
        assertEquals(new Handover("COCRDLIC", FunctionKey.F3, "", "", "", "", null, "COCRDLI"),
                navigation.arrival(atMenu, "COMEN01C").orElseThrow());
        String menuPage = shown("COMEN01C", atMenu);

        MockHttpServletRequest option = sentBack(list, "COMEN01C", menuPage);
        String menuAgain = shown("COMEN01C", option);
        String toUpdate = navigation.transfer(option, "COCRDUPC", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, "", "", "", "", null, "COCRDLI"),
                navigation.arrival(follow(option, toUpdate), "COCRDUPC").orElseThrow(), "with the option taken at once");

        MockHttpServletRequest later = sentBack(list, "COMEN01C", menuAgain);
        shown("COMEN01C", later);
        String toTransactions = navigation.transfer(later, "COTRN00C", Handover.from("COMEN01C", FunctionKey.ENTER));
        MockHttpServletRequest f3 = sentBack(list, "COTRN00C", shown("COTRN00C", follow(later, toTransactions)));
        shown("COTRN00C", f3);
        String menuOnceMore = navigation.transfer(f3, "COMEN01C", Handover.from("COTRN00C", FunctionKey.F3));
        MockHttpServletRequest five = sentBack(list, "COMEN01C", shown("COMEN01C", follow(f3, menuOnceMore)));
        shown("COMEN01C", five);
        String toUpdateLater = navigation.transfer(five, "COCRDUPC", Handover.from("COMEN01C", FunctionKey.ENTER));
        MockHttpServletRequest atUpdate = follow(five, toUpdateLater);
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, "", "", "", "", null, "COCRDLI"),
                navigation.arrival(atUpdate, "COCRDUPC").orElseThrow(), "after a visit to the transaction list");

        MockHttpServletRequest leave = sentBack(list, "COCRDUPC", shown("COCRDUPC", atUpdate));
        shown("COCRDUPC", leave);
        String fromUpdate = navigation.transfer(leave, "COMEN01C", Handover.from("COCRDUPC", FunctionKey.F3).withCard("", ""));
        MockHttpServletRequest menuAfterUpdate = follow(leave, fromUpdate);
        assertEquals(new Handover("COCRDUPC", FunctionKey.F3, "", "", "", "", null, "COCRDUP"),
                navigation.arrival(menuAfterUpdate, "COMEN01C").orElseThrow(), "Card Update names its own");
        MockHttpServletRequest fiveAgain = sentBack(list, "COMEN01C", shown("COMEN01C", menuAfterUpdate));
        shown("COMEN01C", fiveAgain);
        String updateAgain = navigation.transfer(fiveAgain, "COCRDUPC", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertEquals(new Handover("COMEN01C", FunctionKey.ENTER, "", "", "", "", null, "COCRDUP"),
                navigation.arrival(follow(fiveAgain, updateAgain), "COCRDUPC").orElseThrow(), "and is handed it the next time");
    }

    /**
     * Each of the account and card programs hands on its own mapset name with every transfer,
     * whatever it was handed (LIT-THISMAPSET of COCRDLIC, COCRDSLC, COACTVWC, COCRDUPC and
     * COACTUPC); a program that names none hands on none when it was handed none, also when
     * its address was opened; the menu for administrators passes a name on as the main menu
     * does; and the sign-on program, which makes its communication area anew, ends it.
     */
    @Test
    void whoNamesAMapsetAndWhereTheNameEnds() {
        String[][] named = {{"COCRDLIC", "COCRDLI"}, {"COCRDSLC", "COCRDSL"}, {"COACTVWC", "COACTVW"},
                {"COCRDUPC", "COCRDUP"}, {"COACTUPC", "COACTUP"}};
        for (String[] program : named) {
            MockHttpServletRequest list = signedOn();
            String arrivedAt = shown(program[0], follow(list, navigation.transfer(list, program[0],
                    Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("00000000002", "4000000000000002"))));
            MockHttpServletRequest f3 = sentBack(list, program[0], arrivedAt);
            shown(program[0], f3);
            String toMenu = navigation.transfer(f3, "COMEN01C", Handover.from(program[0], FunctionKey.F3));
            assertEquals(new Handover(program[0], FunctionKey.F3, "00000000002", "", "4000000000000002", "", null, program[1]),
                    navigation.arrival(follow(f3, toMenu), "COMEN01C").orElseThrow(), program[0]);
        }

        MockHttpServletRequest user = signedOn();
        assertEquals("", navigation.arrival(follow(user, "redirect:/cards/update"), "COCRDUPC").orElseThrow().lastMapset(),
                "opened by its address");
        String plain = navigation.transfer(user, "COMEN01C", Handover.from("COTRN00C", FunctionKey.F3));
        assertEquals("", navigation.arrival(follow(user, plain), "COMEN01C").orElseThrow().lastMapset(), "handed none");

        MockHttpServletRequest admin = administrator();
        String toAdminMenu = navigation.transfer(admin, "COADM01C", Handover.from("COCRDLIC", FunctionKey.F3).withCard("", ""));
        MockHttpServletRequest adminOption = sentBack(admin, "COADM01C", shown("COADM01C", follow(admin, toAdminMenu)));
        shown("COADM01C", adminOption);
        String toUsers = navigation.transfer(adminOption, "COUSR00C", Handover.from("COADM01C", FunctionKey.ENTER));
        assertEquals(new Handover("COADM01C", FunctionKey.ENTER, "", "", "", "", null, "COCRDLI"),
                navigation.arrival(follow(adminOption, toUsers), "COUSR00C").orElseThrow(), "through the menu for administrators");

        MockHttpServletRequest leaving = signedOn();
        String toSignOn = navigation.transfer(leaving, "COSGN00C", Handover.from("COCRDLIC", FunctionKey.F3).withCard("", ""));
        MockHttpServletRequest atSignOn = follow(leaving, toSignOn);
        assertEquals("COCRDLI", navigation.arrival(atSignOn, "COSGN00C").orElseThrow().lastMapset());
        MockHttpServletRequest enter = new MockHttpServletRequest("POST", "/signon");
        enter.addParameter("state", shown("COSGN00C", atSignOn));
        enter.addParameter("key", "ENTER");
        shown("COSGN00C", enter);
        SignedOnUser.signOn(enter, new SignedOnUser("USER0001", UserType.USER));
        String toMenu = navigation.transfer(enter, "COMEN01C", Handover.from("COSGN00C", FunctionKey.ENTER));
        assertEquals(arrived("COSGN00C", FunctionKey.ENTER), navigation.arrival(follow(enter, toMenu), "COMEN01C").orElseThrow(),
                "from the sign-on program");
    }

    /** What Account View is handed when a page of the main menu comes back with this state and the menu takes an option. */
    private Handover optionTakenOn(MockHttpServletRequest session, String menuState) {
        MockHttpServletRequest option = sentBack(session, "COMEN01C", menuState);
        shown("COMEN01C", option);
        String transfer = navigation.transfer(option, "COACTVWC", Handover.from("COMEN01C", FunctionKey.ENTER));
        return navigation.arrival(follow(option, transfer), "COACTVWC").orElseThrow();
    }

    /** The user list on its second page, with paging forward allowed. */
    private static final ListPosition SECOND_PAGE = new ListPosition("USER0011", "USER0020", 2, true);

    /**
     * The position a list hands over comes back to it from the program it selected for, which
     * sets none: at once, after that program's page was sent again, and with the numbers the
     * conversation was handed. The selection is the list's and does not come back.
     */
    @Test
    void thePositionOfAListComesBackThroughTheProgramItSelectedFor() {
        MockHttpServletRequest list = administrator();
        String toUpdate = navigation.transfer(list, "COUSR02C",
                Handover.from("COUSR00C", FunctionKey.ENTER).withSelected("USER0014").withPosition(SECOND_PAGE));
        assertFalse(toUpdate.contains("USER0011"), "what is handed over is not readable in the URL");
        MockHttpServletRequest arrival = follow(list, toUpdate);
        assertEquals(new Handover("COUSR00C", FunctionKey.ENTER, "", "", "", "USER0014", SECOND_PAGE, ""),
                navigation.arrival(arrival, "COUSR02C").orElseThrow());
        String updatePage = shown("COUSR02C", arrival);
        assertFalse(updatePage.contains("USER0011"), "what a page carries is not readable in it");

        MockHttpServletRequest f3 = sentBack(list, "COUSR02C", updatePage);
        String updateAgain = shown("COUSR02C", f3);
        String back = navigation.returnToCaller(f3, "COUSR00C", "COADM01C", Handover.from("COUSR02C", FunctionKey.F3));
        assertEquals(new Handover("COUSR02C", FunctionKey.F3, "", "", "", "", SECOND_PAGE, ""),
                navigation.arrival(follow(f3, back), "COUSR00C").orElseThrow(), "with F3 pressed at once");

        MockHttpServletRequest later = sentBack(list, "COUSR02C", updateAgain);
        shown("COUSR02C", later);
        String backLater = navigation.returnToCaller(later, "COUSR00C", "COADM01C", Handover.from("COUSR02C", FunctionKey.F3));
        assertEquals(SECOND_PAGE, navigation.arrival(follow(later, backLater), "COUSR00C").orElseThrow().position(),
                "after the page was sent again");

        MockHttpServletRequest transactions = signedOn();
        ListPosition first = new ListPosition("0000000000000001", "0000000000000010", 1, false);
        String toView = navigation.transfer(transactions, "COTRN01C", Handover.from("COTRN00C", FunctionKey.ENTER)
                .withNumbers(ACCOUNT, CUSTOMER, CARD).withSelected("0000000000000004").withPosition(first));
        MockHttpServletRequest f5 = sentBack(transactions, "COTRN01C", shown("COTRN01C", follow(transactions, toView)));
        shown("COTRN01C", f5);
        String toList = navigation.transfer(f5, "COTRN00C", Handover.from("COTRN01C", FunctionKey.F5));
        assertEquals(new Handover("COTRN01C", FunctionKey.F5, ACCOUNT, CUSTOMER, CARD, "", first, ""),
                navigation.arrival(follow(f5, toList), "COTRN00C").orElseThrow(), "with the numbers of the conversation");
    }

    /**
     * A list arrives with no position when none was handed over: from its menu, opened by its
     * address, and from a program it selects for that was itself reached without one.
     */
    @Test
    void aListArrivesWithNoPositionWhenNoneWasHandedOver() {
        MockHttpServletRequest menu = signedOn();
        String toList = navigation.transfer(menu, "COTRN00C", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertNull(navigation.arrival(follow(menu, toList), "COTRN00C").orElseThrow().position());
        assertNull(navigation.arrival(follow(menu, "redirect:/transactions"), "COTRN00C").orElseThrow().position());

        MockHttpServletRequest opened = follow(menu, "redirect:/transactions/view");
        MockHttpServletRequest f5 = sentBack(menu, "COTRN01C", shown("COTRN01C", opened));
        shown("COTRN01C", f5);
        String fromView = navigation.transfer(f5, "COTRN00C", Handover.from("COTRN01C", FunctionKey.F5));
        assertEquals(arrived("COTRN01C", FunctionKey.F5), navigation.arrival(follow(f5, fromView), "COTRN00C").orElseThrow());
    }

    /**
     * A position ends at a menu and at the sign-on program, whose communication area has no
     * place for it: the list reached again from the menu arrives with none, while the numbers
     * the menu was handed still go on.
     */
    @Test
    void aMenuAndTheSignOnProgramHandOnNoPosition() {
        MockHttpServletRequest list = administrator();
        String toDelete = navigation.transfer(list, "COUSR03C", Handover.from("COUSR00C", FunctionKey.ENTER)
                .withNumbers(ACCOUNT, CUSTOMER, CARD).withSelected("USER0014").withPosition(SECOND_PAGE));
        MockHttpServletRequest f12 = sentBack(list, "COUSR03C", shown("COUSR03C", follow(list, toDelete)));
        shown("COUSR03C", f12);
        String toAdminMenu = navigation.transfer(f12, "COADM01C", Handover.from("COUSR03C", FunctionKey.F12));
        MockHttpServletRequest atAdminMenu = follow(f12, toAdminMenu);
        MockHttpServletRequest option = sentBack(list, "COADM01C", shown("COADM01C", atAdminMenu));
        shown("COADM01C", option);
        String again = navigation.transfer(option, "COUSR00C", Handover.from("COADM01C", FunctionKey.ENTER));
        assertEquals(new Handover("COADM01C", FunctionKey.ENTER, ACCOUNT, CUSTOMER, CARD, "", null, ""),
                navigation.arrival(follow(option, again), "COUSR00C").orElseThrow(), "from the menu for administrators");

        MockHttpServletRequest view = signedOn();
        String toMainMenu = navigation.transfer(view, "COMEN01C", Handover.from("COTRN01C", FunctionKey.F3)
                .withPosition(new ListPosition("0000000000000001", "0000000000000010", 1, true)));
        MockHttpServletRequest taken = sentBack(view, "COMEN01C", shown("COMEN01C", follow(view, toMainMenu)));
        shown("COMEN01C", taken);
        String toTransactions = navigation.transfer(taken, "COTRN00C", Handover.from("COMEN01C", FunctionKey.ENTER));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER),
                navigation.arrival(follow(taken, toTransactions), "COTRN00C").orElseThrow(), "from the main menu");

        MockHttpServletRequest leaving = new MockHttpServletRequest();
        String toSignOn = navigation.transfer(leaving, "COSGN00C",
                Handover.from("COUSR00C", FunctionKey.F3).withPosition(SECOND_PAGE));
        MockHttpServletRequest enter = new MockHttpServletRequest("POST", "/signon");
        enter.addParameter("state", shown("COSGN00C", follow(leaving, toSignOn)));
        enter.addParameter("key", "ENTER");
        shown("COSGN00C", enter);
        SignedOnUser.signOn(enter, new SignedOnUser("ADMIN001", UserType.ADMIN));
        String toMenu = navigation.transfer(enter, "COADM01C", Handover.from("COSGN00C", FunctionKey.ENTER));
        assertEquals(arrived("COSGN00C", FunctionKey.ENTER), navigation.arrival(follow(enter, toMenu), "COADM01C").orElseThrow(),
                "from the sign-on program");
    }

    /**
     * The position a program sets is the one handed over, whatever it was handed itself, and
     * each of two pages of the same program hands on the position it was handed.
     */
    @Test
    void aPositionTheProgramSetsReplacesTheOneItWasHandedAndEachPageHandsOnItsOwn() {
        MockHttpServletRequest list = administrator();
        ListPosition third = new ListPosition("USER0021", "USER0030", 3, false);
        String withSecond = shown("COUSR02C", follow(list, navigation.transfer(list, "COUSR02C",
                Handover.from("COUSR00C", FunctionKey.ENTER).withSelected("USER0014").withPosition(SECOND_PAGE))));
        String withThird = shown("COUSR02C", follow(list, navigation.transfer(list, "COUSR02C",
                Handover.from("COUSR00C", FunctionKey.ENTER).withSelected("USER0024").withPosition(third))));

        assertEquals(SECOND_PAGE, positionBackFrom(list, withSecond));
        assertEquals(third, positionBackFrom(list, withThird));
        assertEquals(SECOND_PAGE, positionBackFrom(list, withSecond), "the first tab again");
        assertNull(positionBackFrom(list, (withSecond.charAt(0) == 'A' ? 'B' : 'A') + withSecond.substring(1)), "an altered state");

        MockHttpServletRequest back = sentBack(list, "COUSR02C", withSecond);
        shown("COUSR02C", back);
        String toList = navigation.transfer(back, "COUSR00C", Handover.from("COUSR02C", FunctionKey.F3));
        MockHttpServletRequest select = sentBack(list, "COUSR00C", shown("COUSR00C", follow(back, toList)));
        shown("COUSR00C", select);
        String toDelete = navigation.transfer(select, "COUSR03C",
                Handover.from("COUSR00C", FunctionKey.ENTER).withSelected("USER0021").withPosition(third));
        assertEquals(new Handover("COUSR00C", FunctionKey.ENTER, "", "", "", "USER0021", third, ""),
                navigation.arrival(follow(select, toDelete), "COUSR03C").orElseThrow(),
                "the list arrived with its second page and hands over its third");
    }

    /** The position the user list is handed when a page of User Update comes back with this state and F3 returns to the list. */
    private ListPosition positionBackFrom(MockHttpServletRequest session, String updateState) {
        MockHttpServletRequest f3 = sentBack(session, "COUSR02C", updateState);
        shown("COUSR02C", f3);
        String back = navigation.transfer(f3, "COUSR00C", Handover.from("COUSR02C", FunctionKey.F3));
        return navigation.arrival(follow(f3, back), "COUSR00C").orElseThrow().position();
    }

    /**
     * The sign-on program hands on nothing of what it was handed: it makes its communication
     * area anew, so the menu it transfers to after a sign-on is handed no number.
     */
    @Test
    void theSignOnProgramHandsOnNoNumber() {
        MockHttpServletRequest list = new MockHttpServletRequest();
        String toSignOn = navigation.transfer(list, "COSGN00C",
                Handover.from("COCRDLIC", FunctionKey.F3).withNumbers(ACCOUNT, CUSTOMER, CARD));
        MockHttpServletRequest arrival = follow(list, toSignOn);
        assertEquals(CARD, navigation.arrival(arrival, "COSGN00C").orElseThrow().cardNumber());
        String signOnPage = shown("COSGN00C", arrival);

        MockHttpServletRequest enter = new MockHttpServletRequest("POST", "/signon");
        enter.addParameter("state", signOnPage);
        enter.addParameter("key", "ENTER");
        shown("COSGN00C", enter);
        SignedOnUser.signOn(enter, new SignedOnUser("USER0001", UserType.USER));
        String toMenu = navigation.transfer(enter, "COMEN01C", Handover.from("COSGN00C", FunctionKey.ENTER));
        assertEquals(arrived("COSGN00C", FunctionKey.ENTER), navigation.arrival(follow(enter, toMenu), "COMEN01C").orElseThrow());
    }

    /**
     * SET CDEMO-USRTYP-USER before a transfer: the user of the session becomes a regular user
     * with the same user id, in the same session. An administrator and a user of another type
     * are changed, a regular user is left as is, and with nobody signed on no session is started.
     */
    @Test
    void aUserBecomesARegularUserAndKeepsTheUserIdAndTheSession() {
        for (String type : new String[] {"A", "X", " "}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            SignedOnUser.signOn(request, new SignedOnUser("ADMIN001", UserType.of(type)));
            HttpSession session = request.getSession(false);
            session.setAttribute("kept", "x");

            SignedOnUser.becomeRegularUser(request);

            assertEquals(new SignedOnUser("ADMIN001", UserType.USER), SignedOnUser.of(request).orElseThrow(), "type '" + type + "'");
            assertSame(session, request.getSession(false), "the session is the same");
            assertEquals("x", session.getAttribute("kept"));
            String toMenu = navigation.transfer(request, "COMEN01C", Handover.from("COACTVWC", FunctionKey.F3));
            assertSame(session, request.getSession(false), "the transfer keeps the session");
            assertEquals(new Handover("COACTVWC", FunctionKey.F3, "", "", "", "", null, "COACTVW"),
                    navigation.arrival(follow(request, toMenu), "COMEN01C").orElseThrow(), "the hand-over is still this user's");
        }

        MockHttpServletRequest regular = signedOn();
        HttpSession session = regular.getSession(false);
        SignedOnUser before = SignedOnUser.of(regular).orElseThrow();
        SignedOnUser.becomeRegularUser(regular);
        assertSame(before, SignedOnUser.of(regular).orElseThrow(), "a regular user is left as is");
        assertSame(session, regular.getSession(false));

        MockHttpServletRequest nobody = new MockHttpServletRequest();
        SignedOnUser.becomeRegularUser(nobody);
        assertNull(nobody.getSession(false), "nobody is signed on and no session is started");
        MockHttpServletRequest unsigned = new MockHttpServletRequest();
        unsigned.getSession(true).setAttribute("left over", "x");
        SignedOnUser.becomeRegularUser(unsigned);
        assertEquals(Optional.empty(), SignedOnUser.of(unsigned), "a session without a user gets none");
    }

    /** F3 returns to the program that handed over, carrying what the screen hands back. */
    @Test
    void returnToCallerGoesBackToTheListThatSelected() {
        MockHttpServletRequest view = new MockHttpServletRequest();
        String redirect = navigation.returnToCaller(view, "COCRDLIC", "COMEN01C",
                Handover.from("COCRDSLC", FunctionKey.F3).withCard("00000000005", "4859452612877065"));
        assertTrue(redirect.startsWith("redirect:/cards?from="), redirect);
        Handover back = navigation.arrival(follow(view, redirect), "COCRDLIC").orElseThrow();
        assertEquals("COCRDSLC", back.fromProgram());
        assertEquals(FunctionKey.F3, back.key());
        assertEquals("4859452612877065", back.cardNumber());
    }

    /** Without a caller the return goes to the program the original names instead: the menu. */
    @Test
    void returnToCallerFallsBackWhenThereIsNoCaller() {
        assertEquals("redirect:/menu", navigation.returnToCaller(new MockHttpServletRequest(), "", "COMEN01C", null));
        assertEquals("redirect:/menu", navigation.returnToCaller(new MockHttpServletRequest(), "   ", "COMEN01C", null));
        assertEquals("redirect:/menu", navigation.returnToCaller(new MockHttpServletRequest(), null, "COMEN01C", null));
        assertEquals("redirect:/admin", navigation.returnToCaller(new MockHttpServletRequest(), "COADM01C", "COMEN01C", null));
    }

    /** A transfer to the sign-on program ends the session; what is handed over still arrives there. */
    @Test
    void transferToSignOnEndsTheSession() {
        MockHttpServletRequest menu = new MockHttpServletRequest();
        SignedOnUser.signOn(menu, new SignedOnUser("USER0001", UserType.USER));
        MockHttpSession signedOn = (MockHttpSession) menu.getSession(false);
        assertEquals("redirect:/signon", navigation.transfer(menu, "COSGN00C", null));
        assertTrue(signedOn.isInvalid());
        assertEquals(Optional.empty(), SignedOnUser.of(menu));

        MockHttpServletRequest list = new MockHttpServletRequest();
        SignedOnUser.signOn(list, new SignedOnUser("ADMIN001", UserType.ADMIN));
        String view = navigation.transfer(list, "COSGN00C", Handover.from("COUSR00C", FunctionKey.F3));
        assertEquals(Optional.empty(), SignedOnUser.of(list));
        assertEquals("COUSR00C", navigation.arrival(follow(list, view), "COSGN00C").orElseThrow().fromProgram());
    }

    /**
     * A program started with nobody signed on hands its own communication area to a program that
     * needs a sign-on: the session becomes that of a regular user without a user id, the
     * hand-over arrives, and transfers from there go on in the same session until one to the
     * sign-on program ends it.
     */
    @Test
    void aHandoverByNobodySignedOnStartsTheSessionOfARegularUserWithoutAUserId() {
        MockHttpServletRequest view = new MockHttpServletRequest();
        HttpSession before = view.getSession(true);
        before.setAttribute("left over", "x");

        String toMenu = navigation.returnToCaller(view, "", "COMEN01C", Handover.from("COACTVWC", FunctionKey.F3));

        assertTrue(toMenu.startsWith("redirect:/menu?from="), toMenu);
        SignedOnUser user = SignedOnUser.of(view).orElseThrow();
        assertEquals("", user.id());
        assertEquals('U', user.type().code());
        assertEquals(SignedOnUser.WITHOUT_USER_ID, user);
        assertNotSame(before, view.getSession(false), "the session is a new one");
        assertNull(view.getSession(false).getAttribute("left over"));

        MockHttpServletRequest menu = follow(view, toMenu);
        assertEquals(new Handover("COACTVWC", FunctionKey.F3, "", "", "", "", null, "COACTVW"), navigation.arrival(menu, "COMEN01C").orElseThrow());
        HttpSession session = menu.getSession(false);
        String toList = navigation.transfer(menu, "COTRN00C", Handover.from("COMEN01C", FunctionKey.ENTER));
        MockHttpServletRequest list = follow(menu, toList);
        assertEquals(session, list.getSession(false), "the session goes on");
        assertEquals(SignedOnUser.WITHOUT_USER_ID, SignedOnUser.of(list).orElseThrow());
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), navigation.arrival(list, "COTRN00C").orElseThrow());
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), navigation.arrival(list, "COBIL00C").orElseThrow(),
                "opening another screen directly, this user arrives as from the main menu");

        assertEquals("redirect:/signon", navigation.transfer(list, "COSGN00C", null));
        assertEquals(Optional.empty(), SignedOnUser.of(list));
    }

    /**
     * Nothing else starts a session: not a hand-over to a program that runs without a sign-on,
     * not a transfer that hands over nothing, not a transfer to the sign-on program. A user who
     * is signed on stays who they are.
     */
    @Test
    void noOtherTransferStartsASession() {
        MockHttpServletRequest list = new MockHttpServletRequest();
        navigation.transfer(list, "COCRDSLC", Handover.from("COCRDLIC", FunctionKey.ENTER).withCard("1", "2"));
        assertNull(list.getSession(false), "to a program that runs without a sign-on");

        MockHttpServletRequest bare = new MockHttpServletRequest();
        assertEquals("redirect:/menu", navigation.transfer(bare, "COMEN01C", null));
        assertEquals("redirect:/transactions", navigation.transfer(bare, "COTRN00C", null));
        assertNull(bare.getSession(false), "with nothing handed over");

        MockHttpServletRequest leaving = new MockHttpServletRequest();
        navigation.transfer(leaving, "COSGN00C", Handover.from("COCRDLIC", FunctionKey.F3));
        assertNull(leaving.getSession(false), "to the sign-on program");

        for (SignedOnUser user : new SignedOnUser[] {new SignedOnUser("USER0001", UserType.USER),
                new SignedOnUser("ADMIN001", UserType.ADMIN), new SignedOnUser("TYPEX001", UserType.of("X"))}) {
            MockHttpServletRequest view = new MockHttpServletRequest();
            SignedOnUser.signOn(view, user);
            HttpSession session = view.getSession(false);
            navigation.transfer(view, "COMEN01C", Handover.from("COACTVWC", FunctionKey.F3));
            assertEquals(user, SignedOnUser.of(view).orElseThrow());
            assertEquals(session, view.getSession(false), user.id() + " keeps the session");
        }
    }

    /** The address of a transfer is what its redirect leads to, with the same hand-over and the same end of the session. */
    @Test
    void theAddressOfATransferCarriesTheHandover() {
        MockHttpServletRequest start = new MockHttpServletRequest();
        String address = navigation.address(start, "COSGN00C", Handover.from("COTRN00C", FunctionKey.F3));
        assertTrue(address.startsWith("/signon?from="), address);
        assertEquals(arrived("COTRN00C", FunctionKey.F3),
                navigation.arrival(follow(start, "redirect:" + address), "COSGN00C").orElseThrow());
        assertNull(start.getSession(false), "a hand-over needs no session");
        assertEquals("/signon", navigation.address(new MockHttpServletRequest(), "COSGN00C", null));
        assertEquals("/menu", navigation.address(new MockHttpServletRequest(), "COMEN01C", null));

        MockHttpServletRequest signedOn = new MockHttpServletRequest();
        SignedOnUser.signOn(signedOn, new SignedOnUser("USER0001", UserType.USER));
        navigation.address(signedOn, "COSGN00C", null);
        assertEquals(Optional.empty(), SignedOnUser.of(signedOn), "the address of the sign-on program ends the session");
    }

    /** A program that is not a screen of the application has no route; asking for one is refused. */
    @Test
    void aProgramOutsideTheRouteTableHasNoRoute() {
        assertEquals(Optional.empty(), routes.find("COPAUS0C"));
        assertEquals(Optional.empty(), routes.find(null));
        assertEquals("/menu", routes.find("COMEN01C").orElseThrow().url());
        assertEquals("/menu", routes.find("COMEN01C  ").orElseThrow().url());
        assertThrows(IllegalArgumentException.class,
                () -> navigation.transfer(new MockHttpServletRequest(), "COPAUS0C", null));
    }

    /** Signing on replaces the session: what the browser held before sign-on is gone. */
    @Test
    void signOnStartsANewSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpSession before = request.getSession(true);
        before.setAttribute("left over", "x");
        SignedOnUser.signOn(request, new SignedOnUser("USER0001", UserType.USER));
        HttpSession after = request.getSession(false);
        assertNotSame(before, after);
        assertNull(after.getAttribute("left over"));
        assertEquals(new SignedOnUser("USER0001", UserType.USER), SignedOnUser.of(request).orElseThrow());
        SignedOnUser.signOff(request);
        assertEquals(Optional.empty(), SignedOnUser.of(request));
    }

    /**
     * The user type is the character on file, carried as it is: only A is an administrator and
     * only U is a regular user to a program that asks; every code but A works from the main menu.
     */
    @Test
    void userTypes() {
        assertEquals(UserType.ADMIN, UserType.of("A"));
        assertEquals(UserType.USER, UserType.of("U"));
        assertEquals('A', UserType.ADMIN.code());
        assertEquals('U', UserType.USER.code());
        assertEquals('X', UserType.of("X").code());
        assertEquals('a', UserType.of("a").code());
        assertEquals(' ', UserType.of(" ").code());
        assertEquals(' ', UserType.of(null).code());
        assertEquals(' ', UserType.of("").code());
        assertTrue(UserType.of("A").isAdmin());
        assertFalse(UserType.of("A").isUser());
        assertTrue(UserType.of("U").isUser());
        assertFalse(UserType.of("U").isAdmin());
        for (String other : new String[] {"X", "a", "u", " "}) {
            assertFalse(UserType.of(other).isAdmin(), other);
            assertFalse(UserType.of(other).isUser(), other);
            assertEquals("COMEN01C", UserType.of(other).menuScreen(), other);
        }
        assertEquals("COADM01C", UserType.ADMIN.menuScreen());
        assertEquals("COMEN01C", UserType.USER.menuScreen());
    }

    /** A user of a type that is neither A nor U arrives as from the main menu, and keeps the type in the session. */
    @Test
    void aUserOfAnotherTypeArrivesFromTheMainMenu() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        SignedOnUser.signOn(request, new SignedOnUser("TYPEX001", UserType.of("X")));
        assertEquals(arrived("COMEN01C", FunctionKey.ENTER), navigation.arrival(request, "COTRN00C").orElseThrow());
        assertEquals('X', SignedOnUser.of(request).orElseThrow().type().code());
    }
}
