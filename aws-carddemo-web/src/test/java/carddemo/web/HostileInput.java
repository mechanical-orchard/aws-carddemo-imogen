package carddemo.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carddemo.harness.contract.WebClient;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

/**
 * Sends hostile input as answers to a page a screen really showed, for the tests of any screen.
 * A request without the state of a shown page is not received by the screen at all, so sending
 * raw bodies proves nothing about what the screen does with input. Here every payload is the
 * answer to a page of the screen, with that page's state, in the session the page was shown in.
 *
 * <p>Every payload gets a conversation of its own: the session is started, signed on where the
 * screen needs it, and walked to the page anew, and only then is the payload sent. A payload
 * can therefore not spoil the next one: a key that leaves the application ends its own session
 * and no other, and a key that changes the page changes its own page. Before each payload the
 * page is checked to be the screen's, so each payload is known to reach the screen.
 *
 * <p>For each key and each kind of text, every named field of the page is set to the text, also
 * the fields the page protects. Call it for each kind of page a screen shows: the first page, a
 * page with a record fetched, a page waiting for confirmation, a page after a save.
 */
public final class HostileInput {

    private static final List<String> KEYS =
            List.of("ENTER", "F3", "F4", "F5", "F7", "F8", "F12", "F24", "F99", "<script>", "");

    private static final Map<String, String> TEXTS = texts();

    private HostileInput() {}

    /**
     * A page shown in a conversation.
     *
     * @param client the client that holds the session of the conversation
     * @param page the page shown last
     */
    public record Shown(WebClient client, WebClient.Response page) {

        /**
         * Sends the page back as a browser would: every field as the page shows it, with what was
         * typed over it, the page's state and the key. The next page of the conversation is the
         * answer, redirects followed.
         */
        public Shown answer(String url, String key, Map<String, String> typed) {
            Map<String, String> form = inputs(page);
            form.putAll(typed);
            form.put("key", key);
            return new Shown(client, client.follow(client.send("POST", url, WebClient.encode(form))));
        }
    }

    private static Map<String, String> texts() {
        Map<String, String> texts = new LinkedHashMap<>();
        texts.put("nothing", "");
        texts.put("blanks", "   ");
        texts.put("a letter", "A");
        texts.put("a digit", "1");
        texts.put("negative and decimal", "-1.5");
        texts.put("over-long digits", "9".repeat(5000));
        texts.put("letters and symbols", "A!@#$%^&*()-+=<>\"'");
        texts.put("characters outside Latin-1", "\u65e5\u672c\u8a9e \u03a9 \u20ac \ud83d\ude00");
        texts.put("accented characters", "\u00e9\u00fc\u00f1");
        texts.put("control characters", "a\u0000b\u0007\r\n");
        return texts;
    }

    /**
     * A conversation that starts anew each time it is asked for: a new session, signed on through
     * the sign-on screen as the user, then the page at {@code url}. Fails when the sign-on screen
     * does not take the user on.
     */
    public static Supplier<Shown> signedOn(String baseUrl, String user, String password, String url) {
        return () -> {
            WebClient client = new WebClient(baseUrl);
            WebClient.Response taken = client.post(signOnUrl(), Map.of("key", "ENTER", "USERID", user, "PASSWD", password));
            assertTrue(taken.isRedirect(), "the sign-on screen did not take " + user + " on (status " + taken.status() + ")");
            return new Shown(client, client.follow(client.get(url)));
        };
    }

    /** A conversation that starts anew each time it is asked for, without signing on: a new session and the page at {@code url}. */
    public static Supplier<Shown> anonymous(String baseUrl, String url) {
        return () -> {
            WebClient client = new WebClient(baseUrl);
            return new Shown(client, client.follow(client.get(url)));
        };
    }

    /** Fails with every payload that did not get a page of the application. */
    public static void assertEveryAnswerGetsAPage(String program, String url, Supplier<Shown> conversation) {
        assertEquals(List.of(), problems(program, url, conversation), "hostile answers to the page of " + program + " at " + url);
    }

    /**
     * The payloads that did not get a page of the application: a status of 500 or above, the
     * framework's default error page, or a body that is no page. Empty when all did.
     *
     * @param program the program whose page the conversation must show before each payload
     * @param url where the page is sent back to
     * @param conversation walks a conversation of its own to the page; asked once for each payload
     */
    public static List<String> problems(String program, String url, Supplier<Shown> conversation) {
        List<String> problems = new ArrayList<>();
        for (String key : KEYS) {
            for (Map.Entry<String, String> text : TEXTS.entrySet()) {
                String what = text.getKey() + " with key '" + key + "'";
                Shown shown = conversation.get();
                Map<String, String> form = inputs(shown.page());
                if (shown.page().status() != 200 || !program.equals(shown.page().program())
                        || form.getOrDefault("state", "").isEmpty()) {
                    return List.of("before " + what + " the page of " + program + " was not shown (status "
                            + shown.page().status() + ", page of " + shown.page().program()
                            + "), so nothing sent back would be received");
                }
                form.replaceAll((name, value) -> name.equals("state") ? value : text.getValue());
                form.put("NOSUCHFIELD", text.getValue());
                form.put("key", key);
                WebClient.Response answer = shown.client().send("POST", url, WebClient.encode(form));
                if (answer.status() >= 500) {
                    problems.add(what + " -> " + answer.status());
                } else if (answer.body().contains("Whitelabel Error Page")) {
                    problems.add(what + " -> the framework's default error page (" + answer.status() + ")");
                } else if (!answer.isRedirect() && !answer.body().toLowerCase().contains("<html")) {
                    problems.add(what + " -> no page (" + answer.status() + ")");
                }
            }
        }
        return problems;
    }

    /** Every named input of a page with the value the page shows, the hidden state included. */
    private static Map<String, String> inputs(WebClient.Response page) {
        Map<String, String> shown = new LinkedHashMap<>();
        Matcher input = Pattern.compile("<(?:input|select|textarea)\\b([^>]*)>").matcher(page.body());
        while (input.find()) {
            Matcher name = Pattern.compile("\\bname=\"([^\"]*)\"").matcher(input.group(1));
            Matcher value = Pattern.compile("\\bvalue=\"([^\"]*)\"").matcher(input.group(1));
            if (name.find()) {
                shown.put(name.group(1), value.find() ? value.group(1).replace("&quot;", "\"").replace("&lt;", "<")
                        .replace("&gt;", ">").replace("&#39;", "'").replace("&amp;", "&") : "");
            }
        }
        return shown;
    }

    @SuppressWarnings("unchecked")
    private static String signOnUrl() {
        try (InputStream in = HostileInput.class.getResourceAsStream("/harness/routes.json")) {
            Map<String, Object> table = (Map<String, Object>) new Yaml().load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return (String) table.get("root");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
