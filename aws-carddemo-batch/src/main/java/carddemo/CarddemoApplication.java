package carddemo;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The CardDemo batch application. Each run is launched with the name of one job, runs that job
 * and exits with the job's return code.
 */
@SpringBootApplication
public class CarddemoApplication {

  /**
   * Runs the selected job and exits with its return code. The job's return code becomes the
   * process exit code only because the result of closing the application is handed to
   * {@code System.exit}; otherwise every run would exit with 0.
   */
  public static void main(String[] args) {
    printOneBytePerCharacter();
    System.exit(SpringApplication.exit(SpringApplication.run(CarddemoApplication.class, args)));
  }

  /**
   * Sets both output streams to ISO-8859-1, which writes one byte for every character. The programs
   * print record contents as text, and each character must reach the operator as the one byte the
   * record holds, whatever the settings of the machine: left alone, Java writes some characters as
   * two bytes, or as a question mark.
   */
  private static void printOneBytePerCharacter() {
    System.setOut(new PrintStream(
        new FileOutputStream(FileDescriptor.out), true, StandardCharsets.ISO_8859_1));
    System.setErr(new PrintStream(
        new FileOutputStream(FileDescriptor.err), true, StandardCharsets.ISO_8859_1));
  }
}
