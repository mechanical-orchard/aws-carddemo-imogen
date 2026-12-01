package carddemo.programs;

import java.util.List;
import java.util.Map;

/**
 * What one run of a program left behind, as plain values: its return code, what it printed, and
 * the records of each file the test asked to see. The same shape describes a run of the original
 * COBOL program and a run of the Java, so one set of checks can be applied to both.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines printed to standard output, in order
 * @param errorOutput whatever was printed to standard error
 * @param files the records of each file the test asked to see, by the file's name in the program
 *     (for example {@code TRANSACT}); a file that does not exist after the run has no entry
 */
public record RunResult(
    int returnCode, List<String> printedLines, String errorOutput, Map<String, List<byte[]>> files) {

  /** Whether the file exists after the run (and the test asked to see it). */
  public boolean has(String file) {
    return files.containsKey(file);
  }

  /** The file's records after the run, in order; none when the file does not exist. */
  public List<byte[]> records(String file) {
    return files.getOrDefault(file, List.of());
  }
}
