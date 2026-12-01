package carddemo.journeys;

import carddemo.harness.contract.WebClient;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One tab of a browser on the application: it shows one page at a time, and a key pressed in
 * it posts the form of that page as the browser would, every input with the value the page
 * shows in it unless the user typed another, and then loads what the answer leads to. Tabs
 * opened from one another share their cookies, as the tabs of one browser do.
 */
final class Browser {

    private final WebClient client;
    private WebClient.Response page;

    Browser(String baseUrl) {
        this(new WebClient(baseUrl));
    }

    private Browser(WebClient client) {
        this.client = client;
    }

    /** Another tab of the same browser, showing nothing. */
    Browser newTab() {
        return new Browser(client);
    }

    /** A browser that holds no cookie but those given: what is left to someone who kept an old cookie. */
    static Browser withCookies(String baseUrl, Map<String, String> cookies) {
        WebClient client = new WebClient(baseUrl);
        client.cookies().putAll(cookies);
        return new Browser(client);
    }

    /** The cookies the browser holds now. */
    Map<String, String> cookies() {
        return Map.copyOf(client.cookies());
    }

    /** Asks for an address and loads what the answer leads to. */
    Browser open(String address) {
        page = followed(client.get(address));
        return this;
    }

    /** Asks for an address and stays on the answer itself, a redirect included. */
    WebClient.Response ask(String address) {
        return client.get(address);
    }

    /** Posts a form to an address without a page of it showing, and stays on the answer itself. */
    WebClient.Response post(String address, Map<String, String> form) {
        return client.send("POST", address, WebClient.encode(form));
    }

    /**
     * Presses a key on the page showing, after typing the given values into the inputs named:
     * the form of the page is posted with every input it has and the key.
     */
    Browser press(String key, String... namesAndValues) {
        Map<String, String> form = inputs();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            form.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        form.put("key", key);
        page = followed(client.send("POST", formAddress(), WebClient.encode(form)));
        return this;
    }

    /** The page showing. */
    WebClient.Response page() {
        return page;
    }

    /** The program whose screen is showing, or null when the page is not a screen. */
    String program() {
        return page.program();
    }

    /** What a field of the page showing holds, without the blanks behind it; null when the page has no such field. */
    String shown(String field) {
        String value = page.field(field);
        return value == null ? null : unescape(value).stripTrailing();
    }

    /** Every named input of the page showing with the value the page shows in it. */
    Map<String, String> inputs() {
        Map<String, String> shown = new LinkedHashMap<>();
        Matcher input = Pattern.compile("<input\\b[^>]*>").matcher(page.body());
        while (input.find()) {
            String name = attribute(input.group(), "name");
            if (name != null) {
                String value = attribute(input.group(), "value");
                shown.put(name, value == null ? "" : value);
            }
        }
        return shown;
    }

    private String formAddress() {
        Matcher form = Pattern.compile("<form\\b[^>]*>").matcher(page.body());
        if (!form.find()) {
            throw new IllegalStateException("the page showing has no form");
        }
        return attribute(form.group(), "action");
    }

    private WebClient.Response followed(WebClient.Response answer) {
        WebClient.Response next = answer;
        for (int hop = 0; hop < 5 && next.isRedirect(); hop++) {
            next = client.get(address(next.location()));
        }
        return next;
    }

    /** The path and query of a redirect's target, as the browser asks for it. */
    static String address(String location) {
        if (!location.startsWith("http")) {
            return location;
        }
        URI target = URI.create(location);
        return target.getRawPath() + (target.getRawQuery() == null ? "" : "?" + target.getRawQuery());
    }

    private static String attribute(String tag, String name) {
        Matcher m = Pattern.compile("(?<![\\w-])" + name + "\\s*=\\s*\"([^\"]*)\"").matcher(tag);
        return m.find() ? unescape(m.group(1)) : null;
    }

    private static String unescape(String text) {
        return text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
                .replace("&amp;", "&");
    }
}
