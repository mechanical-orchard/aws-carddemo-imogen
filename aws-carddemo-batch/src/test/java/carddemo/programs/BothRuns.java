package carddemo.programs;

import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.verify.sdk.api.Console;
import com.mechanicalorchard.imogen.verify.sdk.api.Coverage;
import com.mechanicalorchard.imogen.verify.sdk.api.Equivalence;
import com.mechanicalorchard.imogen.verify.sdk.api.Evidence;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.api.Exited;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsChanged;
import com.mechanicalorchard.imogen.verify.sdk.api.RecordsContent;
import com.mechanicalorchard.imogen.verify.sdk.java.JavaBlackBoxExecutor;
import com.mechanicalorchard.imogen.verify.sdk.mobuild.bundle.MobuildBundle;
import com.mechanicalorchard.imogen.verify.sdk.mocobc.MocobcBatchExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.TestInfo;

/**
 * Runs one test case twice from the same inputs, once on the original COBOL program and once on
 * the Java, and holds the two results.
 *
 * <p>A test uses it in three steps:
 *
 * <pre>{@code
 * BothRuns runs = BothRuns.run("CBACT04C", InterestPosting::new, plan, tmp, info);
 * runs.eachShows(InterestRun::of, (run, check) -> {
 *   check.assertThat(run.returnCode()).as(A3).isZero();
 * });
 * runs.outputsMatch(same -> same.exitCodes().console());
 * }</pre>
 *
 * <p>{@link #eachShows} applies the test's expected figures to the original's results and then to
 * the Java's, so every figure written in a test is confirmed against the original each time the
 * test runs. {@link #outputsMatch} then compares the two runs byte for byte.
 *
 * <p>Where a requirement was changed after the Java replaced the original, the two runs differ on
 * purpose. {@link #javaShows} applies the changed requirement's expected figures to the Java alone,
 * and {@link #originalShows} states what the original still does.
 *
 * <p>With {@code -Dcarddemo.oracle=skip} the oracle is not run: the expected figures are
 * applied to the Java alone, and {@link #originalShows} and {@link #outputsMatch} do nothing.
 */
public final class BothRuns {

  /** System property; the value {@code skip} runs the Java alone. */
  public static final String ORACLE_PROPERTY = "carddemo.oracle";

  /** Where the build puts the compiled COBOL programs, unless a program has a folder of its own. */
  private static final Path COMPILED_COBOL = Path.of("src/test/cobol/mobuild/build");

  /** Where each test leaves the record of which COBOL lines its run of the original reached. */
  private static final Path COBOL_LINES_REACHED = Path.of("target/coverage-profiles");

  private static final String ORIGINAL = "the original COBOL program";
  private static final String JAVA = "the Java";

  private final ExecutionPlan plan;
  private final Evidence original; // null when the original is not run
  private final Evidence java;

  private BothRuns(ExecutionPlan plan, Evidence original, Evidence java) {
    this.plan = plan;
    this.original = original;
    this.java = java;
  }

  /** Whether tests run the original COBOL program as well as the Java. */
  public static boolean originalIsRun() {
    return !"skip".equalsIgnoreCase(System.getProperty(ORACLE_PROPERTY, "run"));
  }

  /**
   * Runs the plan on the original COBOL program (unless skipped) and on the Java.
   *
   * @param cobolProgram the COBOL program's name, for example {@code CBACT04C}
   * @param javaProgram makes the Java program that replaces it
   * @param plan the inputs, the parameters and the files to look at afterwards
   * @param workFolder an empty folder for the two runs' files
   * @param test the running test; its method name names the file recording the COBOL lines reached
   */
  public static BothRuns run(
      String cobolProgram,
      Supplier<? extends Program> javaProgram,
      ExecutionPlan plan,
      Path workFolder,
      TestInfo test)
      throws Exception {
    return run(COMPILED_COBOL, cobolProgram, javaProgram, plan, workFolder, test);
  }

  /**
   * As {@link #run(String, Supplier, ExecutionPlan, Path, TestInfo)}, for a COBOL program the build
   * compiles into a folder of its own.
   *
   * @param compiledCobol the folder the build puts this program's compiled COBOL in
   */
  public static BothRuns run(
      Path compiledCobol,
      String cobolProgram,
      Supplier<? extends Program> javaProgram,
      ExecutionPlan plan,
      Path workFolder,
      TestInfo test)
      throws Exception {
    Evidence original = null;
    if (originalIsRun()) {
      original =
          new MocobcBatchExecutor(
                  MobuildBundle.load(compiledCobol).executable(cobolProgram),
                  workFolder.resolve("original"))
              .running(plan)
              .execute();
      if (plan.observesCoverage()) {
        saveCobolLinesReached(cobolProgram, test, original);
      }
    }
    ProgramTestRunner runner =
        ProgramTestRunner.builder()
            .program(javaProgram.get())
            .bindings(plan.bindings().orElseThrow())
            .build();
    Evidence java =
        new JavaBlackBoxExecutor(workFolder.resolve("java"), runner::run).running(plan).execute();
    return new BothRuns(plan, original, java);
  }

