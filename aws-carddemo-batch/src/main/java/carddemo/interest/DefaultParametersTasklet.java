package carddemo.interest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;

/**
 * Runs a step's tasklet with default job parameters. A job parameter the launcher passes replaces
 * the default of the same name, and every other parameter the launcher passes reaches the step
 * unchanged, as do the step's execution, contribution and scope.
 */
final class DefaultParametersTasklet implements Tasklet {

  private final Tasklet tasklet;
  private final Map<String, String> defaults;

  DefaultParametersTasklet(Tasklet tasklet, Map<String, String> defaults) {
    this.tasklet = Objects.requireNonNull(tasklet, "tasklet");
    this.defaults = Map.copyOf(defaults);
  }

  @Override
  public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext)
      throws Exception {
    StepExecution execution = chunkContext.getStepContext().getStepExecution();
    var context = new ChunkContext(new StepContextWithDefaults(execution, defaults));
    return tasklet.execute(contribution, context);
  }

  /** The step's context, with the launcher's job parameters laid over the defaults. */
  private static final class StepContextWithDefaults extends StepContext {
    private final Map<String, String> defaults;

    StepContextWithDefaults(StepExecution execution, Map<String, String> defaults) {
      super(execution);
      this.defaults = defaults;
    }

    @Override
    public Map<String, Object> getJobParameters() {
      Map<String, Object> merged = new LinkedHashMap<>(defaults);
      merged.putAll(super.getJobParameters()); // the launcher's value wins
      return Map.copyOf(merged);
    }
  }
}
