package carddemo.cardlisting;

import carddemo.programs.RunResult;
import java.util.List;

/**
 * One run of CBACT02C, which lists the card file: its return code and the lines it printed, with
 * the card lines picked out of them.
 *
 * <p>A card line is the card's 150-character record as stored: card number in characters 1 to 16,
 * account number in 17 to 27, security code in 28 to 30, then the embossed name, the expiry date,
 * the active status and 59 unused characters.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines every line the program printed, in order
 */
record CardListingRun(int returnCode, List<String> printedLines) {

  /** The first line of every run. */
  static final String START = "START OF EXECUTION OF PROGRAM CBACT02C";

  /** The last line of a run that read the whole card file. */
  static final String END = "END OF EXECUTION OF PROGRAM CBACT02C";

  /** Printed when the card file cannot be opened. */
  static final String ERROR_OPENING = "ERROR OPENING CARDFILE";

  /** Printed just before the run is canceled. */
  static final String ABENDING = "ABENDING PROGRAM";

  static CardListingRun of(RunResult result) {
    return new CardListingRun(result.returnCode(), result.printedLines());
  }

  /** The lines printed between the start line and the end line, in order: one per card. */
  List<String> cardLines() {
    int start = printedLines.indexOf(START);
    int end = printedLines.lastIndexOf(END);
    if (start < 0 || end < start) {
      throw new IllegalStateException(
          "the run did not print the start line and then the end line: " + printedLines);
    }
    return printedLines.subList(start + 1, end);
  }

  /** The card line at the given position, counting from 1. */
  String cardLine(int position) {
    List<String> lines = cardLines();
    if (position < 1 || position > lines.size()) {
      throw new IllegalStateException(
          "no card line " + position + "; the run printed " + lines.size() + " card lines");
    }
    return lines.get(position - 1);
  }

  /** The card numbers of the card lines, in the order printed. */
  List<String> cardNumbers() {
    return cardLines().stream().map(line -> line.substring(0, Math.min(16, line.length()))).toList();
  }

  /** The line printed for the card with this card number. */
  String cardLineFor(String cardNumber) {
    List<String> found = cardLines().stream().filter(line -> line.startsWith(cardNumber)).toList();
    if (found.size() != 1) {
      throw new IllegalStateException(
          found.size() + " card lines for card " + cardNumber + "; card numbers printed: " + cardNumbers());
    }
    return found.get(0);
  }

  /** The security code as printed on this card's line: characters 28 to 30. */
  String printedSecurityCode(String cardNumber) {
    String line = cardLineFor(cardNumber);
    if (line.length() < 30) {
      throw new IllegalStateException("the line for card " + cardNumber + " is too short: " + line);
    }
    return line.substring(27, 30);
  }
}
