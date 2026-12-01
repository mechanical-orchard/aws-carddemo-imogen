package carddemo.web.demo;

import carddemo.web.CarddemoWebApplication;
import carddemo.web.access.SignedOnUser;
import carddemo.web.access.UserType;
import carddemo.web.data.CardRepository;
import carddemo.web.data.FetchedRecord;
import carddemo.web.data.ReadResult;
import carddemo.web.data.SaveResult;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Routes;
import carddemo.web.records.CardRecord;
import carddemo.web.records.StoredDate;
import carddemo.web.screen.Field;
import carddemo.web.screen.FunctionKey;
import carddemo.web.screen.Message;
import carddemo.web.screen.ScreenPage;
import carddemo.web.screen.Screens;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * The application with a demonstration page added, for the tests of the shared layer only. The
 * page stands at the URL of Card Update and uses that screen's map, so that it has fields of
 * every kind: protected, hidden, right-justified, with an initial value. It fetches a card with
 * Enter, saves a new name with F5, counts the pages it has shown, and answers each key in a way a
 * test can see. F6 transfers to the page itself and sets none of the numbers of a hand-over. It
 * is not the Card Update screen and makes no claim to behave like it.
 *
 * <p>The address of every program that has no demonstration page answers as an address where
 * nothing stands, for every method, also when the application has a screen there: these tests
 * are about what stands in front of the screens and between them, and each screen has tests of
 * its own.
 *
 * <p>The class carries no component annotation on purpose: the application never finds it by
 * scanning, and only a test that names it as the application to start gets these pages.
 */
@Import(CarddemoWebApplication.class)
public class DemoApplication {

    static final String PROGRAM = "COCRDUPC";

    /** The program at whose URL the page stands that fails on input it did not expect. */
    static final String FRAGILE = "COCRDSLC";

    /** The administration program at whose URL the page stands that signs off on F3 and fails on F5. */
    static final String LEAVING = "COUSR03C";

    /** Data as a program sends it to the terminal without a map: blanks before, between and behind what it says. */
    static final String TERMINAL_DATA = "    COCRDUPC" + " ".repeat(50) + "A <B> & C  " + " ".repeat(61);

    /** What the demonstration page remembers between two requests: its page count and the card it fetched. */
    public record Shown(int pages, FetchedRecord card) {}

    @Bean
    RouterFunction<ServerResponse> demonstration(Screens screens, Routes routes, Navigation navigation, CardRepository cards) {
        String url = routes.of(PROGRAM).url();
        RouterFunctions.Builder pages = RouterFunctions.route()
                .GET(url, request -> page(request, screens, navigation, cards))
                .POST(url, request -> page(request, screens, navigation, cards))
                .GET(routes.of(FRAGILE).url(), request -> fragile(request, screens))
                .POST(routes.of(FRAGILE).url(), request -> fragile(request, screens))
                .GET(routes.of(LEAVING).url(), request -> leaving(request, screens, navigation, routes))
                .POST(routes.of(LEAVING).url(), request -> leaving(request, screens, navigation, routes))
                .GET(routes.signOn().url(), request -> signOn(request, screens, navigation, routes))
                .POST(routes.signOn().url(), request -> signOn(request, screens, navigation, routes))
                .GET("/demo/sign-on", request -> {
                    UserType type = UserType.of(request.param("type").orElse("U"));
                    SignedOnUser.signOn(request.servletRequest(), new SignedOnUser(request.param("user").orElse(""), type));
                    return ServerResponse.ok().body("signed on");
                })
                .GET("/demo/transfer", request -> redirect(navigation.transfer(request.servletRequest(),
                        request.param("to").orElseThrow(), request.param("card").map(card -> Handover
                                .from("COCRDLIC", FunctionKey.ENTER).withCard("00000000005", card)).orElse(null))))
                .GET("/demo/regular-user", request -> {
                    SignedOnUser.becomeRegularUser(request.servletRequest());
                    return ServerResponse.ok().body("a regular user");
                })
                .GET("/demo/text", request -> ServerResponse.ok().render("text", Map.of("text", Message.THANK_YOU)))
                .GET("/demo/terminal-data", request -> ServerResponse.ok().render("terminal-data", Map.of("text", TERMINAL_DATA)))
                .GET("/demo/failure", request -> {
                    throw new IllegalStateException("a failure nobody expected");
                });
        routes.all().forEach(route -> pages.route(RequestPredicates.path(route.url()), DemoApplication::nothingHere));
        return pages.build();
    }

