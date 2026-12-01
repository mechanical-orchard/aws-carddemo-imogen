package carddemo.interest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Keeps the readable requirements page of the monthly interest job, {@code
 * docs/requirements/interest.md}, the same as the requirements in {@link Cbact04cRules} and the
 * tests that show them. The page is written by this test and never edited by hand. It is made of
 * the introduction in {@code src/test/resources/carddemo/interest/requirements-introduction.md},
 * then each requirement constant, then under each one the tests whose checks are labeled with it.
 *
 * <p>After changing a requirement or a test, write the page again by running this test with
 * {@code -Drequirements.update=true}. With that flag the test writes the page into the source tree
 * and so cannot fail on a page that is out of date; without it, it only compares.
 */
@DisplayName("INTCALC: the requirements page says what the requirements and their tests say")
class InterestRequirementsPageTest {

  private static final String ID_PREFIX = "INTCALC-";
  private static final String KEPT = " (kept as the original behaves)";
  private static final String DIFFERS = " (differs from the original)";
  private static final String CHANGED = " (changed from the original)";
  private static final List<String> TEST_CLASSES =
      List.of("CBACT04CVerifyTest", "IntcalcJobIntegrationTest");

  /** A check's label: one requirement constant, or several joined with {@code "; "}. */
  private static final Pattern LABEL =
      Pattern.compile("\\.as\\(\\s*([A-Z]\\d+(?:\\s*\\+\\s*\"; \"\\s*\\+\\s*[A-Z]\\d+)*)\\s*\\)");

  private static final Pattern TEST_METHOD = Pattern.compile("@Test\\b.*?\\bvoid\\s+(\\w+)\\s*\\(", Pattern.DOTALL);

  @Test
  @DisplayName("docs/requirements/interest.md is the page written from the requirements and tests")
  void pageIsWrittenFromTheRequirementsAndTheirTests() throws Exception {
    Path page = repository().resolve(Path.of("docs", "requirements", "interest.md"));
    String expected = page();
    if (Boolean.getBoolean("requirements.update")) {
      Files.createDirectories(page.getParent());
      Files.writeString(page, expected, StandardCharsets.UTF_8);
    }
    assertThat(page).exists();
    assertThat(Files.readString(page, StandardCharsets.UTF_8).replace("\r\n", "\n"))
        .as("the page is out of date: write it again with -Drequirements.update=true")
        .isEqualTo(expected);
  }

  private static String page() throws Exception {
    Map<String, String> requirements = requirements();
    Map<String, Map<String, Set<String>>> shownBy = testsThatShowEachRequirement();
    assertThat(shownBy.keySet())
        .as("every label on a check is a requirement, and every requirement is on a check")
        .containsExactlyInAnyOrderElementsOf(requirements.keySet());

    StringBuilder page = new StringBuilder(introduction());
    char section = 0;
    for (Map.Entry<String, String> requirement : requirements.entrySet()) {
      String name = requirement.getKey();
      String text = requirement.getValue();
      if (name.charAt(0) != section) {
        section = name.charAt(0);
        page.append("\n## ").append(Cbact04cRules.SECTIONS.get(name.substring(0, 1))).append("\n");
      }
      String note = "";
      if (text.endsWith(KEPT)) {
        text = text.substring(0, text.length() - KEPT.length());
        note = " *Kept as the original behaves.*";
      } else if (text.endsWith(DIFFERS)) {
        text = text.substring(0, text.length() - DIFFERS.length());
        note = " *Differs from the original.*";
      } else if (text.endsWith(CHANGED)) {
        text = text.substring(0, text.length() - CHANGED.length());
        note = " *Changed from the original.*";
      }
      assertThat(text)
          .as("requirement %s is a sentence that says what the job shall do", name)
          .contains(" shall ")
          .endsWith(".")
          .doesNotContain("(kept", "(differs", "(changed");
      page.append("\n**").append(ID_PREFIX).append(name).append("** ").append(text).append(note).append("\n");
      page.append("\n<details>\n<summary>Tests that show this</summary>\n\n");
      shownBy.get(name).forEach((testClass, tests) ->
          page.append("- `").append(testClass).append("`: ")
              .append(String.join(", ", tests)).append("\n"));
      page.append("\n</details>\n");
    }
    page.append(
        """

        ---

        This page is written by a test and is not edited by hand. The requirements are the
        constants in
        [`Cbact04cRules`](../../aws-carddemo-batch/src/test/java/carddemo/interest/Cbact04cRules.java);
        the tests are in the same folder. After changing a requirement or a test, write the page
        again from the repository's top folder:

            ./mvnw test -pl aws-carddemo-batch -Dtest=InterestRequirementsPageTest -Drequirements.update=true
        """);
    return page.toString();
  }

