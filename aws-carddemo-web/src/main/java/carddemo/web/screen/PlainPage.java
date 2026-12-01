package carddemo.web.screen;

import org.springframework.ui.Model;

/**
 * The two pages that are not a screen with fields: a text or raw data shown as the last thing
 * before the conversation ends. Such a page carries nothing to send back.
 */
public final class PlainPage {

    private PlainPage() {}

    /**
     * A page of plain text: the sign-off text, or the text of a screen that came back in a state it
     * does not know.
     *
     * @return the view to render
     */
    public static String text(Model model, String text) {
        model.addAttribute("text", text);
        return "text";
    }

    /**
     * A page of data shown exactly as it is, every blank kept: the report of an abnormal end.
     *
     * @return the view to render
     */
    public static String rawData(Model model, String data) {
        model.addAttribute("text", data);
        return "terminal-data";
    }
}