  /**
   * Applies the same expected results to each run: first the original's (when it is run), then the
   * Java's. Every check is tried, on both runs, before anything fails; the failure says which run
   * did not show which expected result.
   *
   * @param view turns a run's plain results into the program's own terms
   * @param expected the checks, written once; add each to the given collector
   */
  public <R> BothRuns eachShows(
      Function<RunResult, R> view, BiConsumer<R, SoftAssertions> expected) {
    List<String> failures = new ArrayList<>();
    List<String> failed = new ArrayList<>();
    List<String> passed = new ArrayList<>();
    if (original != null) {
      apply(ORIGINAL, original, view, expected, failures, failed, passed);
    }
    apply(JAVA, java, view, expected, failures, failed, passed);
    if (!failures.isEmpty()) {
      String others =
          original == null
              ? " (the original was not run)"
              : passed.isEmpty() ? "" : " (" + String.join(" and ", passed) + " shows them all)";
      throw new AssertionError(
          "Expected results not shown by "
              + String.join(" and ", failed)
              + others
              + "\n\n"
              + String.join("\n\n", failures));
    }
    return this;
  }

  /**
   * Applies expected results to the Java's run alone. For a requirement that was changed after the
   * Java replaced the original: there the requirement, not the original, says what is right.
   */
  public <R> BothRuns javaShows(
      Function<RunResult, R> view, BiConsumer<R, SoftAssertions> expected) {
    return oneShows(JAVA, java, view, expected);
  }

  /**
   * Applies expected results to the original's run alone, to state what the original does where
   * the Java no longer follows it. Does nothing when the original is not run.
   */
  public <R> BothRuns originalShows(
      Function<RunResult, R> view, BiConsumer<R, SoftAssertions> expected) {
    return original == null ? this : oneShows(ORIGINAL, original, view, expected);
  }

  private <R> BothRuns oneShows(
      String who,
      Evidence evidence,
      Function<RunResult, R> view,
      BiConsumer<R, SoftAssertions> expected) {
    List<String> failures = new ArrayList<>();
    apply(who, evidence, view, expected, failures, new ArrayList<>(), new ArrayList<>());
    if (!failures.isEmpty()) {
      throw new AssertionError(
          "Expected results not shown by " + who + "\n\n" + String.join("\n\n", failures));
    }
    return this;
  }

  /**
   * Compares the original's run with the Java's, byte for byte, on what the caller selects: exit
   * codes, printed output, files. Does nothing when the original is not run.
   */
  public void outputsMatch(UnaryOperator<Equivalence.Bound> selection) {
    if (original == null) {
      return;
    }
    selection
        .apply(Equivalence.initialState(plan.initialState()).of(original, java))
        .evaluate()
        .assertPasses();
  }

  /** The original's results as plain values; fails when the original is not run. */
  public RunResult original() {
    if (original == null) {
      throw new IllegalStateException("the oracle is not run (-D" + ORACLE_PROPERTY + "=skip)");
    }
    return resultOf(original);
  }

  /** The Java's results as plain values. */
  public RunResult java() {
    return resultOf(java);
  }

  private static <R> void apply(
      String who,
      Evidence evidence,
      Function<RunResult, R> view,
      BiConsumer<R, SoftAssertions> expected,
      List<String> failures,
      List<String> failed,
      List<String> passed) {
    RunResult result = resultOf(evidence);
    SoftAssertions collector = new SoftAssertions();
    List<String> notShown = new ArrayList<>();
    try {
      expected.accept(view.apply(result), collector);
    } catch (RuntimeException | AssertionError e) {
      notShown.add("the checks stopped early: " + e);
    }
    for (AssertionError error : collector.assertionErrorsCollected()) {
      notShown.add(error.getMessage().strip());
    }
    if (notShown.isEmpty()) {
      passed.add(who);
      return;
    }
    failed.add(who);
    failures.add(
        "--- "
            + who
            + ": "
            + notShown.size()
            + " not shown ---\n"
            + String.join("\n", notShown)
            + (result.returnCode() == 0
                ? ""
                : "\nreturn code " + result.returnCode() + "; printed: " + result.printedLines()));
  }

  /** The one place a run's results are read out of the test library's own types. */
  private static RunResult resultOf(Evidence evidence) {
    Console console = evidence.get(Console.class);
    Map<String, List<byte[]>> files = new LinkedHashMap<>();
    for (RecordsContent file : evidence.all(RecordsContent.class)) {
      files.put(file.name(), file.records().stream().map(RecordsChanged.Record::bytes).toList());
    }
    return new RunResult(
        evidence.get(Exited.class).code(),
        console.stdoutText().lines().toList(),
        console.stderrText(),
        files);
  }

  private static void saveCobolLinesReached(String cobolProgram, TestInfo test, Evidence original)
      throws Exception {
    Coverage reached = original.get(Coverage.class);
    if (reached.profile().size() == 0) {
      return; // a run that stops before its first line of COBOL leaves nothing to record
    }
    Path folder = COBOL_LINES_REACHED.resolve(cobolProgram.toLowerCase(Locale.ROOT));
    Files.createDirectories(folder);
    String method = test.getTestMethod().map(m -> m.getName()).orElse("unknown");
    Files.write(folder.resolve(method + ".profraw"), reached.profile().bytes());
  }
}