    /** Answers as an address without a page does: status 404 and the application's error page. */
    private static ServerResponse nothingHere(ServerRequest request) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private static ServerResponse page(ServerRequest request, Screens screens, Navigation navigation, CardRepository cards) {
        HttpServletRequest http = request.servletRequest();
        DemoForm form = new DemoForm();
        ScreenPage page = screens.page(PROGRAM, http, form.fields());
        Map<String, Object> model = Map.of("page", page, "form", form);
        if (!page.isReceived()) {
            String how = "POST".equals(http.getMethod()) ? "STATE LOST" : navigation.arrival(http, PROGRAM)
                    .map(h -> h.fromProgram() + " " + h.cardNumber()).orElse("NO CONTEXT");
            form.info.show("PAGE 1 " + how);
            page.keep(new Shown(1, null));
            return ServerResponse.ok().render("demo", model);
        }
        if (page.key() == FunctionKey.F3) {
            return redirect(navigation.returnToCaller(http, "", "COMEN01C", Handover.from(PROGRAM, FunctionKey.F3)));
        }
        if (page.key() == FunctionKey.F6) {
            return redirect(navigation.transfer(http, PROGRAM, Handover.from(PROGRAM, FunctionKey.F6)));
        }
        Shown before = page.state(Shown.class).orElse(new Shown(0, null));
        FetchedRecord card = before.card();
        for (Field field : new Field[] {form.cardNumber, form.name, form.active, form.expiryMonth, form.expiryYear}) {
            field.show(field.typed());
        }
        switch (page.key()) {
            case ENTER -> card = enter(form, page, cards, card);
            case F5 -> card = save(form, page, cards, card);
            case F12 -> {
                form.account.unprotect();
                page.cursor(form.account).message(Message.info("Canceled"));
            }
            // a success the page states in its information line: the message line stays empty
            case F17 -> page.message(Message.success(""));
            default -> page.message(Message.INVALID_KEY);
        }
        String key = card != null ? card.key() : form.cardNumber.typed().strip();
        form.info.show("PAGE " + (before.pages() + 1) + " KEY " + page.key() + " CARD " + key);
        page.keep(new Shown(before.pages() + 1, card));
        return ServerResponse.ok().render("demo", model);
    }

    /**
     * A page written the way a screen must not be: it converts what it received without checking
     * it first. It is here so that the tests can show that hostile input sent back to a shown
     * page is caught, where the same input sent without a page is not even received.
     */
    private static ServerResponse fragile(ServerRequest request, Screens screens) {
        Field account = Field.input("ACCTSID", 11).initialCursor();
        Field info = Field.output("INFOMSG", 40);
        ScreenPage page = screens.page(FRAGILE, request.servletRequest(), List.of(account, info));
        if (page.isReceived()) {
            info.show("ACCOUNT " + Long.parseLong(account.typed().strip()));
        }
        return ServerResponse.ok().render("fragile", Map.of("page", page, "inputs", List.of(account), "info", info));
    }

    /**
     * A page for administrators whose F3 leaves the application, ending the session as the menus
     * do, and whose F5 fails. A check of the F5 arm that shares a session with an F3 sent before
     * never reaches it: it is here to show that the hostile-input check does.
     */
    private static ServerResponse leaving(ServerRequest request, Screens screens, Navigation navigation, Routes routes) {
        Field user = Field.input("USRIDIN", 8).initialCursor();
        Field info = Field.output("INFOMSG", 40);
        ScreenPage page = screens.page(LEAVING, request.servletRequest(), List.of(user, info));
        if (page.isReceived() && page.key() == FunctionKey.F3) {
            return redirect(navigation.transfer(request.servletRequest(), routes.signOn().program(), null));
        }
        if (page.isReceived() && page.key() == FunctionKey.F5) {
            throw new IllegalStateException("the save arm fails");
        }
        info.show(page.isReceived() ? "RECEIVED " + page.key() : "FIRST PAGE");
        return ServerResponse.ok().render("fragile", Map.of("page", page, "inputs", List.of(user), "info", info));
    }

