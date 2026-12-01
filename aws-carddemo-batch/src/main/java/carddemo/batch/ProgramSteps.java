package carddemo.batch;

import com.mechanicalorchard.imogen.batch.ProgramTaskletFactory;
import com.mechanicalorchard.imogen.runtime.DataResourceBindings;
import com.mechanicalorchard.imogen.runtime.Program;
import java.util.function.UnaryOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Builds a job's steps. Each step runs one program over the datasets bound to it, in the
 * transaction the runtime keeps for programs. A job definition imports this and asks it for each
 * of its steps by name.
 */
public final class ProgramSteps {

  private final JobRepository jobRepository;
  private final PlatformTransactionManager transactionManager;
  private final ProgramTaskletFactory tasklets;

  ProgramSteps(
      JobRepository jobRepository,
      @Qualifier("programTransactionManager") PlatformTransactionManager transactionManager,
      ProgramTaskletFactory tasklets) {
    this.jobRepository = jobRepository;
    this.transactionManager = transactionManager;
    this.tasklets = tasklets;
  }

  /** A step that runs the program over the datasets bound to it. */
  public Step step(String name, Program program, DataResourceBindings bindings) {
    return step(name, program, bindings, UnaryOperator.identity());
  }

  /**
   * A step that runs the program over the datasets bound to it, inside whatever the job wraps
   * around the run, such as a default for a parameter the launcher may leave out.
   */
  public Step step(
      String name, Program program, DataResourceBindings bindings, UnaryOperator<Tasklet> wrapper) {
    Tasklet programRun = tasklets.forProgram(program, bindings).build();
    return new StepBuilder(name, jobRepository)
        .tasklet(wrapper.apply(programRun), transactionManager)
        .build();
  }

  /** A step that runs nothing and opens no dataset, so a run only records that it happened. */
  public Step emptyStep(String name) {
    return step(name, context -> {}, DataResourceBindings.builder().build());
  }
}
