package carddemo.web.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The fields of a menu screen, apart from the header and message line every screen has. The main
 * menu and the administration menu have the same ones: twelve option lines, of which the menu
 * fills as many as it has options, and the one field the user types an option number into.
 */
public final class MenuForm {

    /** The twelve option lines, top to bottom. */
    public final List<Field> optionLines = IntStream.rangeClosed(1, 12)
            .mapToObj(line -> Field.output(String.format(Locale.ROOT, "OPTN%03d", line), 40))
            .toList();

    public final Field option = Field.input("OPTION", 2).rightJustified().initialCursor();

    /** Every field, in screen order. */
    public List<Field> fields() {
        List<Field> fields = new ArrayList<>(optionLines);
        fields.add(option);
        return fields;
    }

    /**
     * Shows one option on its line: the number in two digits, a period, a space and the name.
     *
     * @param number the number the option is chosen by, which is also its line
     * @param name what the option line says
     */
    public void showOption(int number, String name) {
        optionLines.get(number - 1).show(String.format(Locale.ROOT, "%02d. %s", number, name));
    }

    /**
     * The option number as typed, made two characters: trailing spaces are dropped, what remains is
     * moved to the right, and every space is replaced by a zero, so {@code 1} and {@code " 1"} both
     * give {@code 01}. Letters, marks and an empty field pass through as they are; the menu rejects
     * them afterwards.
     */
    public String optionNumber() {
        String received = option.typed();
        int end = received.length();
        while (end > 1 && received.charAt(end - 1) == ' ') {
            end--;
        }
        String rightJustified = " ".repeat(received.length() - end) + received.substring(0, end);
        return rightJustified.replace(' ', '0');
    }
}
