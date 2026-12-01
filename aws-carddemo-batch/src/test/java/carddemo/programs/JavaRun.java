package carddemo.programs;

import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.test.ProgramTestRunner;
import com.mechanicalorchard.imogen.verify.sdk.api.ExecutionPlan;
import com.mechanicalorchard.imogen.verify.sdk.java.JavaBlackBoxExecutor;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Runs one test case on the Java alone and holds the result. For a program whose original has
 * been retired: its tests check the Java against the figures written in them.
 */
public final class JavaRun {

  private JavaRun() {}

  /**
   * Runs the plan on the Java.
   *
   * @param javaProgram makes the Java program
   * @param plan the inputs, the parameters and the files to look at afterwards
   * @param workFolder an empty folder for the run's files
   */
  public static RunResult run(
      Supplier<? extends Program> javaProgram, ExecutionPlan plan, Path workFolder)
      throws Exception {
    ProgramTestRunner runner =
        ProgramTestRunner.builder()
            .program(javaProgram.get())
            .bindings(plan.bindings().orElseThrow())
            .build();
    return BothRuns.resultOf(
        new JavaBlackBoxExecutor(workFolder.resolve("java"), runner::run).running(plan).execute());
  }
}
