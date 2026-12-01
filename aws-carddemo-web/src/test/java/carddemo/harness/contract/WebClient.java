package carddemo.harness.contract;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small HTTP client for tests that talk to the application the way a browser's network layer
 * does: it keeps cookies, never follows redirects by itself, and can post a form.
 */
public final class WebClient {

    /** One response. */
    public record Response(int status, Map<String, List<String>> headers, String body) {

        public String location() {
            return headers.getOrDefault("location", List.of("")).get(0);
        }

        public boolean isRedirect() {
            return status >= 300 && status < 400;
        }

        /** The text of the element carrying {@code data-field="name"}, or null when absent. */
        public String field(String name) {
            Matcher tag = Pattern.compile("<(\\w+)\\b[^>]*data-field=\"" + Pattern.quote(name) + "\"[^>]*>([^<]*)")
                    .matcher(body);
            if (!tag.find()) {
                return null;
            }
            Matcher value = Pattern.compile("\\bvalue=\"([^\"]*)\"").matcher(tag.group(0));
            boolean input = List.of("input", "select", "textarea").contains(tag.group(1).toLowerCase());
            return input ? (value.find() ? value.group(1) : "") : tag.group(2).strip();
        }

        /** The program whose screen this page shows, or null when it is not a screen. */
        public String program() {
            return field("PGMNAME");
        }
    }

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(10)).build();
    private final Map<String, String> cookies = new LinkedHashMap<>();

    public WebClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public Map<String, String> cookies() {
        return cookies;
    }

    public Response get(String path) {
        return send("GET", path, null);
    }

    /** Posts a form. Hidden inputs of the page currently at {@code path} (tokens) are sent along. */
    public Response post(String path, Map<String, String> form) {
        Map<String, String> all = new LinkedHashMap<>();
        Response page = get(path);
        if (page.status() == 200) {
            Matcher hidden = Pattern.compile("<input\\b[^>]*type=\"hidden\"[^>]*>").matcher(page.body());
            while (hidden.find()) {
                Matcher n = Pattern.compile("\\bname=\"([^\"]*)\"").matcher(hidden.group());
                Matcher v = Pattern.compile("\\bvalue=\"([^\"]*)\"").matcher(hidden.group());
                if (n.find()) {
                    all.put(n.group(1), v.find() ? v.group(1) : "");
                }
            }
        }
        all.putAll(form);
        return send("POST", path, encode(all));
    }

    /** Sends a request with a form body (or none) and no page fetch beforehand. */
    public Response send(String method, String path, String formBody) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(30));
            if (!cookies.isEmpty()) {
                StringBuilder c = new StringBuilder();
                cookies.forEach((k, v) -> c.append(c.isEmpty() ? "" : "; ").append(k).append('=').append(v));
                b.header("Cookie", c.toString());
            }
            if (formBody != null) {
                b.header("Content-Type", "application/x-www-form-urlencoded");
                b.method(method, HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8));
            } else {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            for (String set : r.headers().allValues("set-cookie")) {
                String pair = set.split(";", 2)[0];
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    String value = pair.substring(eq + 1);
                    if (value.isEmpty() || set.toLowerCase().contains("max-age=0")) {
                        cookies.remove(pair.substring(0, eq));
                    } else {
                        cookies.put(pair.substring(0, eq), value);
                    }
                }
            }
            return new Response(r.statusCode(), r.headers().map(), r.body() == null ? "" : r.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (Exception e) {
            throw new IllegalStateException(method + " " + path + " failed: " + e, e);
        }
    }

    /** Follows redirects from a response, at most five times. */
    public Response follow(Response r) {
        for (int i = 0; i < 5 && r.isRedirect(); i++) {
            String loc = r.location();
            r = get(loc.startsWith("http") ? URI.create(loc).getRawPath() : loc);
        }
        return r;
    }

    public static String encode(Map<String, String> form) {
        StringBuilder sb = new StringBuilder();
        form.forEach((k, v) -> sb.append(sb.isEmpty() ? "" : "&").append(URLEncoder.encode(k, StandardCharsets.UTF_8))
                .append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8)));
        return sb.toString();
    }
}
