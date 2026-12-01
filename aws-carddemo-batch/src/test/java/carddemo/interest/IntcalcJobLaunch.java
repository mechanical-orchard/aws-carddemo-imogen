package carddemo.interest;

import carddemo.CarddemoApplication;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Launches the whole INTCALC job through Spring Batch, as the application does, on one business
 * day's files in a folder a test gives it.
 *
 * <p>Every launch starts the application afresh, as a new run of the job, with its datasets and
 * its archive of generations in that folder, so launches share no files. The
 * launcher passes the day's date and time of the run, and the day's run date only when the day
 * says the person launching the job passes one; otherwise the job supplies its own.
 */
final class IntcalcJobLaunch {

    /** What a launch of the job leaves: the job's status, each step's exit code, and its files. */
    record Launched(BatchStatus jobStatus, Map<String, String> stepExitCodes, IntcalcOutcome files) {}

    private IntcalcJobLaunch() {}

    static Launched launch(Path folder, IntcalcDay day) throws Exception {
        IntcalcSteps.seed(folder, day);
        String location = folder.toUri().toString();
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("spring.batch.job.name", "INTCALC");
        properties.put("spring.batch.job.enabled", "false");
        properties.put("mo.batch.runtime.file-location-prefix", location);
        properties.put("mo.batch.runtime.mo-archive-location", location);
        properties.put("mo.batch.runtime.mo-input-snapshot-location", location);
        properties.put("spring.main.banner-mode", "off");
        properties.put("logging.level.root", "OFF");

        // A launch of its own each time: the run's id is new, the rest are the day's.
        JobParametersBuilder parameters = new JobParametersBuilder()
                .addString("run", UUID.randomUUID().toString())
                .addString("CURRENT_DATE", day.runTime());
        if (day.launcherRunDate() != null) {
            parameters.addString("PARM", day.launcherRunDate());
        }

        try (ConfigurableApplicationContext application =
                new SpringApplicationBuilder(CarddemoApplication.class).properties(properties).run()) {
            ByteArrayOutputStream printed = new ByteArrayOutputStream();
            PrintStream console = System.out;
            JobExecution execution;
            System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
            try {
                execution = application
                        .getBean(JobOperator.class)
                        .start(application.getBean("intcalc", Job.class), parameters.toJobParameters());
            } finally {
                System.setOut(console);
            }
            String text = printed.toString(StandardCharsets.UTF_8);
            console.print(text);

            Map<String, String> exitCodes = new LinkedHashMap<>();
            for (StepExecution step : execution.getStepExecutions()) {
                exitCodes.put(step.getStepName(), step.getExitStatus().getExitCode());
            }
            String stepExitCode = exitCodes.getOrDefault("step15", "");
            int returnCode = stepExitCode.matches("\\d+") ? Integer.parseInt(stepExitCode) : -1;
            return new Launched(
                    execution.getStatus(), exitCodes, IntcalcSteps.outcome(folder, day, returnCode, text));
        }
    }
}