  /** The requirement constants by field name, in the order of their ids: A1, A2, ... */
  private static Map<String, String> requirements() throws IllegalAccessException {
    List<Field> fields = new ArrayList<>();
    for (Field field : Cbact04cRules.class.getDeclaredFields()) {
      if (field.getType() == String.class) {
        assertThat(field.getName()).as("a requirement constant's name").matches("[A-Z]\\d+");
        fields.add(field);
      }
    }
    fields.sort(
        Comparator.comparing((Field f) -> f.getName().charAt(0))
            .thenComparing(f -> Integer.parseInt(f.getName().substring(1))));
    Map<String, String> requirements = new LinkedHashMap<>();
    for (Field field : fields) {
      String name = field.getName();
      String requirement = (String) field.get(null);
      String start = ID_PREFIX + name + ": ";
      assertThat(requirement).as("constant %s starts with its own id", name).startsWith(start);
      assertThat(Cbact04cRules.SECTIONS)
          .as("constant %s has a section heading", name)
          .containsKey(name.substring(0, 1));
      requirements.put(name, requirement.substring(start.length()));
    }
    return requirements;
  }

  /** For each requirement, the tests with a check labeled with it, by test class. */
  private static Map<String, Map<String, Set<String>>> testsThatShowEachRequirement()
      throws IOException {
    Map<String, Map<String, Set<String>>> shownBy = new LinkedHashMap<>();
    Path folder = repository().resolve(
        Path.of("aws-carddemo-batch", "src", "test", "java", "carddemo", "interest"));
    for (String testClass : TEST_CLASSES) {
      String source = Files.readString(folder.resolve(testClass + ".java"), StandardCharsets.UTF_8);
      Matcher test = TEST_METHOD.matcher(source);
      List<Integer> starts = new ArrayList<>();
      List<String> names = new ArrayList<>();
      while (test.find()) {
        starts.add(test.start());
        names.add(test.group(1));
      }
      for (int i = 0; i < starts.size(); i++) {
        int end = i + 1 < starts.size() ? starts.get(i + 1) : source.length();
        Matcher label = LABEL.matcher(source.substring(starts.get(i), end));
        while (label.find()) {
          for (String name : label.group(1).split("\\s*\\+\\s*\"; \"\\s*\\+\\s*")) {
            shownBy
                .computeIfAbsent(name.strip(), n -> new LinkedHashMap<>())
                .computeIfAbsent(testClass, c -> new LinkedHashSet<>())
                .add(names.get(i));
          }
        }
      }
    }
    return shownBy;
  }

  private static String introduction() throws IOException {
    try (InputStream in =
        InterestRequirementsPageTest.class.getResourceAsStream("requirements-introduction.md")) {
      assertThat(in).as("the page's introduction, beside this test's resources").isNotNull();
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }

  /** The repository's top folder, whether the tests run from it or from the batch module. */
  private static Path repository() {
    Path here = Path.of("").toAbsolutePath();
    return Files.isDirectory(here.resolve("aws-carddemo-batch")) ? here : here.getParent();
  }
}
