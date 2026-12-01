package carddemo.web.navigation;

import carddemo.web.screen.FunctionKey;
import java.util.List;

/**
 * One line of the route table: a screen, its URL, and what the shared layout shows for it.
 *
 * @param program the eight-character program name of the original, for example {@code COSGN00C};
 *     the header shows it and screens name each other by it
 * @param transaction the four-character transaction id the header shows
 * @param url the URL of the screen
 * @param access who may reach it
 * @param startHandsOver what happens when the screen is opened with nobody signed on: true when
 *     the sign-on screen is told which screen was asked for and with which key, and responds to that
 *     key; false when the sign-on screen is shown as if opened directly
 * @param lastMapset the mapset name the account and card screens put in every hand-over they
 *     make ({@link Handover#lastMapset}); empty for a screen that passes on the name it was handed
 * @param captions the four header captions of the screen, in the order transaction, date, program, time
 * @param legend the key legend on the last line of the screen, or empty when the screen makes it a field
 * @param keys the keys the screen uses, each a button on the page
 */
public record Route(String program, String transaction, String url, Access access, boolean startHandsOver,
        String lastMapset, List<String> captions, String legend, List<Key> keys) {

    /**
     * A key the screen uses.
     *
     * @param key the key
     * @param label what the screen's key legend says the key does, or empty when the legend does not name it
     */
    public record Key(FunctionKey key, String label) {}
}
