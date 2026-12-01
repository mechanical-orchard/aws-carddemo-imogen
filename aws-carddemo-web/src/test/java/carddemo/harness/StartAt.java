package carddemo.harness;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Starts a test at another program than the sign-on screen, with nothing carried over from an
 * earlier screen. On the COBOL side a terminal connects and the named program's transaction runs
 * with no communication area; on the Java side a browser that holds no session requests that
 * program's page. What each side shows first is the first step of the comparison.
 *
 * <p>The value is a program ({@code "COUSR00C"}) or its transaction id ({@code "CU00"}). On a
 * test method it applies to that test; on a test class, to every test of the class that does not
 * carry its own. Tests without it start at the sign-on screen.
 *
 * <p>{@code key} names the key the transaction is started with, when that is not Enter:
 * {@code "F1"} to {@code "F24"}, {@code "CLEAR"}, {@code "PA1"} or {@code "PA2"}; on a terminal,
 * the transaction id typed on a clear screen and sent with that key. On the COBOL side the
 * terminal then opens on a clear screen showing only the transaction id (a small program of the
 * tests' own, COLDKEY, which names the transaction as the next one with no communication area) and
 * the key is pressed there. On the Java side a browser that holds no session posts the form field
 * {@code key} with that value, and nothing else, to the program's address. The first
 * thing compared is what each side shows after that key. {@code key = "ENTER"} starts the COBOL
 * side through the same clear screen and the Java side as without {@code key}.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface StartAt {
    String value();

    String key() default "";
}
