package carddemo.harness;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Runs a test at another moment than {@link DualLegTest#FIXED_INSTANT}: both sides take the
 * given moment as "now" for the whole test.
 *
 * <p>The value is a moment in the form {@code "2024-12-31T23:59:30Z"}; both sides show exactly
 * that date and time of day. On a test method it applies to that test; on a test class, to every
 * test of the class that does not carry its own.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface ClockAt {
    String value();
}
