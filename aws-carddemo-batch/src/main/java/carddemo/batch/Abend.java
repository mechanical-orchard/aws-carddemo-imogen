package carddemo.batch;

import com.mechanicalorchard.imogen.runtime.AbendException;
import java.util.concurrent.Callable;

/**
 * How a batch program stops on an error it cannot go on from. An abend, short for abnormal end,
 * ends the step at once with an abend code, which decides the step's return code. A job names each
 * reason it stops as a {@link Stop} and guards a file operation with {@link #callOrAbend} or
 * {@link #runOrAbend}.
 */
public final class Abend {

  /** The abend code most programs stop with, whatever the error. */
  public static final int ERROR_CODE = 999;

  /** Abend code 0, which a program stops with when it names no code of its own. */
  public static final int NO_CODE = 0;

  /**
   * The return code a utility step ends with when the copy or sort it stands for fails, unless the
   * step names another.
   */
  public static final int FAILED_UTILITY_RETURN_CODE = 12;

  private Abend() {}

  /** A file operation that gives back nothing, such as a write; it may fail with any exception. */
  @FunctionalInterface
  public interface FileAction {
    void run() throws Exception;
  }

  /**
   * Ends a step that tells the operator nothing with the return code given. Nothing is printed;
   * the exception, which the caller throws, carries the message.
   */
  public static AbendException withReturnCode(int returnCode, String exceptionMessage) {
    return new AbendException(exceptionMessage, returnCode);
  }

  /**
   * Runs a file operation and returns its result. If the operation fails in any way, the reason
   * reports and the program ends as the reason says; nothing is written before that. The step
   * ends with the reason's return code and message.
   */
  public static <T> T callOrAbend(Stop reason, Callable<T> operation) throws AbendException {
    try {
      return operation.call();
    } catch (Exception failure) {
      // The file library fails with unchecked and undeclared checked exceptions as well as its own,
      // and any of them stops the run.
      throw reason.reportAndAbend();
    }
  }

  /** Runs a file operation that gives back nothing; on any failure, stops as the reason says. */
  public static void runOrAbend(Stop reason, FileAction action) throws AbendException {
    callOrAbend(reason, () -> {
      action.run();
      return null;
    });
  }

  /** Abend code 0 leaves return code 1; any other code leaves its low eight bits, so 999, 231. */
  static int returnCodeAfter(int abendCode) {
    return abendCode == 0 ? 1 : abendCode & 0xFF;
  }
}