    /**
     * A stand-in for the sign-on screen at the sign-on route, so that the tests can sign on the
     * way a user does: any user id with the password PASSWORD is signed on, as an administrator
     * when the id starts with ADMIN, and taken to the menu of its type. Its first page says in
     * the message line what it was handed, if anything. A sign-on it refuses leaves the password
     * it received in the hidden field, as a program does that sends its map again.
     */
    private static ServerResponse signOn(ServerRequest request, Screens screens, Navigation navigation, Routes routes) {
        HttpServletRequest http = request.servletRequest();
        String program = routes.signOn().program();
        Field userId = Field.input("USERID", 8).initialCursor();
        Field password = Field.input("PASSWD", 8).dark();
        Field info = Field.output("APPLID", 8);
        ScreenPage page = screens.page(program, http, List.of(userId, password, info));
        if (page.isReceived() && page.key() == FunctionKey.ENTER && password.typed().strip().equals("PASSWORD")
                && !Field.isBlank(userId.typed())) {
            String id = userId.typed().toUpperCase(Locale.ROOT);
            SignedOnUser user = new SignedOnUser(id, id.startsWith("ADMIN") ? UserType.ADMIN : UserType.USER);
            SignedOnUser.signOn(http, user);
            return redirect(navigation.transfer(http, user.type().menuScreen(), Handover.from(program, FunctionKey.ENTER)));
        }
        if (page.isReceived()) {
            userId.show(userId.typed());
            password.show(password.typed());
            page.message(Message.error("Wrong Password. Try again ..."));
        } else {
            navigation.arrival(http, program).ifPresent(
                    handed -> page.message(Message.info("HANDED OVER BY " + handed.fromProgram() + " WITH " + handed.key())));
        }
        return ServerResponse.ok().render("fragile", Map.of("page", page, "inputs", List.of(userId, password), "info", info));
    }

    /** Enter with a card number fetches the card; without one it checks the month that was typed. */
    private static FetchedRecord enter(DemoForm form, ScreenPage page, CardRepository cards, FetchedRecord fetched) {
        String number = form.cardNumber.typed();
        if (Field.isBlank(number)) {
            if (!Field.isBlank(form.expiryMonth.typed()) && !Field.isNumeric(form.expiryMonth.typed())) {
                form.expiryMonth.inError();
                page.cursor(form.expiryMonth).message(Message.error("Card expiry month must be numeric"));
            } else {
                page.message(Message.info("Details shown"));
            }
            return fetched;
        }
        ReadResult<CardRecord> read = cards.read(number);
        switch (read.status()) {
            case NORMAL -> {
                CardRecord card = read.record();
                form.account.show(card.getAccountId());
                form.name.show(card.getEmbossedName());
                form.active.show(card.getActiveStatus());
                form.expiryMonth.show(card.getExpirationDate().month());
                form.expiryYear.show(card.getExpirationDate().year());
                form.expiryDay.show(card.getExpirationDate().day());
                page.message(Message.info("Details of selected card shown above"));
                return cards.fetched(card);
            }
            case NOT_FOUND -> page.cursor(form.cardNumber).message(Message.error("Did not find cards for this search condition"));
            default -> page.message(Message.fileError("READ", "CARDDAT", read.result()));
        }
        return null;
    }

    /** F5 saves the name that was typed to the card that was fetched, if it is still what was shown. */
    private static FetchedRecord save(DemoForm form, ScreenPage page, CardRepository cards, FetchedRecord fetched) {
        String keyOnPage = form.cardNumber.typed();
        SaveResult<CardRecord> saved = cards.save(fetched, Field.isBlank(keyOnPage) && fetched != null ? fetched.key() : keyOnPage,
                (shown, now) -> shown.getEmbossedName().equals(now.getEmbossedName())
                        && shown.getExpirationDate().equals(now.getExpirationDate()),
                now -> {
                    if (!Field.isBlank(form.name.typed())) {
                        now.setEmbossedName(form.name.typed().toUpperCase(Locale.ROOT));
                    }
                    now.setExpirationDate(StoredDate.ofParts(now.getExpirationDate().year(),
                            Field.isBlank(form.expiryMonth.typed()) ? now.getExpirationDate().month()
                                    : form.expiryMonth.typed(), now.getExpirationDate().day()));
                    return now;
                });
        switch (saved.outcome()) {
            case DONE -> {
                for (Field field : new Field[] {form.cardNumber, form.name, form.active, form.expiryMonth, form.expiryYear}) {
                    field.protect();
                }
                form.confirmKeys.hidden(false);
                page.message(Message.success("Changes committed to database"));
                return null;
            }
            case NOTHING_FETCHED -> page.message(Message.error("No card was fetched for this page"));
            case KEY_DIFFERS -> page.message(Message.error("The card number is not the one that was fetched"));
            case CHANGED -> page.message(Message.error("Record changed by some one else. Please review"));
            case COULD_NOT_READ -> page.message(Message.error("Could not lock record for update"));
            case WRITE_FAILED -> page.message(Message.fileError("REWRITE", "CARDDAT", saved.file()));
        }
        return fetched;
    }

    /** Answers with the redirect a controller gets by returning the view name {@code redirect:<url>}. */
    private static ServerResponse redirect(String view) {
        return ServerResponse.status(HttpStatus.FOUND).location(URI.create(view.substring("redirect:".length()))).build();
    }
}
