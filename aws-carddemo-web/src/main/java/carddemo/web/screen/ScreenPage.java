package carddemo.web.screen;

import carddemo.web.navigation.Route;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One request to a screen and the page shown in response. Obtained from {@link Screens#page} with
 * the fields of the screen's form; the controller puts it in the model as {@code page}.
 *
 * <p>It tells whether the request brought back a page of this screen ({@link #isReceived()}), with
 * which key ({@link #key()}) and with what state ({@link #state}); the fields then hold what the
 * user typed. For the response it carries the header every screen has, the message line, the cursor
 * and the state the next request will bring back ({@link #keep}).
 *
 * <p>The date and time in the header are those of the moment the page is rendered, after every
 * file the request read or wrote, and both come from one reading of the clock. The original fills
 * its header last as well, and the screens are compared with it.
 */
public final class ScreenPage {

    private static final DateTimeFormatter HEADER_DATE = DateTimeFormatter.ofPattern("MM/dd/yy");
    private static final DateTimeFormatter HEADER_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** What a page takes from the request it responds to and from the application around it. */
    interface Exchange {

        /** True when the request brought back a page of this screen made for this user. */
        boolean received();

        /** The key of the request. */
        FunctionKey key();

        /** The state the page that came back was given, read as the type, or empty when it had none. */
        Optional<?> state(Class<?> type);

        /** The sealed form of what the response page sends back: the state kept and what the page must remember. */
        String seal(ScreenPage page, Object kept);

        /** The application's clock, read now. */
        LocalDateTime now();
    }

    private final Route route;
    private final List<Field> fields;
    private final Exchange exchange;
    private LocalDateTime sent;
    private Field cursor;
    private Message message;
    private Object kept;
    private String sealed;

    ScreenPage(Route route, List<Field> fields, Exchange exchange) {
        this.route = route;
        this.fields = List.copyOf(fields);
        this.exchange = exchange;
    }

    /**
     * True when the request brought back a page this application made for this screen and this user.
     * False for the first display, and also for a request whose page state is missing, altered, or
     * from before a restart: then every field is empty, there is no state, and the screen shows its
     * first page again.
     */
    public boolean isReceived() {
        return exchange.received();
    }

    /**
     * The key the page was sent back with. A page sent back with a value that is not a key, or with none,
     * is {@link FunctionKey#UNKNOWN}; a request that only opens the address is Enter ({@link
     * FunctionKey#of}). With Clear, PA1 and PA2 the page brought back no field ({@link
     * FunctionKey#bringsBackNoFields()}).
     */
    public FunctionKey key() {
        return exchange.key();
    }

    /** The state the page that came back was given with {@link #keep}, or empty when it had none. */
    public <T> Optional<T> state(Class<T> type) {
        return exchange.state(type).map(type::cast);
    }

    /**
     * What this conversation must remember until the page comes back: a record class of the screen.
     * It travels in the page, sealed. A list keeps the rows it shows in it ({@link ShownRows}), a
     * screen that edits a record the record it fetched ({@link carddemo.web.data.FetchedRecord}).
     */
    public ScreenPage keep(Object state) {
        this.kept = state;
        return this;
    }

    /** Places the cursor in a field of the response page. */
    public ScreenPage cursor(Field field) {
        this.cursor = field;
        return this;
    }

    /**
     * Sets the message line. A blank text shows nothing and has no kind, except a success without a
     * text ({@code Message.success("")}): the empty line is then marked as a success.
     */
    public ScreenPage message(Message message) {
        this.message = message;
        return this;
    }

    /** The eight-character program name the header shows. */
    public String getProgram() {
        return route.program();
    }

    /** The four-character transaction id the header shows. */
    public String getTransaction() {
        return route.transaction();
    }

    /** The first title line of the header. */
    public String getTitleLine1() {
        return "AWS Mainframe Modernization";
    }

    /** The second title line of the header. */
    public String getTitleLine2() {
        return "CardDemo";
    }

    /** The date the header shows, as {@code MM/DD/YY}. */
    public String getDate() {
        return sent().format(HEADER_DATE);
    }

    /** The time the header shows, as {@code HH:MM:SS}. */
    public String getTime() {
        return sent().format(HEADER_TIME);
    }

    /** The one reading of the clock the header shows, taken when the header is first asked for. */
    private LocalDateTime sent() {
        if (sent == null) {
            sent = exchange.now();
        }
        return sent;
    }

    /** The URL the page posts to. */
    public String getUrl() {
        return route.url();
    }

    /** The four header captions of the screen: transaction, date, program, time. */
    public List<String> getCaptions() {
        return route.captions();
    }

    /** The key legend of the screen's last line, or empty when the screen makes the legend a field. */
    public String getLegend() {
        return route.legend();
    }

    /** The keys the screen uses, each a button on the page. */
    public List<Route.Key> getKeys() {
        return route.keys();
    }

    /**
     * Every other key that has a button: Enter and the function keys the screen does not use and
     * treats as invalid keys. Clear, PA1 and PA2 have no button on any page.
     */
    public List<FunctionKey> getOtherKeys() {
        Set<FunctionKey> other = EnumSet.allOf(FunctionKey.class);
        other.remove(FunctionKey.UNKNOWN);
        other.removeIf(FunctionKey::bringsBackNoFields);
        route.keys().forEach(k -> other.remove(k.key()));
        return new ArrayList<>(other);
    }

    /**
     * The message line, or null when it says nothing: no message was set, or a blank one. A success
     * without a text is still a message: the account and card updates confirm a save elsewhere on the
     * page and leave the line empty, and the line then still carries its kind.
     */
    public Message getMessage() {
        if (message == null || message.text().isBlank() && message.kind() != Message.Kind.SUCCESS) {
            return null;
        }
        return message;
    }

    /** The sealed state for the hidden {@code state} field, made when the page is rendered. */
    public String getState() {
        if (sealed == null) {
            sealed = exchange.seal(this, kept);
        }
        return sealed;
    }

    /** The names of the fields that can be typed into on the response page. */
    List<String> editable() {
        return fields.stream().filter(f -> !f.isProtected()).map(Field::getName).toList();
    }

    /**
     * What each hidden field the user can type into holds on the response page, by field name: the
     * content the page does not carry, which an untouched field delivers when the page comes back.
     */
    Map<String, String> held() {
        Map<String, String> held = new LinkedHashMap<>();
        for (Field f : fields) {
            if (f.isHidden() && !f.isProtected()) {
                held.put(f.getName(), f.held());
            }
        }
        return held;
    }

    /**
     * What each displayed right-justified field the user can type into delivers when it is not
     * touched, by field name, where the text in its element does not say it ({@link
     * Field#typed()}): the content with its trailing blanks.
     */
    Map<String, String> sentUntouched() {
        Map<String, String> sent = new LinkedHashMap<>();
        for (Field f : fields) {
            if (!f.isHidden() && !f.isProtected() && !f.sentUntouched().isEmpty()) {
                sent.put(f.getName(), f.sentUntouched());
            }
        }
        return sent;
    }

    /**
     * The field the cursor is in: the one the screen named when the user can type into it, else the
     * field declared as the cursor's starting place, else the first field the user can type into;
     * null when there is none.
     */
    Field cursorField() {
        Field first = null;
        Field byMap = null;
        for (Field f : fields) {
            if (f.isProtected()) {
                continue;
            }
            if (f == cursor) {
                return f;
            }
            first = first == null ? f : first;
            byMap = byMap == null && f.isInitialCursor() ? f : byMap;
        }
        return byMap != null ? byMap : first;
    }
}
