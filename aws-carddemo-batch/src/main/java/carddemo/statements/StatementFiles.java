package carddemo.statements;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import com.mechanicalorchard.imogen.data.flatfile.FlatFile;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.List;
import java.util.function.Function;

/**
 * The two files the statements are written to: the text statements and the HTML statements, one
 * line to a space-padded EBCDIC record.
 */
final class StatementFiles {

  static final NameRef<FlatFile> TEXT = NameRef.of("STMTFILE", FlatFile.class);
  static final NameRef<FlatFile> HTML = NameRef.of("HTMLFILE", FlatFile.class);

  /** A text statement record holds one line. */
  static final int TEXT_RECORD_LENGTH = TextStatement.LINE_WIDTH;
  /** An HTML statement record holds one line of markup, padded to this length. */
  static final int HTML_RECORD_LENGTH = 100;

  // Each encoder pads a line with EBCDIC spaces to the record's length, or cuts it to that length.
  private static final Function<String, byte[]> TEXT_RECORD = Ebcdic.encode(TEXT_RECORD_LENGTH);
  private static final Function<String, byte[]> HTML_RECORD = Ebcdic.encode(HTML_RECORD_LENGTH);

  private final FlatFile text;
  private final FlatFile html;

  private StatementFiles(FlatFile text, FlatFile html) {
    this.text = text;
    this.html = html;
  }

  /** Opens the text statement file, then the HTML statement file. */
  static StatementFiles open(ProgramContext context) {
    // These opens are not guarded: a failure here ends the step as an unexpected error, without
    // the report the input files' opens print.
    FlatFile text = context.resolve(TEXT);
    FlatFile html = context.resolve(HTML);
    return new StatementFiles(text, html);
  }

  /** Writes one line to the text statement file. */
  void writeText(String line) {
    text.writeRecord(line, TEXT_RECORD);
  }

  /** Writes the lines to the text statement file, in order. */
  void writeText(List<String> lines) {
    lines.forEach(this::writeText);
  }

  /** Writes the lines to the HTML statement file, in order. */
  void writeHtml(List<String> lines) {
    lines.forEach(line -> html.writeRecord(line, HTML_RECORD));
  }
}
